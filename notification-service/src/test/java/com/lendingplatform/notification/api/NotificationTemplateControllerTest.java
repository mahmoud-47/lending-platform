package com.lendingplatform.notification.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lendingplatform.notification.domain.NotificationChannel;
import com.lendingplatform.notification.domain.NotificationEventType;
import com.lendingplatform.notification.dto.NotificationTemplateRequest;
import com.lendingplatform.notification.dto.NotificationTemplateResponse;
import com.lendingplatform.notification.service.NotificationTemplateService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@ExtendWith(MockitoExtension.class)
class NotificationTemplateControllerTest {

    @Mock
    private NotificationTemplateService notificationTemplateService;

    private NotificationTemplateController controller;

    @BeforeEach
    void setUp() {
        controller = new NotificationTemplateController(notificationTemplateService);
    }

    @Test
    void createReturns201WithBody() {
        NotificationTemplateRequest request = new NotificationTemplateRequest(
                NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, "Subject", "Body");
        NotificationTemplateResponse response = new NotificationTemplateResponse(
                UUID.randomUUID(), NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, "Subject", "Body", true);

        when(notificationTemplateService.create(request)).thenReturn(response);

        ResponseEntity<NotificationTemplateResponse> result = controller.create(request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(result.getBody()).isEqualTo(response);
    }

    @Test
    void listReturns200WithBody() {
        NotificationTemplateResponse response = new NotificationTemplateResponse(
                UUID.randomUUID(), NotificationEventType.PAYMENT_DUE, NotificationChannel.SMS, null, "Body", true);
        Pageable pageable = PageRequest.of(0, 20);
        when(notificationTemplateService.list(pageable)).thenReturn(new PageImpl<>(List.of(response)));

        ResponseEntity<Page<NotificationTemplateResponse>> result = controller.list(pageable);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(result.getBody()).containsExactly(response);
    }

    @Test
    void deactivateReturns204AndDelegatesToService() {
        UUID id = UUID.randomUUID();

        ResponseEntity<Void> result = controller.deactivate(id);

        verify(notificationTemplateService).deactivate(id);
        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(result.getBody()).isNull();
    }
}
