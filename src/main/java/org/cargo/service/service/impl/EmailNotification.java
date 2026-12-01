package org.cargo.service.service.impl;
import org.cargo.service.exception.InvalidEmailException;
import org.cargo.service.service.NotificationService;

public class EmailNotification implements NotificationService {

    @Override
    public void sendNotification(String message, String recipient) {
        if (recipient == null || !recipient.contains("@") || !recipient.contains(".")) {
            throw new InvalidEmailException("Некорректный Email (" + recipient + ")");
        }

        System.out.println("[EMAIL] На адрес " + recipient + " отправлено письмо: " + message);
    }
}
