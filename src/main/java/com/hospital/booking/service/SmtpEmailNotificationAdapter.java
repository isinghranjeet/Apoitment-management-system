package com.hospital.booking.service;

import com.hospital.booking.event.NotificationCreatedEvent;
import com.hospital.booking.exception.NotificationDeliveryException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.notifications.email.enabled", havingValue = "true")
public class SmtpEmailNotificationAdapter implements NotificationChannelAdapter {
    private final JavaMailSender mailSender;
    private final String fromAddress;

    public SmtpEmailNotificationAdapter(JavaMailSender mailSender,
                                        @Value("${app.notifications.email.from}") String fromAddress) {
        if (fromAddress.isBlank()) {
            throw new IllegalArgumentException("Email notification sender address is required when email is enabled");
        }
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
    }

    @Override
    public String channel() {
        return "email";
    }

    @Override
    public boolean supports(NotificationCreatedEvent event) {
        return event.email() != null && !event.email().isBlank();
    }

    @Override
    public void deliver(NotificationCreatedEvent event) {
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(fromAddress);
        mail.setTo(event.email());
        mail.setSubject(event.title());
        mail.setText(event.message());
        try {
            mailSender.send(mail);
        } catch (MailException exception) {
            throw new NotificationDeliveryException(channel(), exception);
        }
    }
}
