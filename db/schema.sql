-- Wiremit transfers. Money is numeric, never floating point.
-- The recipient composite key stops a transfer from naming one customer
-- while pointing at another customer's recipient.

CREATE TABLE customers (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT customers_name_not_blank CHECK (length(btrim(name)) > 0)
);

CREATE TABLE recipients (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    name VARCHAR(200) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT recipients_name_not_blank CHECK (length(btrim(name)) > 0),
    CONSTRAINT recipients_customer_fk FOREIGN KEY (customer_id) REFERENCES customers (id),
    CONSTRAINT recipients_id_customer_unique UNIQUE (id, customer_id)
);

CREATE TABLE transfers (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    recipient_id BIGINT NOT NULL,
    amount NUMERIC(12, 2) NOT NULL,
    fee NUMERIC(12, 2) NOT NULL,
    total NUMERIC(12, 2) NOT NULL,
    status VARCHAR(20) NOT NULL,
    idempotency_key VARCHAR(80),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT transfers_customer_fk FOREIGN KEY (customer_id) REFERENCES customers (id),
    CONSTRAINT transfers_recipient_fk FOREIGN KEY (recipient_id) REFERENCES recipients (id),
    CONSTRAINT transfers_recipient_belongs_to_customer_fk
        FOREIGN KEY (recipient_id, customer_id) REFERENCES recipients (id, customer_id),
    CONSTRAINT transfers_amount_range CHECK (amount >= 10.00 AND amount <= 1000.00),
    CONSTRAINT transfers_fee_matches_rule CHECK (fee = GREATEST(ROUND(amount * 0.03, 2), 2.00)),
    CONSTRAINT transfers_total_is_sum CHECK (total = amount + fee),
    CONSTRAINT transfers_status_check CHECK (status IN ('PENDING', 'PAID', 'FAILED', 'CANCELLED')),
    CONSTRAINT transfers_idempotency_key_unique UNIQUE (idempotency_key)
);

-- Ops queue: pending rows old enough to chase.
CREATE INDEX transfers_pending_created_at_idx
    ON transfers (created_at)
    WHERE status = 'PENDING';

-- Customer history, newest first.
CREATE INDEX transfers_customer_created_at_idx
    ON transfers (customer_id, created_at DESC);
