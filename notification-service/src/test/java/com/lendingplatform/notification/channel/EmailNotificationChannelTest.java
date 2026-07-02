package com.lendingplatform.notification.channel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import com.lendingplatform.notification.domain.NotificationChannel;
import com.lendingplatform.notification.domain.NotificationEventType;
import com.lendingplatform.notification.domain.NotificationLog;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

@ExtendWith(MockitoExtension.class)
class EmailNotificationChannelTest {

    @Mock
    private JavaMailSender mailSender;

    private EmailNotificationChannel channel;

    @BeforeEach
    void setUp() {
        channel = new EmailNotificationChannel(mailSender);
    }

    @Test
    void getChannelReturnsEmail() {
        assertThat(channel.getChannel()).isEqualTo(NotificationChannel.EMAIL);
    }

    @Test
    void dispatchSendsMailWithLogDetails() throws Exception {
        NotificationLog log = new NotificationLog(
                UUID.randomUUID(), UUID.randomUUID(), NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL,
                "amara@example.com", "Loan created", "Dear Amara, your loan is ready.");

        channel.dispatch(log);

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        assertThat(captor.getValue().getTo()).containsExactly("amara@example.com");
        assertThat(captor.getValue().getSubject()).isEqualTo("Loan created");
        assertThat(captor.getValue().getText()).isEqualTo("Dear Amara, your loan is ready.");
    }

    @Test
    void dispatchPropagatesExceptionWhenMailSenderFails() {
        NotificationLog log = new NotificationLog(
                UUID.randomUUID(), UUID.randomUUID(), NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL,
                "amara@example.com", "Loan created", "Body");

        doThrow(new MailSendException("smtp down")).when(mailSender).send(any(SimpleMailMessage.class));

        assertThatThrownBy(() -> channel.dispatch(log)).isInstanceOf(MailSendException.class);
    }
}
