-- Demonstrates risk-band-targeted rules: HIGH-risk customers get an additional PUSH alert on
-- overdue, on top of the EMAIL/SMS everyone already gets from V2's event-type-only rules.
INSERT INTO notification_templates (id, event_type, channel, subject, body_template, active)
VALUES
    (gen_random_uuid(), 'LOAN_OVERDUE', 'PUSH', NULL,
     'Urgent: loan {{loanRef}} is {{daysOverdue}} day(s) overdue. Please contact support.', true);

INSERT INTO notification_rules (id, event_type, channel, enabled, delay_minutes, retry_count, product_id, risk_band)
VALUES
    (gen_random_uuid(), 'LOAN_OVERDUE', 'PUSH', true, 0, 3, NULL, 'HIGH');
