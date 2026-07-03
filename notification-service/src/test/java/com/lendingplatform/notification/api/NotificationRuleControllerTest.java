package com.lendingplatform.notification.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lendingplatform.notification.domain.NotificationChannel;
import com.lendingplatform.notification.domain.NotificationEventType;
import com.lendingplatform.notification.dto.NotificationRuleRequest;
import com.lendingplatform.notification.dto.NotificationRuleResponse;
import com.lendingplatform.notification.service.NotificationRuleService;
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
class NotificationRuleControllerTest {

    @Mock
    private NotificationRuleService notificationRuleService;

    private NotificationRuleController controller;

    @BeforeEach
    void setUp() {
        controller = new NotificationRuleController(notificationRuleService);
    }

    @Test
    void createReturns201WithBody() {
        NotificationRuleRequest request =
                new NotificationRuleRequest(NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, null);
        NotificationRuleResponse response = new NotificationRuleResponse(
                UUID.randomUUID(), NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, true, 0, 3, null);

        when(notificationRuleService.create(request)).thenReturn(response);

        ResponseEntity<NotificationRuleResponse> result = controller.create(request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(result.getBody()).isEqualTo(response);
    }

    @Test
    void listReturns200WithBody() {
        NotificationRuleResponse response = new NotificationRuleResponse(
                UUID.randomUUID(), NotificationEventType.LOAN_OVERDUE, NotificationChannel.SMS, true, 0, 3, null);
        Pageable pageable = PageRequest.of(0, 20);
        when(notificationRuleService.list(pageable)).thenReturn(new PageImpl<>(List.of(response)));

        ResponseEntity<Page<NotificationRuleResponse>> result = controller.list(pageable);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(result.getBody()).containsExactly(response);
    }

    @Test
    void disableReturns204AndDelegatesToService() {
        UUID id = UUID.randomUUID();

        ResponseEntity<Void> result = controller.disable(id);

        verify(notificationRuleService).disable(id);
        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(result.getBody()).isNull();
    }
}
