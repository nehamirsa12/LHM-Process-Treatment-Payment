package lhm.service;
import java.util.ArrayList;
import java.util.List;
/** Test double: records every message so tests can verify notifications. */
public class InMemoryNotifier implements NotificationService {
    private final List<String> messages = new ArrayList<String>();
    @Override public void sendNotification(String recipient, String message) { messages.add(recipient + ": " + message); }
    public List<String> getMessages() { return messages; }
}
