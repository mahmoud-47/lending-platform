CREATE TABLE loans (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    loan_ref            VARCHAR(20) NOT NULL UNIQUE,
    customer_id         UUID NOT NULL,
    product_id          UUID NOT NULL,
    principal_amount    NUMERIC(19,4) NOT NULL,
    outstanding_balance NUMERIC(19,4) NOT NULL,
    status              VARCHAR(12) NOT NULL,
    repayment_structure VARCHAR(12) NOT NULL,
    billing_cycle_type  VARCHAR(15) NOT NULL,
    tenure_type         VARCHAR(10) NOT NULL,
    tenure_value        INTEGER NOT NULL,
    disbursed_at        TIMESTAMPTZ,
    maturity_date       DATE,
    due_date            DATE,
    overdue_at          TIMESTAMPTZ,
    written_off_at      TIMESTAMPTZ,
    cancelled_at        TIMESTAMPTZ,
    notes               TEXT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ,
    created_by          VARCHAR(100),
    updated_by          VARCHAR(100)
);

CREATE INDEX idx_loans_status ON loans (status);
CREATE INDEX idx_loans_customer_id ON loans (customer_id);
CREATE INDEX idx_loans_due_date ON loans (due_date);
CREATE INDEX idx_loans_status_due_date ON loans (status, due_date);

CREATE TABLE installments (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    loan_id             UUID NOT NULL REFERENCES loans (id) ON DELETE CASCADE,
    installment_number  INTEGER NOT NULL,
    principal_amount    NUMERIC(19,4) NOT NULL,
    fee_amount          NUMERIC(19,4) NOT NULL,
    total_due           NUMERIC(19,4) NOT NULL,
    amount_paid         NUMERIC(19,4) NOT NULL DEFAULT 0,
    due_date            DATE NOT NULL,
    paid_at             TIMESTAMPTZ,
    status              VARCHAR(10) NOT NULL DEFAULT 'PENDING',
    UNIQUE (loan_id, installment_number)
);

CREATE INDEX idx_installments_loan_id ON installments (loan_id);
CREATE INDEX idx_installments_status_due_date ON installments (status, due_date);

CREATE TABLE loan_fee_records (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    loan_id        UUID NOT NULL REFERENCES loans (id) ON DELETE CASCADE,
    installment_id UUID REFERENCES installments (id) ON DELETE SET NULL,
    fee_type       VARCHAR(15) NOT NULL,
    description    VARCHAR(255),
    amount         NUMERIC(19,4) NOT NULL,
    charged_for    DATE NOT NULL,
    charged_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    waived         BOOLEAN NOT NULL DEFAULT false,
    UNIQUE (loan_id, fee_type, charged_for)
);

CREATE TABLE repayments (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    loan_id        UUID NOT NULL REFERENCES loans (id) ON DELETE CASCADE,
    installment_id UUID REFERENCES installments (id) ON DELETE SET NULL,
    amount         NUMERIC(19,4) NOT NULL,
    reference      VARCHAR(100) NOT NULL UNIQUE,
    channel        VARCHAR(30) NOT NULL,
    status         VARCHAR(12) NOT NULL DEFAULT 'SUCCESSFUL',
    repaid_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    notes          TEXT
);

CREATE INDEX idx_repayments_loan_id ON repayments (loan_id);

CREATE TABLE sweep_run (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    job_name         VARCHAR(30) NOT NULL,
    attempt_number   INTEGER NOT NULL,
    started_at       TIMESTAMPTZ NOT NULL,
    completed_at     TIMESTAMPTZ,
    status           VARCHAR(12) NOT NULL,
    loans_processed  INTEGER NOT NULL DEFAULT 0,
    loans_failed     INTEGER NOT NULL DEFAULT 0,
    error_summary    TEXT
);

CREATE INDEX idx_sweep_run_job_name_started_at ON sweep_run (job_name, started_at);
