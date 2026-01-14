package codeit.sb06.sse.notification.model;

import lombok.Getter;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.LocalDateTime;
import java.util.Set;

@Getter
public class ClientInfo {
    private final String clientId;
    private final String groupName;
    private final Set<String> interests;
    private final SseEmitter emitter;
    private final LocalDateTime connectedAt;
    private LocalDateTime lastActiveAt;

    public ClientInfo(String clientId, String groupName, Set<String> interests, SseEmitter emitter) {
        this.clientId = clientId;
        this.groupName = groupName;
        this.interests = interests;
        this.emitter = emitter;
        this.connectedAt = LocalDateTime.now();
        this.lastActiveAt = LocalDateTime.now();
    }

    public void updateLastActive() {
        this.lastActiveAt = LocalDateTime.now();
    }
}