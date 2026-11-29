DROP INDEX IF EXISTS idx_inventory_product_id;
DROP INDEX IF EXISTS idx_payments_idempotency;
DROP INDEX IF EXISTS idx_users_email;

ALTER TABLE payments
    ADD CONSTRAINT fk_payments_order
    FOREIGN KEY (order_id) REFERENCES orders(id);

ALTER TABLE inventory
    ADD CONSTRAINT fk_inventory_product
    FOREIGN KEY (product_id) REFERENCES products(id);

ALTER TABLE order_items
    DROP CONSTRAINT chk_order_items_qty,
    ADD CONSTRAINT chk_order_items_qty CHECK (quantity > 0);

ALTER TABLE order_items
    ALTER COLUMN unit_price TYPE NUMERIC(12, 2);

ALTER TABLE payments
    ALTER COLUMN amount TYPE NUMERIC(12, 2);