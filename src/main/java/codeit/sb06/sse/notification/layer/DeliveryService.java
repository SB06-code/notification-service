package codeit.sb06.sse.notification.layer;

import codeit.sb06.sse.notification.model.ClientInfo;
import codeit.sb06.sse.notification.model.Notification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class DeliveryService {

    private final ConnectionManager connectionManager;
    private final PersistenceService persistenceService;

    @Async("deliveryExecutor")
    public void deliverNotification(Notification notification, List<ClientInfo> targetClients) {
        if (targetClients.isEmpty()) {
            handleOfflineNotification(notification);
            return;
        }

        for (ClientInfo client : targetClients) {
            deliverToClient(client, notification);
        }
    }

    @Async("deliveryExecutor")
    public void deliverUrgentNotification(Notification notification, List<ClientInfo> targetClients) {
        // 긴급 알림은 즉시 전송
        for (ClientInfo client : targetClients) {
            deliverToClient(client, notification);
        }

        // 긴급 알림은 항상 저장
        persistenceService.saveNotification(notification);

        // 오프라인 사용자를 위한 다른 채널 전송
        sendViaAlternativeChannels(notification);
    }

    private void deliverToClient(ClientInfo client, Notification notification) {
        try {
            Map<String, Object> eventData = Map.of(
                    "id", notification.getId(),
                    "type", notification.getType().name(),
                    "priority", notification.getPriority().name(),
                    "title", notification.getTitle(),
                    "content", notification.getContent(),
                    "timestamp", notification.getCreatedAt().toString()
            );

            client.getEmitter().send(SseEmitter.event()
                    .name("notification")
                    .data(eventData)
                    .id(notification.getId()));

            client.updateLastActive();
            notification.setDelivered(true);

        } catch (IOException e) {
            connectionManager.removeConnection(client.getClientId());
            handleOfflineNotification(notification);
        }
    }

    private void handleOfflineNotification(Notification notification) {
        if (notification.isPersistent()) {
            persistenceService.saveNotification(notification);
        }
    }

    private void sendViaAlternativeChannels(Notification notification) {
        // 이메일, SMS 등 다른 채널로 전송
        log.info("긴급 알림 다중 채널 전송: {}", notification.getTitle());
    }
}
