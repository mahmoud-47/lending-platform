package com.lendingplatform.notification.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.lendingplatform.notification.domain.NotificationChannel;
import com.lendingplatform.notification.domain.NotificationEventType;
import com.lendingplatform.notification.domain.NotificationLog;
import com.lendingplatform.notification.domain.NotificationStatus;
import com.lendingplatform.notification.dto.NotificationLogResponse;
import com.lendingplatform.notification.mapper.NotificationMapper;
import com.lendingplatform.notification.repository.NotificationLogRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@ExtendWith(MockitoExtension.class)
class NotificationLogControllerTest {

    @Mock
    private NotificationLogRepository notificationLogRepository;

    @Mock
    private NotificationMapper notificationMapper;

    private NotificationLogController controller;

    @BeforeEach
    void setUp() {
        controller = new NotificationLogController(notificationLogRepository, notificationMapper);
    }

    @Test
    void listByLoanReturns200WithMappedResponses() {
        UUID loanId = UUID.randomUUID();
        NotificationLog log = new NotificationLog(
                loanId, UUID.randomUUID(), NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL,
                "amara@example.com", "Subject", "Body");
        NotificationLogResponse response = new NotificationLogResponse(
                log.getId(), loanId, log.getCustomerId(), NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL,
                "amara@example.com", "Subject", NotificationStatus.PENDING, null, null, 0);

        when(notificationLogRepository.findByLoanId(loanId)).thenReturn(List.of(log));
        when(notificationMapper.toResponse(log)).thenReturn(response);

        ResponseEntity<List<NotificationLogResponse>> result = controller.listByLoan(loanId);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(result.getBody()).containsExactly(response);
    }

    @Test
    void listByLoanReturnsEmptyListWhenNoLogs() {
        UUID loanId = UUID.randomUUID();
        when(notificationLogRepository.findByLoanId(loanId)).thenReturn(List.of());

        ResponseEntity<List<NotificationLogResponse>> result = controller.listByLoan(loanId);

        assertThat(result.getBody()).isEmpty();
    }
}
