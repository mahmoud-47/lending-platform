package com.lendingplatform.notification.api;

import com.lendingplatform.notification.dto.NotificationTemplateRequest;
import com.lendingplatform.notification.dto.NotificationTemplateResponse;
import com.lendingplatform.notification.security.RoleGuard;
import com.lendingplatform.notification.service.NotificationTemplateService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/notification-templates")
public class NotificationTemplateController {

    private final NotificationTemplateService notificationTemplateService;

    public NotificationTemplateController(NotificationTemplateService notificationTemplateService) {
        this.notificationTemplateService = notificationTemplateService;
    }

    @PostMapping
    public ResponseEntity<NotificationTemplateResponse> create(
            @RequestHeader("X-User-Role") String userRole, @Valid @RequestBody NotificationTemplateRequest request) {
        RoleGuard.requireAdmin(userRole);
        NotificationTemplateResponse response = notificationTemplateService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping
    public ResponseEntity<Page<NotificationTemplateResponse>> list(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(notificationTemplateService.list(pageable));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivate(@RequestHeader("X-User-Role") String userRole, @PathVariable UUID id) {
        RoleGuard.requireAdmin(userRole);
        notificationTemplateService.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}
