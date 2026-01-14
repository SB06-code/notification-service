package codeit.sb06.sse.notification.layer;

import codeit.sb06.sse.notification.model.ClientInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Component
public class ConnectionManager {

    private final ConcurrentHashMap<String, ClientInfo> connections = new ConcurrentHashMap<>();
    private final AtomicInteger connectionCount = new AtomicInteger(0);

    private static final int MAX_CONNECTIONS = 10000;
    private static final int INACTIVE_TIMEOUT_MINUTES = 30;


    public boolean addConnection(ClientInfo clientInfo) {
        if (connectionCount.get() >= MAX_CONNECTIONS) {
            return false;
        }

        String clientId = clientInfo.getClientId();

        // 기존 연결 정리
        removeConnection(clientId);

        // 새 연결 추가
        connections.put(clientId, clientInfo);
        connectionCount.incrementAndGet();

        // 연결 종료 시 정리 작업 설정
        SseEmitter emitter = clientInfo.getEmitter();
        emitter.onCompletion(() -> removeConnection(clientId));
        emitter.onTimeout(() -> removeConnection(clientId));
        emitter.onError(throwable -> removeConnection(clientId));

        log.info("클라이언트 연결: {} (총 {}개)", clientId, connectionCount.get());
        return true;
    }

    public void removeConnection(String clientId) {
        ClientInfo clientInfo = connections.remove(clientId);
        if (clientInfo != null) {
            try {
                clientInfo.getEmitter().complete();
            } catch (Exception e) {
                // 이미 종료된 연결
            }
            connectionCount.decrementAndGet();
            log.info("클라이언트 연결 해제: {} (총 {}개)", clientId, connectionCount.get());
        }
    }

    public ClientInfo getConnection(String clientId) {
        return connections.get(clientId);
    }

    public List<ClientInfo> getAllConnections() {
        return List.copyOf(connections.values());
    }

    public boolean isClientOnline(String clientId) {
        return connections.containsKey(clientId);
    }

    public int getConnectionCount() {
        return connectionCount.get();
    }

    @Scheduled(fixedRate = 300000) // 5분마다 실행
    public void cleanupInactiveConnections() {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(INACTIVE_TIMEOUT_MINUTES);

        connections.entrySet().removeIf(entry -> {
            String clientId = entry.getKey();
            ClientInfo clientInfo = entry.getValue();

            if (clientInfo.getLastActiveAt().isBefore(cutoff)) {
                try {
                    // 하트비트로 연결 상태 확인
                    clientInfo.getEmitter().send(SseEmitter.event()
                            .name("heartbeat")
                            .data("ping"));
                    clientInfo.updateLastActive();
                    return false; // 연결 유지
                } catch (IOException e) {
                    connectionCount.decrementAndGet();
                    log.info("비활성 연결 정리: {}", clientId);
                    return true; // 연결 제거
                }
            }
            return false;
        });
    }
}
