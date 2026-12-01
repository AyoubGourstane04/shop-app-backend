CREATE TABLE inventory_adjustments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,

    product_id UUID NOT NULL REFERENCES products(id),
    admin_id UUID NOT NULL REFERENCES users(id),

    idempotency_key VARCHAR(128) NOT NULL,
    delta INTEGER NOT NULL CHECK (delta <> 0),
    reason VARCHAR(500) NOT NULL,

    available_after INTEGER NOT NULL
        CHECK (available_after >= 0),

    reserved_after INTEGER NOT NULL
        CHECK (reserved_after >= 0),

    CONSTRAINT uq_inventory_adjustment_key
        UNIQUE (idempotency_key)
);

CREATE INDEX idx_inventory_adjustments_product
    ON inventory_adjustments (product_id, created_at DESC);