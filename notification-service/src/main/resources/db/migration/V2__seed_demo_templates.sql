-- Demo seed data: one EMAIL template per event type, plus an SMS template for the two
-- events borrowers care about most, each with a matching enabled rule (applies to all products).
INSERT INTO notification_templates (id, event_type, channel, subject, body_template, active)
VALUES
    (gen_random_uuid(), 'LOAN_CREATED', 'EMAIL', 'Your loan {{loanRef}} has been disbursed',
     'Dear {{customerName}}, your loan {{loanRef}} of {{principalAmount}} from {{productName}} has been disbursed. Your outstanding balance is {{outstandingBalance}}, due on {{dueDate}}.', true),
    (gen_random_uuid(), 'PAYMENT_DUE', 'EMAIL', 'Your loan {{loanRef}} is due soon',
     'Dear {{customerName}}, your loan {{loanRef}} is due on {{dueDate}}. Outstanding balance: {{outstandingBalance}}. Please make your payment to avoid late fees.', true),
    (gen_random_uuid(), 'REPAYMENT_RECEIVED', 'EMAIL', 'Payment received for loan {{loanRef}}',
     'Dear {{customerName}}, we have received your payment for loan {{loanRef}}. Your outstanding balance is now {{outstandingBalance}}.', true),
    (gen_random_uuid(), 'LOAN_OVERDUE', 'EMAIL', 'Your loan {{loanRef}} is overdue',
     'Dear {{customerName}}, your loan {{loanRef}} was due on {{dueDate}} and is now {{daysOverdue}} day(s) overdue. Outstanding balance: {{outstandingBalance}}. Please pay as soon as possible to avoid further fees.', true),
    (gen_random_uuid(), 'LOAN_WRITTEN_OFF', 'EMAIL', 'Loan {{loanRef}} written off',
     'Dear {{customerName}}, loan {{loanRef}} has been written off as uncollectable. This does not cancel the debt; please contact us to arrange repayment.', true),
    (gen_random_uuid(), 'PAYMENT_DUE', 'SMS', NULL,
     'Reminder: loan {{loanRef}} is due {{dueDate}}. Balance: {{outstandingBalance}}.', true),
    (gen_random_uuid(), 'LOAN_OVERDUE', 'SMS', NULL,
     'Your loan {{loanRef}} is {{daysOverdue}} day(s) overdue. Balance: {{outstandingBalance}}. Please pay now.', true);

INSERT INTO notification_rules (id, event_type, channel, enabled, delay_minutes, retry_count, product_id)
VALUES
    (gen_random_uuid(), 'LOAN_CREATED', 'EMAIL', true, 0, 3, NULL),
    (gen_random_uuid(), 'PAYMENT_DUE', 'EMAIL', true, 0, 3, NULL),
    (gen_random_uuid(), 'REPAYMENT_RECEIVED', 'EMAIL', true, 0, 3, NULL),
    (gen_random_uuid(), 'LOAN_OVERDUE', 'EMAIL', true, 0, 3, NULL),
    (gen_random_uuid(), 'LOAN_WRITTEN_OFF', 'EMAIL', true, 0, 3, NULL),
    (gen_random_uuid(), 'PAYMENT_DUE', 'SMS', true, 0, 3, NULL),
    (gen_random_uuid(), 'LOAN_OVERDUE', 'SMS', true, 0, 3, NULL);
