package codeit.sb06.sse.notification.layer;

import codeit.sb06.sse.notification.model.Notification;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

@Service
@Slf4j
public class PersistenceService {

    // 실제 환경에서는 데이터베이스 사용
    private final ConcurrentHashMap<String, CopyOnWriteArrayList<Notification>> userNotifications =
            new ConcurrentHashMap<>();

    public void saveNotification(Notification notification) {
        if (notification.getRecipientId() == null)
            return;

        userNotifications.computeIfAbsent(notification.getRecipientId(),
                        k -> new CopyOnWriteArrayList<>())
                .add(notification);

        log.info("알림 저장: {} for {}", notification.getId(), notification.getRecipientId());
    }

    public List<Notification> getUndeliveredNotifications(String userId) {
        CopyOnWriteArrayList<Notification> notifications = userNotifications.get(userId);
        if (notifications == null) {
            return List.of();
        }

        LocalDateTime now = LocalDateTime.now();
        return notifications.stream()
                .filter(n -> !n.isDelivered())
                .filter(n -> n.getExpiresAt() == null || n.getExpiresAt().isAfter(now))
                .collect(Collectors.toList());
    }

    public void markAsDelivered(String userId, String notificationId) {
        CopyOnWriteArrayList<Notification> notifications = userNotifications.get(userId);
        if (notifications != null) {
            notifications.stream()
                    .filter(n -> n.getId().equals(notificationId))
                    .forEach(n -> n.setDelivered(true));
        }
    }

    @Scheduled(fixedRate = 60000) // 1분마다 실행
    public void cleanupExpiredNotifications() {
        LocalDateTime now = LocalDateTime.now();

        userNotifications.values().forEach(notifications ->
                notifications.removeIf(n -> n.getExpiresAt() != null && n.getExpiresAt().isBefore(now))
        );
    }
}
