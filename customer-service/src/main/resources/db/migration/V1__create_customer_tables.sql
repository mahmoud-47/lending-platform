CREATE TABLE customers (
    id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    first_name               VARCHAR(100) NOT NULL,
    last_name                VARCHAR(100) NOT NULL,
    email                    VARCHAR(255) NOT NULL UNIQUE,
    phone                    VARCHAR(20) NOT NULL UNIQUE,
    national_id              VARCHAR(50) NOT NULL UNIQUE,
    date_of_birth            DATE NOT NULL,
    address                  VARCHAR(500),
    status                   VARCHAR(15) NOT NULL DEFAULT 'ACTIVE',
    loan_limit               NUMERIC(19,4) NOT NULL,
    consolidated_billing_day INTEGER,
    created_at               TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at               TIMESTAMPTZ,
    created_by               VARCHAR(100),
    updated_by               VARCHAR(100),
    CONSTRAINT chk_consolidated_billing_day CHECK (consolidated_billing_day IS NULL OR consolidated_billing_day BETWEEN 1 AND 28)
);

CREATE TABLE credit_profiles (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    customer_id           UUID NOT NULL UNIQUE REFERENCES customers (id) ON DELETE CASCADE,
    total_loans_count     INTEGER NOT NULL DEFAULT 0,
    active_loans_count    INTEGER NOT NULL DEFAULT 0,
    default_count         INTEGER NOT NULL DEFAULT 0,
    total_repaid_amount   NUMERIC(19,4) NOT NULL DEFAULT 0,
    credit_score          INTEGER NOT NULL DEFAULT 850,
    risk_band             VARCHAR(10) NOT NULL DEFAULT 'LOW',
    last_evaluated_at     TIMESTAMPTZ
);

CREATE TABLE processed_events (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    loan_id          UUID NOT NULL,
    event_type       VARCHAR(30) NOT NULL,
    event_timestamp  TIMESTAMPTZ NOT NULL,
    processed_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (loan_id, event_type, event_timestamp)
);
