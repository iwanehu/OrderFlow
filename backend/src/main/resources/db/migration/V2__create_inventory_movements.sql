
CREATE TABLE inventory_movements (
    id BIGSERIAL PRIMARY KEY,
    product_id BIGINT NOT NULL,
    quantity_change INTEGER NOT NULL,
    stock_after INTEGER NOT NULL,
    reason VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_inventory_product
        FOREIGN KEY (product_id)
        REFERENCES products(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_inventory_change
        CHECK (quantity_change <> 0),

    CONSTRAINT chk_inventory_stock
        CHECK (stock_after >= 0),

    CONSTRAINT chk_inventory_reason
        CHECK (length(trim(reason)) > 0)
);

CREATE INDEX idx_inventory_movements_product
    ON inventory_movements(product_id, created_at DESC);
