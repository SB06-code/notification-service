package codeit.sb06.sse.notification.dto;

import codeit.sb06.sse.notification.model.Notification;
import lombok.Data;

@Data
public class NotificationRequest {

    private String recipientId;
    private String groupName;
    private String interest;
    private String title;
    private String content;
    private Notification.Type type;
    private Notification.Priority priority;
    private Integer expiresIn; // 분 단위
}
