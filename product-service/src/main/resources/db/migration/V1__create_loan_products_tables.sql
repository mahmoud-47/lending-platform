CREATE TABLE loan_products (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name                VARCHAR(100) NOT NULL UNIQUE,
    description         TEXT,
    min_amount          NUMERIC(19,4) NOT NULL,
    max_amount          NUMERIC(19,4) NOT NULL,
    tenure_type         VARCHAR(10) NOT NULL,
    tenure_structure    VARCHAR(10) NOT NULL,
    tenure_value        INTEGER,
    min_tenure          INTEGER,
    max_tenure          INTEGER,
    repayment_structure VARCHAR(12) NOT NULL,
    installment_count   INTEGER,
    billing_cycle_type  VARCHAR(15) NOT NULL,
    active              BOOLEAN NOT NULL DEFAULT true,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ,
    created_by          VARCHAR(100),
    updated_by          VARCHAR(100)
);

CREATE TABLE product_fees (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id     UUID NOT NULL REFERENCES loan_products (id) ON DELETE CASCADE,
    fee_type       VARCHAR(15) NOT NULL,
    charge_mode    VARCHAR(10) NOT NULL,
    amount         NUMERIC(19,4),
    rate           NUMERIC(7,4),
    days_after_due INTEGER,
    UNIQUE (product_id, fee_type)
);

CREATE INDEX idx_loan_products_active ON loan_products (active);
