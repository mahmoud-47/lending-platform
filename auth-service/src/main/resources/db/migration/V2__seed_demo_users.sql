-- Demo seed data. Both passwords are "password123". customer_id matches the Amara Diallo row
-- seeded in customer-service's V2 migration (see that file's comment on why it's hardcoded).
INSERT INTO users (id, username, password_hash, role, customer_id)
VALUES
    (gen_random_uuid(), 'admin', '$2a$10$B9Aew2KdnQi/GUhOXulWJ.NWnROnTUxA0erSTsB.zjrTUlHzXUhuS', 'ADMIN', NULL),
    (gen_random_uuid(), 'amara', '$2a$10$xOqW5f7Nzgo6Rni8OLlChuz8gjNajPYFoGw6DQDLeOdtKlUEduNBq', 'CUSTOMER',
     '11111111-1111-1111-1111-111111111111');
