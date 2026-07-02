package com.lendingplatform.notification.service;

import com.lendingplatform.notification.messaging.LoanEventMessage;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Builds the {{variable}} substitution map from an incoming loan event - see
 * ARCHITECTURE.md "Template Variables".
 */
@Component
public class TemplateVariableBuilder {

    public Map<String, String> build(LoanEventMessage event) {
        Map<String, String> variables = new HashMap<>();
        variables.put("customerName", event.customerName());
        variables.put("loanRef", event.loanRef());
        variables.put("principalAmount", String.valueOf(event.principalAmount()));
        variables.put("outstandingBalance", String.valueOf(event.outstandingBalance()));
        variables.put("dueDate", event.dueDate() != null ? event.dueDate().toString() : "");
        variables.put("productName", event.productName());

        LocalDate eventDate = event.eventTimestamp().atZone(ZoneOffset.UTC).toLocalDate();
        variables.put("eventDate", eventDate.toString());

        long daysOverdue = event.dueDate() != null ? Math.max(0, ChronoUnit.DAYS.between(event.dueDate(), eventDate)) : 0;
        variables.put("daysOverdue", String.valueOf(daysOverdue));

        return variables;
    }
}
