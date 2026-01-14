package codeit.sb06.sse.notification.layer;

import codeit.sb06.sse.notification.model.ClientInfo;
import codeit.sb06.sse.notification.model.Notification;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class EventProcessor {

    private final ConnectionManager connectionManager;

    public List<ClientInfo> filterTargetClients(Notification notification) {
        return connectionManager.getAllConnections().stream()
                .filter(client -> matchesRecipient(client, notification))
                .filter(client -> matchesGroup(client, notification))
                .filter(client -> matchesInterest(client, notification))
                .toList();
    }

    public List<ClientInfo> filterTargetClientsBulk(String groupName, String interest) {
        return connectionManager.getAllConnections().stream()
                .filter(client -> matchesGroupName(client, groupName))
                .filter(client -> matchesInterestName(client, interest))
                .toList();
    }

    private boolean matchesRecipient(ClientInfo client, Notification notification) {
        return notification.getRecipientId() == null ||
                notification.getRecipientId().isEmpty() ||
                notification.getRecipientId().equals(client.getClientId());
    }

    private boolean matchesGroup(ClientInfo client, Notification notification) {
        return notification.getGroupName() == null ||
                notification.getGroupName().isEmpty() ||
                notification.getGroupName().equals(client.getGroupName());
    }

    private boolean matchesInterest(ClientInfo client, Notification notification) {
        return notification.getInterest() == null ||
                notification.getInterest().isEmpty() ||
                client.getInterests().contains(notification.getInterest());
    }

    private boolean matchesGroupName(ClientInfo client, String groupName) {
        return groupName == null || groupName.isEmpty() ||
                groupName.equals(client.getGroupName());
    }

    private boolean matchesInterestName(ClientInfo client, String interest) {
        return interest == null || interest.isEmpty() ||
                client.getInterests().contains(interest);
    }
}
