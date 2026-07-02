package com.lendingplatform.notification.api;

import com.lendingplatform.notification.dto.NotificationTemplateRequest;
import com.lendingplatform.notification.dto.NotificationTemplateResponse;
import com.lendingplatform.notification.service.NotificationTemplateService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notification-templates")
public class NotificationTemplateController {

    private final NotificationTemplateService notificationTemplateService;

    public NotificationTemplateController(NotificationTemplateService notificationTemplateService) {
        this.notificationTemplateService = notificationTemplateService;
    }

    @PostMapping
    public ResponseEntity<NotificationTemplateResponse> create(@Valid @RequestBody NotificationTemplateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(notificationTemplateService.create(request));
    }

    @GetMapping
    public ResponseEntity<List<NotificationTemplateResponse>> list() {
        return ResponseEntity.ok(notificationTemplateService.list());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivate(@PathVariable UUID id) {
        notificationTemplateService.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}
