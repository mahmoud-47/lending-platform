CREATE TABLE idempotency_keys (
    idempotency_key VARCHAR(255) PRIMARY KEY,
    customer_id     UUID NOT NULL REFERENCES customers (id),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);
