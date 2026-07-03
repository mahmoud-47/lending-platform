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
import com.lendingplatform.notification.dto.NotificationTemplateRequest;
import com.lendingplatform.notification.dto.NotificationTemplateResponse;
import com.lendingplatform.notification.service.NotificationTemplateService;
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

@WebMvcTest(NotificationTemplateController.class)
class NotificationTemplateControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private NotificationTemplateService notificationTemplateService;

    private NotificationTemplateRequest validRequest() {
        return new NotificationTemplateRequest(
                NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, "Subject", "Body");
    }

    private NotificationTemplateResponse response(UUID id) {
        return new NotificationTemplateResponse(
                id, NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, "Subject", "Body", true);
    }

    @Test
    void create_returnsCreatedWithBody() throws Exception {
        NotificationTemplateRequest request = validRequest();
        UUID id = UUID.randomUUID();
        NotificationTemplateResponse expected = response(id);
        when(notificationTemplateService.create(any(NotificationTemplateRequest.class))).thenReturn(expected);

        mockMvc.perform(post("/api/v1/notification-templates")
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(header().string("Location", org.hamcrest.Matchers.endsWith("/api/v1/notification-templates/" + id)))
                .andExpect(jsonPath("$.id", is(id.toString())))
                .andExpect(jsonPath("$.eventType", is("LOAN_CREATED")))
                .andExpect(jsonPath("$.channel", is("EMAIL")))
                .andExpect(jsonPath("$.active", is(true)));

        verify(notificationTemplateService).create(any(NotificationTemplateRequest.class));
    }

    @Test
    void create_returnsBadRequestWhenBodyTemplateIsBlank() throws Exception {
        NotificationTemplateRequest invalid =
                new NotificationTemplateRequest(NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, "Subject", " ");

        mockMvc.perform(post("/api/v1/notification-templates")
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.error", is("Bad Request")))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.path", is("/api/v1/notification-templates")));

        verify(notificationTemplateService, never()).create(any());
    }

    @Test
    void create_returnsForbiddenWhenRoleIsNotAdmin() throws Exception {
        NotificationTemplateRequest request = validRequest();

        mockMvc.perform(post("/api/v1/notification-templates")
                        .header("X-User-Role", "CUSTOMER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status", is(403)));

        verify(notificationTemplateService, never()).create(any());
    }

    @Test
    void create_returnsBadRequestWhenRoleHeaderIsMissing() throws Exception {
        NotificationTemplateRequest request = validRequest();

        mockMvc.perform(post("/api/v1/notification-templates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(notificationTemplateService, never()).create(any());
    }

    @Test
    void list_appliesDefaultPageSizeWhenNoParamsGiven() throws Exception {
        Page<NotificationTemplateResponse> page = new PageImpl<>(List.of(response(UUID.randomUUID())));
        when(notificationTemplateService.list(any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/api/v1/notification-templates"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].eventType", is("LOAN_CREATED")));

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(notificationTemplateService).list(pageableCaptor.capture());
        Pageable captured = pageableCaptor.getValue();
        assertThat(captured.getPageSize()).isEqualTo(20);
        assertThat(captured.getPageNumber()).isEqualTo(0);
    }

    @Test
    void list_appliesExplicitPagingParams() throws Exception {
        Page<NotificationTemplateResponse> page = new PageImpl<>(List.of(response(UUID.randomUUID())));
        when(notificationTemplateService.list(any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/api/v1/notification-templates")
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isOk());

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(notificationTemplateService).list(pageableCaptor.capture());
        Pageable captured = pageableCaptor.getValue();
        assertThat(captured.getPageSize()).isEqualTo(10);
        assertThat(captured.getPageNumber()).isEqualTo(1);
    }

    @Test
    void deactivate_returnsNoContentAndDelegatesToService() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/notification-templates/{id}", id)
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(notificationTemplateService).deactivate(eq(id));
    }

    @Test
    void deactivate_returnsForbiddenWhenRoleIsNotAdmin() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/notification-templates/{id}", id)
                        .header("X-User-Role", "CUSTOMER"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status", is(403)));

        verify(notificationTemplateService, never()).deactivate(any());
    }

    @Test
    void deactivate_returnsBadRequestWhenRoleHeaderIsMissing() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/notification-templates/{id}", id))
                .andExpect(status().isBadRequest());

        verify(notificationTemplateService, never()).deactivate(any());
    }
}
