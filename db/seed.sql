-- Sample book. Ids are fixed so the API tests and the demo can name them.
-- Times are relative to the moment this file loads, so the three queries
-- keep returning the intended rows whenever the database is created.
-- Day-old rows are clamped to the start of this month so the monthly totals
-- stay the same when the file is loaded in the first few days of a month.
--
-- Customers
--   1 Tariro Moyo      sends most of the sample transfers
--   2 Blessing Ncube   sends the rest, including one from last month
--   3 Chiedza Dube     has a saved recipient and has never sent
--
-- Recipients
--   1 Amina Hassan     belongs to Tariro
--   2 John Banda       belongs to Tariro
--   3 Grace Phiri      belongs to Blessing
--   4 Peter Okonkwo    belongs to Chiedza
--
-- Transfers worth pointing at in the demo
--   1 PENDING, two hours old     (query a)
--   2 PENDING, fifteen minutes   (too new for query a)
--   3 PAID                       (cancel returns 409)
--   7 PENDING, three hours old   (query a)
--   8 PAID, previous month       (left out of query b)

INSERT INTO customers (id, name) OVERRIDING SYSTEM VALUE VALUES
    (1, 'Tariro Moyo'),
    (2, 'Blessing Ncube'),
    (3, 'Chiedza Dube');

INSERT INTO recipients (id, customer_id, name) OVERRIDING SYSTEM VALUE VALUES
    (1, 1, 'Amina Hassan'),
    (2, 1, 'John Banda'),
    (3, 2, 'Grace Phiri'),
    (4, 3, 'Peter Okonkwo');

INSERT INTO transfers (
    id, customer_id, recipient_id, amount, fee, total, status, created_at
) OVERRIDING SYSTEM VALUE VALUES
    (1,  1, 1, 100.00,  3.00,  103.00, 'PENDING',   now() - INTERVAL '2 hours'),
    (2,  1, 2,  50.00,  2.00,   52.00, 'PENDING',   now() - INTERVAL '15 minutes'),
    (3,  1, 1, 200.00,  6.00,  206.00, 'PAID',      GREATEST(now() - INTERVAL '1 day', date_trunc('month', now()))),
    (4,  1, 2,  10.00,  2.00,   12.00, 'FAILED',    GREATEST(now() - INTERVAL '3 days', date_trunc('month', now()))),
    (5,  1, 1, 1000.00, 30.00, 1030.00, 'CANCELLED', GREATEST(now() - INTERVAL '4 days', date_trunc('month', now()))),
    (6,  2, 3,  80.00,  2.40,   82.40, 'PAID',      GREATEST(now() - INTERVAL '2 days', date_trunc('month', now()))),
    (7,  2, 3,  66.67,  2.00,   68.67, 'PENDING',   now() - INTERVAL '3 hours'),
    (8,  2, 3, 150.00,  4.50,  154.50, 'PAID',      date_trunc('month', now()) - INTERVAL '1 day'),
    (9,  1, 2,  25.00,  2.00,   27.00, 'FAILED',    GREATEST(now() - INTERVAL '6 hours', date_trunc('month', now()))),
    (10, 2, 3, 500.00, 15.00,  515.00, 'CANCELLED', GREATEST(now() - INTERVAL '12 hours', date_trunc('month', now())));

ALTER TABLE customers ALTER COLUMN id RESTART WITH 4;
ALTER TABLE recipients ALTER COLUMN id RESTART WITH 5;
ALTER TABLE transfers ALTER COLUMN id RESTART WITH 11;
