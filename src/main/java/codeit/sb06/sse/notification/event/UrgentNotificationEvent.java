package codeit.sb06.sse.notification.event;

import codeit.sb06.sse.notification.model.Notification;

public class UrgentNotificationEvent extends NotificationEvent {

    public UrgentNotificationEvent(Object source, Notification notification) {
        super(source, notification);
    }
}