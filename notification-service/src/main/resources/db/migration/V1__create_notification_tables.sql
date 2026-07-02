CREATE TABLE notification_templates (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    event_type    VARCHAR(30) NOT NULL,
    channel       VARCHAR(10) NOT NULL,
    subject       VARCHAR(255),
    body_template TEXT NOT NULL,
    active        BOOLEAN NOT NULL DEFAULT true,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ
);

-- At most one *active* template per event_type/channel; inactive/historical ones can accumulate.
CREATE UNIQUE INDEX idx_notification_templates_active_unique
    ON notification_templates (event_type, channel)
    WHERE active = true;

CREATE TABLE notification_rules (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    event_type     VARCHAR(30) NOT NULL,
    channel        VARCHAR(10) NOT NULL,
    enabled        BOOLEAN NOT NULL DEFAULT true,
    delay_minutes  INTEGER NOT NULL DEFAULT 0,
    retry_count    INTEGER NOT NULL DEFAULT 3,
    product_id     UUID
);

CREATE INDEX idx_notification_rules_event_type ON notification_rules (event_type);

CREATE TABLE notification_logs (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    loan_id        UUID,
    customer_id    UUID,
    event_type     VARCHAR(30) NOT NULL,
    channel        VARCHAR(10) NOT NULL,
    recipient      VARCHAR(255) NOT NULL,
    subject        VARCHAR(255),
    body           TEXT NOT NULL,
    status         VARCHAR(10) NOT NULL,
    failure_reason TEXT,
    sent_at        TIMESTAMPTZ,
    attempt_count  INTEGER NOT NULL DEFAULT 0,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_notification_logs_loan_id ON notification_logs (loan_id);
