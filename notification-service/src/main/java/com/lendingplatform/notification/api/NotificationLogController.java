package com.lendingplatform.notification.api;

import com.lendingplatform.notification.dto.NotificationLogResponse;
import com.lendingplatform.notification.mapper.NotificationMapper;
import com.lendingplatform.notification.repository.NotificationLogRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notification-logs")
public class NotificationLogController {

    private final NotificationLogRepository notificationLogRepository;
    private final NotificationMapper notificationMapper;

    public NotificationLogController(NotificationLogRepository notificationLogRepository, NotificationMapper notificationMapper) {
        this.notificationLogRepository = notificationLogRepository;
        this.notificationMapper = notificationMapper;
    }

    @GetMapping
    public ResponseEntity<List<NotificationLogResponse>> listByLoan(@RequestParam UUID loanId) {
        return ResponseEntity.ok(notificationLogRepository.findByLoanId(loanId).stream()
                .map(notificationMapper::toResponse)
                .toList());
    }
}
