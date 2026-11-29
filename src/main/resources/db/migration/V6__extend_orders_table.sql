ALTER TABLE orders
    ADD COLUMN shipping JSONB,
    ADD COLUMN checkout_key VARCHAR(128),
    ADD CONSTRAINT uq_orders_checkout_key UNIQUE(checkout_key);