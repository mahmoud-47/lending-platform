package com.lendingplatform.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lendingplatform.notification.domain.NotificationChannel;
import com.lendingplatform.notification.domain.NotificationEventType;
import com.lendingplatform.notification.domain.NotificationTemplate;
import com.lendingplatform.notification.dto.NotificationTemplateRequest;
import com.lendingplatform.notification.dto.NotificationTemplateResponse;
import com.lendingplatform.notification.exception.ResourceNotFoundException;
import com.lendingplatform.notification.mapper.NotificationMapper;
import com.lendingplatform.notification.repository.NotificationTemplateRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class NotificationTemplateServiceImplTest {

    @Mock
    private NotificationTemplateRepository notificationTemplateRepository;

    @Mock
    private NotificationMapper notificationMapper;

    private NotificationTemplateServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new NotificationTemplateServiceImpl(notificationTemplateRepository, notificationMapper);
    }

    @Test
    void createsAndSavesTemplate() {
        NotificationTemplateRequest request = new NotificationTemplateRequest(
                NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, "Subject", "Body {{customerName}}");
        NotificationTemplate saved = new NotificationTemplate(
                NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, "Subject", "Body {{customerName}}");
        NotificationTemplateResponse response = new NotificationTemplateResponse(
                saved.getId(), NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, "Subject",
                "Body {{customerName}}", true);

        when(notificationTemplateRepository.save(any(NotificationTemplate.class))).thenReturn(saved);
        when(notificationMapper.toResponse(saved)).thenReturn(response);

        NotificationTemplateResponse result = service.create(request);

        ArgumentCaptor<NotificationTemplate> captor = ArgumentCaptor.forClass(NotificationTemplate.class);
        verify(notificationTemplateRepository).save(captor.capture());
        assertThat(captor.getValue().getEventType()).isEqualTo(NotificationEventType.LOAN_CREATED);
        assertThat(captor.getValue().getChannel()).isEqualTo(NotificationChannel.EMAIL);
        assertThat(captor.getValue().getSubject()).isEqualTo("Subject");
        assertThat(captor.getValue().getBodyTemplate()).isEqualTo("Body {{customerName}}");
        assertThat(result).isEqualTo(response);
    }

    @Test
    void listsAllTemplatesMappedToResponses() {
        NotificationTemplate template = new NotificationTemplate(
                NotificationEventType.PAYMENT_DUE, NotificationChannel.SMS, null, "Body");
        NotificationTemplateResponse response = new NotificationTemplateResponse(
                template.getId(), NotificationEventType.PAYMENT_DUE, NotificationChannel.SMS, null, "Body", true);
        Pageable pageable = PageRequest.of(0, 20);

        when(notificationTemplateRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(template)));
        when(notificationMapper.toResponse(template)).thenReturn(response);

        Page<NotificationTemplateResponse> result = service.list(pageable);

        assertThat(result.getContent()).containsExactly(response);
    }

    @Test
    void listReturnsEmptyWhenNoTemplates() {
        Pageable pageable = PageRequest.of(0, 20);
        when(notificationTemplateRepository.findAll(pageable)).thenReturn(Page.empty());

        assertThat(service.list(pageable)).isEmpty();
    }

    @Test
    void deactivatesExistingTemplate() {
        NotificationTemplate template = new NotificationTemplate(
                NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, "Subject", "Body");
        UUID id = template.getId();

        when(notificationTemplateRepository.findById(id)).thenReturn(Optional.of(template));

        service.deactivate(id);

        assertThat(template.isActive()).isFalse();
    }

    @Test
    void deactivateThrowsWhenTemplateNotFound() {
        UUID id = UUID.randomUUID();
        when(notificationTemplateRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deactivate(id))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining(id.toString());
    }
}
