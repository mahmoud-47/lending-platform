package com.lendingplatform.notification.channel;

import com.lendingplatform.notification.domain.NotificationChannel;
import com.lendingplatform.notification.domain.NotificationLog;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class EmailNotificationChannel implements NotificationChannelDispatcher {

    private final JavaMailSender mailSender;

    public EmailNotificationChannel(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.EMAIL;
    }

    @Override
    public void dispatch(NotificationLog log) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(log.getRecipient());
        message.setSubject(log.getSubject());
        message.setText(log.getBody());
        mailSender.send(message);
    }
}
