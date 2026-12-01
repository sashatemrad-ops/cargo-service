package org.cargo.service.service.impl;

import org.cargo.service.service.NotificationService;

public class SmsNotification implements NotificationService {
    @Override//аннотация
    public void sendNotification(String message, String recipient) {
        if (recipient == null || recipient.length()< 11 || (!recipient.startsWith("+7") && !recipient.startsWith("8")))
            throw new IllegalArgumentException("Некорректный номер телефона (" + recipient + ")");
        System.out.println("[SMS] На номер " + recipient + " отправлено сообщение: " + message);
    }
}
