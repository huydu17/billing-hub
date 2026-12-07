/*
 * ==============================================================================
 * FLYWAY V2 MIGRATION: MULTI-ITEM SUBSCRIPTIONS (1 Subscription = N Services x Qty)
 * ==============================================================================
 */

CREATE TABLE IF NOT EXISTS subscription_items (
    id              BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    subscription_id BIGINT         NOT NULL,
    service_id      BIGINT         NOT NULL,
    quantity        INT            NOT NULL DEFAULT 1,
    unit_price      DECIMAL(15, 2) NOT NULL,
    amount          DECIMAL(15, 2) NOT NULL,
    created_at      DATETIME(6)    DEFAULT CURRENT_TIMESTAMP(6),
    INDEX IDX_SubscriptionItems_SubId (subscription_id),
    CONSTRAINT FK_SubscriptionItems_Subscription FOREIGN KEY (subscription_id) REFERENCES subscriptions (id) ON DELETE CASCADE,
    CONSTRAINT FK_SubscriptionItems_Service      FOREIGN KEY (service_id)      REFERENCES services (id)      ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Cho phép subscriptions.service_id nhận NULL (dịch vụ chính / tương thích ngược)
ALTER TABLE subscriptions MODIFY COLUMN service_id BIGINT NULL;

-- Tự động migrate toàn bộ dữ liệu thuê bao cũ sang bảng subscription_items (idempotent)
INSERT INTO subscription_items (subscription_id, service_id, quantity, unit_price, amount, created_at)
SELECT s.id, s.service_id, 1, s.contracted_price, s.contracted_price, COALESCE(s.created_at, CURRENT_TIMESTAMP(6))
FROM subscriptions s
WHERE s.service_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM subscription_items si WHERE si.subscription_id = s.id
  );
