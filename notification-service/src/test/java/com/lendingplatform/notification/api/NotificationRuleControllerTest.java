package com.lendingplatform.notification.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lendingplatform.notification.domain.NotificationChannel;
import com.lendingplatform.notification.domain.NotificationEventType;
import com.lendingplatform.notification.domain.RiskBand;
import com.lendingplatform.notification.dto.NotificationRuleRequest;
import com.lendingplatform.notification.dto.NotificationRuleResponse;
import com.lendingplatform.notification.exception.ResourceNotFoundException;
import com.lendingplatform.notification.service.NotificationRuleService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(NotificationRuleController.class)
class NotificationRuleControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private NotificationRuleService notificationRuleService;

    private NotificationRuleRequest validRequest() {
        return new NotificationRuleRequest(NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, null, null);
    }

    private NotificationRuleResponse response(UUID id) {
        return new NotificationRuleResponse(
                id, NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, true, 0, 3, null, null);
    }

    @Test
    void create_returnsCreatedWithBody() throws Exception {
        NotificationRuleRequest request = validRequest();
        UUID id = UUID.randomUUID();
        NotificationRuleResponse expected = response(id);
        when(notificationRuleService.create(any(NotificationRuleRequest.class))).thenReturn(expected);

        mockMvc.perform(post("/api/v1/notification-rules")
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(header().string("Location", org.hamcrest.Matchers.endsWith("/api/v1/notification-rules/" + id)))
                .andExpect(jsonPath("$.id", is(id.toString())))
                .andExpect(jsonPath("$.eventType", is("LOAN_CREATED")))
                .andExpect(jsonPath("$.channel", is("EMAIL")))
                .andExpect(jsonPath("$.enabled", is(true)));

        verify(notificationRuleService).create(any(NotificationRuleRequest.class));
    }

    @Test
    void create_withRiskBand_returnsCreatedWithRiskBandInBody() throws Exception {
        NotificationRuleRequest request = new NotificationRuleRequest(
                NotificationEventType.LOAN_OVERDUE, NotificationChannel.PUSH, null, RiskBand.HIGH);
        UUID id = UUID.randomUUID();
        NotificationRuleResponse expected = new NotificationRuleResponse(
                id, NotificationEventType.LOAN_OVERDUE, NotificationChannel.PUSH, true, 0, 3, null, RiskBand.HIGH);
        when(notificationRuleService.create(any(NotificationRuleRequest.class))).thenReturn(expected);

        mockMvc.perform(post("/api/v1/notification-rules")
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.riskBand", is("HIGH")));

        ArgumentCaptor<NotificationRuleRequest> captor = ArgumentCaptor.forClass(NotificationRuleRequest.class);
        verify(notificationRuleService).create(captor.capture());
        assertThat(captor.getValue().riskBand()).isEqualTo(RiskBand.HIGH);
    }

    @Test
    void create_returnsBadRequestWhenEventTypeIsMissing() throws Exception {
        String invalidJson = "{\"channel\":\"EMAIL\"}";

        mockMvc.perform(post("/api/v1/notification-rules")
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.error", is("Bad Request")))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.path", is("/api/v1/notification-rules")));

        verify(notificationRuleService, never()).create(any());
    }

    @Test
    void create_returnsForbiddenWhenRoleIsNotAdmin() throws Exception {
        NotificationRuleRequest request = validRequest();

        mockMvc.perform(post("/api/v1/notification-rules")
                        .header("X-User-Role", "CUSTOMER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status", is(403)));

        verify(notificationRuleService, never()).create(any());
    }

    @Test
    void create_returnsBadRequestWhenRoleHeaderIsMissing() throws Exception {
        NotificationRuleRequest request = validRequest();

        mockMvc.perform(post("/api/v1/notification-rules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(notificationRuleService, never()).create(any());
    }

    @Test
    void list_appliesDefaultPageSizeWhenNoParamsGiven() throws Exception {
        Page<NotificationRuleResponse> page = new PageImpl<>(List.of(response(UUID.randomUUID())));
        when(notificationRuleService.list(any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/api/v1/notification-rules"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].eventType", is("LOAN_CREATED")));

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(notificationRuleService).list(pageableCaptor.capture());
        Pageable captured = pageableCaptor.getValue();
        assertThat(captured.getPageSize()).isEqualTo(20);
        assertThat(captured.getPageNumber()).isEqualTo(0);
    }

    @Test
    void list_appliesExplicitPagingParams() throws Exception {
        Page<NotificationRuleResponse> page = new PageImpl<>(List.of(response(UUID.randomUUID())));
        when(notificationRuleService.list(any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/api/v1/notification-rules")
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isOk());

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(notificationRuleService).list(pageableCaptor.capture());
        Pageable captured = pageableCaptor.getValue();
        assertThat(captured.getPageSize()).isEqualTo(10);
        assertThat(captured.getPageNumber()).isEqualTo(1);
    }

    @Test
    void disable_returnsNoContentAndDelegatesToService() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/notification-rules/{id}", id)
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(notificationRuleService).disable(eq(id));
    }

    @Test
    void disable_returnsNotFoundWhenServiceThrows() throws Exception {
        UUID id = UUID.randomUUID();
        org.mockito.Mockito.doThrow(new ResourceNotFoundException("notification rule not found"))
                .when(notificationRuleService)
                .disable(id);

        mockMvc.perform(delete("/api/v1/notification-rules/{id}", id)
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.error", is("Not Found")))
                .andExpect(jsonPath("$.message", is("notification rule not found")))
                .andExpect(jsonPath("$.path", is("/api/v1/notification-rules/" + id)));
    }

    @Test
    void disable_returnsForbiddenWhenRoleIsNotAdmin() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/notification-rules/{id}", id)
                        .header("X-User-Role", "CUSTOMER"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status", is(403)));

        verify(notificationRuleService, never()).disable(any());
    }

    @Test
    void disable_returnsBadRequestWhenRoleHeaderIsMissing() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/notification-rules/{id}", id))
                .andExpect(status().isBadRequest());

        verify(notificationRuleService, never()).disable(any());
    }
}
