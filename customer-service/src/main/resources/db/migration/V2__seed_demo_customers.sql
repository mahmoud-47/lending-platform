-- Demo seed data. UUIDs are fixed so auth-service's seed users can reference them directly
-- (the two databases can't be joined across services, so the ids are just kept in sync by hand).
INSERT INTO customers (id, first_name, last_name, email, phone, national_id, date_of_birth, address,
                        status, loan_limit, consolidated_billing_day, created_by, updated_by)
VALUES
    ('11111111-1111-1111-1111-111111111111', 'Amara', 'Diallo', 'amara.diallo@example.com',
     '+221700000001', 'NID-DEMO-001', '1990-04-12', 'Dakar, Senegal', 'ACTIVE', 10000, NULL, 'seed', 'seed'),
    ('22222222-2222-2222-2222-222222222222', 'Kwame', 'Mensah', 'kwame.mensah@example.com',
     '+233200000002', 'NID-DEMO-002', '1988-11-03', 'Accra, Ghana', 'ACTIVE', 25000, 25, 'seed', 'seed');

INSERT INTO credit_profiles (id, customer_id, total_loans_count, active_loans_count, default_count,
                              total_repaid_amount, credit_score, risk_band)
VALUES
    (gen_random_uuid(), '11111111-1111-1111-1111-111111111111', 0, 0, 0, 0, 850, 'LOW'),
    (gen_random_uuid(), '22222222-2222-2222-2222-222222222222', 0, 0, 0, 0, 850, 'LOW');
