package codeit.sb06.sse.notification.listener;

import codeit.sb06.sse.notification.event.BulkNotificationEvent;
import codeit.sb06.sse.notification.event.NotificationEvent;
import codeit.sb06.sse.notification.event.UrgentNotificationEvent;
import codeit.sb06.sse.notification.layer.DeliveryService;
import codeit.sb06.sse.notification.layer.EventProcessor;
import codeit.sb06.sse.notification.model.ClientInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class NotificationEventListener {

    private final EventProcessor eventProcessor;
    private final DeliveryService deliveryService;

    @EventListener
    @Async("notificationExecutor")
    public void handleNotificationEvent(NotificationEvent event) {
        // 긴급 알림은 별도 핸들러에서 처리하므로 제외
        if (event instanceof UrgentNotificationEvent) {
            return;
        }

        List<ClientInfo> targetClients = eventProcessor.filterTargetClients(event.getNotification());
        deliveryService.deliverNotification(event.getNotification(), targetClients);
    }

    @EventListener
    @Async("notificationExecutor")
    public void handleUrgentNotificationEvent(UrgentNotificationEvent event) {
        List<ClientInfo> targetClients = eventProcessor.filterTargetClients(event.getNotification());
        deliveryService.deliverUrgentNotification(event.getNotification(), targetClients);
    }

    @EventListener
    @Async("notificationExecutor")
    public void handleBulkNotificationEvent(BulkNotificationEvent event) {
        List<ClientInfo> targetClients = eventProcessor.filterTargetClientsBulk(
                event.getGroupId(),
                event.getInterest()
        );
        deliveryService.deliverNotification(event.getNotification(), targetClients);
    }
}
