CREATE TABLE IF NOT EXISTS checkout_idempotency_keys (
    id BIGINT NOT NULL AUTO_INCREMENT,
    scope_key VARCHAR(100) NOT NULL,
    idempotency_key VARCHAR(255) NOT NULL,
    request_hash VARCHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL,
    order_id BIGINT NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_checkout_idempotency_scope_key UNIQUE (scope_key, idempotency_key),
    INDEX idx_checkout_idempotency_order_id (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
