package com.lendingplatform.notification.api;

import com.lendingplatform.notification.dto.NotificationRuleRequest;
import com.lendingplatform.notification.dto.NotificationRuleResponse;
import com.lendingplatform.notification.security.RoleGuard;
import com.lendingplatform.notification.service.NotificationRuleService;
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
@RequestMapping("/api/v1/notification-rules")
public class NotificationRuleController {

    private final NotificationRuleService notificationRuleService;

    public NotificationRuleController(NotificationRuleService notificationRuleService) {
        this.notificationRuleService = notificationRuleService;
    }

    @PostMapping
    public ResponseEntity<NotificationRuleResponse> create(
            @RequestHeader("X-User-Role") String userRole, @Valid @RequestBody NotificationRuleRequest request) {
        RoleGuard.requireAdmin(userRole);
        NotificationRuleResponse response = notificationRuleService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping
    public ResponseEntity<Page<NotificationRuleResponse>> list(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(notificationRuleService.list(pageable));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> disable(@RequestHeader("X-User-Role") String userRole, @PathVariable UUID id) {
        RoleGuard.requireAdmin(userRole);
        notificationRuleService.disable(id);
        return ResponseEntity.noContent().build();
    }
}
