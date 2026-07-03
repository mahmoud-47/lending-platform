ALTER TABLE product_fees
    ADD COLUMN service_fee_timing VARCHAR(20),
    ADD COLUMN days_after_disbursement INTEGER,
    ADD COLUMN accrual_grace_period_days INTEGER,
    ADD COLUMN max_accrual_amount NUMERIC(19,4);
