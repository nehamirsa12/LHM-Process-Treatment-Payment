package lhm.service;
public class ConsoleNotifier implements NotificationService {
    @Override public void sendNotification(String recipient, String message) {
        System.out.println("   [NOTIFY -> " + recipient + "] " + message);
    }
}
