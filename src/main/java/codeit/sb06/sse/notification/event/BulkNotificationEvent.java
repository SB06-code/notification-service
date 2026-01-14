package codeit.sb06.sse.notification.event;

import codeit.sb06.sse.notification.model.Notification;
import lombok.Getter;

@Getter
public class BulkNotificationEvent extends NotificationEvent {

    private final String groupId;
    private final String interest;

    public BulkNotificationEvent(Object source, String groupId, String interest, Notification notification) {
        super(source, notification);
        this.groupId = groupId;
        this.interest = interest;
    }
}