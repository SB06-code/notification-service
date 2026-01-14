package codeit.sb06.sse.notification.model;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.Map;

@Getter
@Setter
public class Notification {

    public enum Type {
        INFO, WARNING, ERROR, SUCCESS, URGENT
    }

    public enum Priority {
        LOW(1), NORMAL(5), HIGH(10), URGENT(20);

        @Getter
        private final int value;

        Priority(int value) {
            this.value = value;
        }
    }

    private String id;
    private String recipientId;
    private String groupName;
    private String interest;
    private Type type;
    private Priority priority;
    private String title;
    private String content;
    private Map<String, Object> metadata;
    private LocalDateTime createdAt;
    private LocalDateTime expiresAt;
    private boolean persistent;
    private boolean delivered;

    public Notification(String recipientId, String groupName, String interest,
                        String title, String content, Type type, Priority priority) {
        this.id = generateId();
        this.recipientId = recipientId;
        this.groupName = groupName;
        this.interest = interest;
        this.title = title;
        this.content = content;
        this.type = type;
        this.priority = priority;
        this.createdAt = LocalDateTime.now();
        this.persistent = priority == Priority.URGENT || priority == Priority.HIGH;
        this.delivered = false;
    }

    private String generateId() {
        return "notif-" + System.currentTimeMillis() + "-" +
                Integer.toHexString(hashCode());
    }
}
