-- Demo seed data so the platform is immediately explorable after startup.
INSERT INTO loan_products (id, name, description, min_amount, max_amount, tenure_type, tenure_structure,
                            tenure_value, min_tenure, max_tenure, repayment_structure, installment_count,
                            billing_cycle_type, active, created_by, updated_by)
VALUES
    ('33333333-3333-3333-3333-333333333333', 'QuickLoan30D',
     '30-day short-term loan, repaid in one lump sum', 500, 5000, 'DAYS', 'FIXED', 30, NULL, NULL,
     'LUMP_SUM', NULL, 'INDIVIDUAL', true, 'seed', 'seed'),
    ('44444444-4444-4444-4444-444444444444', 'InstallmentLoan6M',
     '6-month loan repaid in 3 equal instalments', 1000, 50000, 'MONTHS', 'FIXED', 6, NULL, NULL,
     'INSTALLMENT', 3, 'INDIVIDUAL', true, 'seed', 'seed');

INSERT INTO product_fees (id, product_id, fee_type, charge_mode, amount, rate, days_after_due)
VALUES
    (gen_random_uuid(), '33333333-3333-3333-3333-333333333333', 'SERVICE_FEE', 'PERCENTAGE', NULL, 2.5, NULL),
    (gen_random_uuid(), '33333333-3333-3333-3333-333333333333', 'DAILY_FEE', 'FLAT', 5, NULL, NULL),
    (gen_random_uuid(), '33333333-3333-3333-3333-333333333333', 'LATE_FEE', 'FLAT', 50, NULL, 5),
    (gen_random_uuid(), '44444444-4444-4444-4444-444444444444', 'SERVICE_FEE', 'PERCENTAGE', NULL, 3.0, NULL),
    (gen_random_uuid(), '44444444-4444-4444-4444-444444444444', 'LATE_FEE', 'FLAT', 100, NULL, 3);
