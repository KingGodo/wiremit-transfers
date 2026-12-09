-- (a) PENDING transfers that have been waiting for more than an hour.
-- Oldest first, so the queue reads like work to clear.
-- A transfer created during a demo is too new to appear here.
-- Cancelling transfer 1 removes it from this list.

SELECT
    t.id,
    c.name AS customer_name,
    r.name AS recipient_name,
    t.amount,
    t.fee,
    t.total,
    t.created_at
FROM transfers t
JOIN customers c ON c.id = t.customer_id
JOIN recipients r ON r.id = t.recipient_id
WHERE t.status = 'PENDING'
  AND t.created_at < now() - INTERVAL '1 hour'
ORDER BY t.created_at ASC, t.id ASC;

-- (b) Amount sent and fees charged per customer for the current calendar month.
-- Highest amount first. Customers with no transfer this month are omitted.
-- Every status counts: a cancelled transfer was still created this month.
-- A transfer you create during the demo is included, and it stays included after cancel.
-- Seed only, before any demo writes: Tariro Moyo 1385.00 / 45.00, then Blessing Ncube 646.67 / 19.40.
-- Transfer 8 sits on the last day of the previous month and is left out.

SELECT
    c.id AS customer_id,
    c.name AS customer_name,
    SUM(t.amount) AS total_amount,
    SUM(t.fee) AS total_fees
FROM customers c
JOIN transfers t ON t.customer_id = c.id
WHERE t.created_at >= date_trunc('month', now())
  AND t.created_at < date_trunc('month', now()) + INTERVAL '1 month'
GROUP BY c.id, c.name
ORDER BY total_amount DESC, c.name ASC;

-- (c) Customers who have never sent a transfer.
-- Chiedza Dube has a saved recipient and still belongs on this list.

SELECT
    c.id,
    c.name
FROM customers c
WHERE NOT EXISTS (
    SELECT 1
    FROM transfers t
    WHERE t.customer_id = c.id
)
ORDER BY c.id;
