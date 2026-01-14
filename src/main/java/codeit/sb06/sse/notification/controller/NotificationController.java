package codeit.sb06.sse.notification.controller;

import codeit.sb06.sse.notification.dto.BulkNotificationRequest;
import codeit.sb06.sse.notification.dto.NotificationRequest;
import codeit.sb06.sse.notification.layer.ConnectionManager;
import codeit.sb06.sse.notification.layer.PersistenceService;
import codeit.sb06.sse.notification.model.ClientInfo;
import codeit.sb06.sse.notification.model.Notification;
import codeit.sb06.sse.notification.publisher.NotificationPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/notifications")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationPublisher publisher;
    private final ConnectionManager connectionManager;
    private final PersistenceService persistenceService;

    @GetMapping(value = "/stream/{userId}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribeToNotifications(@PathVariable String userId,
                                               @RequestParam String groupName,
                                               @RequestParam String interests) {

        SseEmitter emitter = new SseEmitter(60 * 60 * 1000L); // 1시간 타임아웃

        // 관심사를 Set으로 변환
        Set<String> interestSet = Arrays.stream(interests.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());

        ClientInfo clientInfo = new ClientInfo(userId, groupName, interestSet, emitter);

        if (!connectionManager.addConnection(clientInfo)) {
            try {
                emitter.send(SseEmitter.event()
                        .name("error")
                        .data("연결 제한 초과"));
                emitter.complete();
            } catch (IOException e) {
                // ignore
            }
            return emitter;
        }

        // 연결 성공 메시지
        try {
            emitter.send(SseEmitter.event()
                    .name("connected")
                    .data("알림 스트림에 연결되었습니다")
                    .id("connect-" + userId));
        } catch (IOException e) {
            connectionManager.removeConnection(userId);
        }

        // 대기 중인 알림 전송
        deliverPendingNotifications(userId);

        return emitter;
    }

    @PostMapping("/send")
    public ResponseEntity<String> sendNotification(@RequestBody NotificationRequest request) {
        Notification notification = new Notification(
                request.getRecipientId(),
                request.getGroupName(),
                request.getInterest(),
                request.getTitle(),
                request.getContent(),
                request.getType(),
                request.getPriority()
        );

        if (request.getExpiresIn() != null) {
            notification.setExpiresAt(LocalDateTime.now().plusMinutes(request.getExpiresIn()));
        }

        publisher.publishNotification(notification);
        return ResponseEntity.ok("알림이 발행되었습니다");
    }

    @PostMapping("/broadcast")
    public ResponseEntity<String> broadcastNotification(@RequestBody BulkNotificationRequest request) {
        Notification notification = new Notification(
                null, // 전체 대상
                request.getGroupName(),
                request.getInterest(),
                request.getTitle(),
                request.getContent(),
                request.getType(),
                request.getPriority()
        );

        publisher.publishBulkNotification(request.getGroupName(), request.getInterest(), notification);
        return ResponseEntity.ok("브로드캐스트 알림이 발행되었습니다");
    }

    @GetMapping("/unread/{userId}")
    public ResponseEntity<List<Notification>> getUnreadNotifications(@PathVariable String userId) {
        List<Notification> unread = persistenceService.getUndeliveredNotifications(userId);
        return ResponseEntity.ok(unread);
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getSystemStats() {
        Map<String, Object> stats = Map.of(
                "activeConnections", connectionManager.getConnectionCount(),
                "timestamp", LocalDateTime.now()
        );
        return ResponseEntity.ok(stats);
    }

    private void deliverPendingNotifications(String userId) {
        List<Notification> pending = persistenceService.getUndeliveredNotifications(userId);
        ClientInfo clientInfo = connectionManager.getConnection(userId);

        if (clientInfo == null || pending.isEmpty()) {
            return;
        }

        for (Notification notification : pending) {
            try {
                Map<String, Object> eventData = Map.of(
                        "id", notification.getId(),
                        "type", notification.getType().name(),
                        "priority", notification.getPriority().name(),
                        "title", notification.getTitle(),
                        "content", notification.getContent(),
                        "timestamp", notification.getCreatedAt().toString()
                );

                clientInfo.getEmitter().send(SseEmitter.event()
                        .name("pending-notification")
                        .data(eventData)
                        .id(notification.getId()));

                persistenceService.markAsDelivered(userId, notification.getId());

            } catch (IOException e) {
                connectionManager.removeConnection(userId);
                break;
            }
        }
    }
}
