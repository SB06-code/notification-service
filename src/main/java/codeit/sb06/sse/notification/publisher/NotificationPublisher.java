package codeit.sb06.sse.notification.publisher;

import codeit.sb06.sse.notification.event.BulkNotificationEvent;
import codeit.sb06.sse.notification.event.NotificationEvent;
import codeit.sb06.sse.notification.event.UrgentNotificationEvent;
import codeit.sb06.sse.notification.model.Notification;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NotificationPublisher {

    private final ApplicationEventPublisher eventPublisher;

    public void publishNotification(Notification notification) {
        if (notification.getPriority() == Notification.Priority.URGENT) {
            eventPublisher.publishEvent(new UrgentNotificationEvent(this, notification));
        } else {
            eventPublisher.publishEvent(new NotificationEvent(this, notification));
        }
    }

    public void publishBulkNotification(String groupId, String interest, Notification notification) {
        eventPublisher.publishEvent(new BulkNotificationEvent(this, groupId, interest, notification));
    }
}
