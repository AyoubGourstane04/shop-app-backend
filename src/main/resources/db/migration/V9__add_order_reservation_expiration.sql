ALTER TABLE orders
    ADD COLUMN expires_at TIMESTAMPTZ;

UPDATE orders
    SET expires_at = created_at + INTERVAL '15 minutes'
    WHERE status = 'PENDING';

CREATE INDEX idx_orders_pending_expiration
    ON orders (expires_at, id)
    WHERE status = 'PENDING';