CREATE INDEX idx_orders_user_created_at_id
    ON orders (user_id, created_at, id);

CREATE INDEX idx_order_items_order_id
    ON order_items (order_id);