package com.lendingplatform.notification.api;

import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lendingplatform.notification.domain.NotificationChannel;
import com.lendingplatform.notification.domain.NotificationEventType;
import com.lendingplatform.notification.domain.NotificationLog;
import com.lendingplatform.notification.domain.NotificationStatus;
import com.lendingplatform.notification.dto.NotificationLogResponse;
import com.lendingplatform.notification.mapper.NotificationMapper;
import com.lendingplatform.notification.repository.NotificationLogRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(NotificationLogController.class)
class NotificationLogControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private NotificationLogRepository notificationLogRepository;

    @MockBean
    private NotificationMapper notificationMapper;

    @Test
    void listByLoan_returnsOkWithMappedResponses() throws Exception {
        UUID loanId = UUID.randomUUID();
        NotificationLog log = new NotificationLog(
                loanId, UUID.randomUUID(), NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL,
                "amara@example.com", "Subject", "Body");
        NotificationLogResponse response = new NotificationLogResponse(
                log.getId(), loanId, log.getCustomerId(), NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL,
                "amara@example.com", "Subject", NotificationStatus.PENDING, null, null, 0);

        when(notificationLogRepository.findByLoanId(loanId)).thenReturn(List.of(log));
        when(notificationMapper.toResponse(log)).thenReturn(response);

        mockMvc.perform(get("/api/v1/notification-logs").param("loanId", loanId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id", is(response.id().toString())))
                .andExpect(jsonPath("$[0].loanId", is(loanId.toString())))
                .andExpect(jsonPath("$[0].status", is("PENDING")));

        verify(notificationLogRepository).findByLoanId(loanId);
        verify(notificationMapper).toResponse(log);
    }

    @Test
    void listByLoan_returnsBadRequestWhenLoanIdParamIsMissing() throws Exception {
        mockMvc.perform(get("/api/v1/notification-logs"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.error", is("Bad Request")))
                .andExpect(jsonPath("$.path", is("/api/v1/notification-logs")));
    }
}
