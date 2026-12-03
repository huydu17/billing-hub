/*
 * ==============================================================================
 * FLYWAY V1 MIGRATION: BILLING HUB — B2B SUBSCRIPTION BILLING & CRM SYSTEM
 * MySQL / MariaDB — Engine: InnoDB — Charset: utf8mb4
 * Matches all 20 JPA Entities in vn.java.b2bsystem.entity (snake_case)
 * ==============================================================================
 */

SET FOREIGN_KEY_CHECKS = 0;

-- ============================================================================
-- 1. USERS & RBAC
-- ============================================================================

CREATE TABLE IF NOT EXISTS users (
    id         BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    first_name VARCHAR(50)  NOT NULL,
    last_name  VARCHAR(50)  NOT NULL,
    email      VARCHAR(100) NOT NULL,
    password   VARCHAR(255) DEFAULT NULL,
    address    VARCHAR(255) DEFAULT NULL,
    phone      VARCHAR(30)  DEFAULT NULL,
    title      VARCHAR(50)  DEFAULT NULL,
    bio        VARCHAR(255) DEFAULT NULL,
    enabled    BIT(1)       NOT NULL DEFAULT 0,
    non_locked BIT(1)       NOT NULL DEFAULT 1,
    using_mfa  BIT(1)       NOT NULL DEFAULT 0,
    created_at DATETIME(6)  DEFAULT CURRENT_TIMESTAMP(6),
    image_url  VARCHAR(255) DEFAULT 'https://cdn-icons-png.flaticon.com/512/149/149071.png',
    CONSTRAINT UQ_Users_Email UNIQUE (email)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS roles (
    id          BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(50)  NOT NULL,
    description VARCHAR(255) DEFAULT NULL,
    created_at  DATETIME(6)  DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT UQ_Roles_Name UNIQUE (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS permissions (
    id          BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    resource    VARCHAR(50)  NOT NULL,
    action      VARCHAR(50)  NOT NULL,
    description VARCHAR(255) DEFAULT NULL,
    CONSTRAINT UQ_Permissions_Name UNIQUE (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS user_roles (
    id          BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT      NOT NULL,
    role_id     BIGINT      NOT NULL,
    assigned_at DATETIME(6) DEFAULT CURRENT_TIMESTAMP(6),
    assigned_by BIGINT      DEFAULT NULL,
    CONSTRAINT UQ_UserRoles_User_Role UNIQUE (user_id, role_id),
    CONSTRAINT FK_UserRoles_User       FOREIGN KEY (user_id)     REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT FK_UserRoles_Role       FOREIGN KEY (role_id)     REFERENCES roles (id) ON DELETE RESTRICT,
    CONSTRAINT FK_UserRoles_AssignedBy FOREIGN KEY (assigned_by) REFERENCES users (id) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS role_permissions (
    id            BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    role_id       BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    CONSTRAINT UQ_RolePermissions_Role_Permission UNIQUE (role_id, permission_id),
    CONSTRAINT FK_RolePermissions_Role       FOREIGN KEY (role_id)       REFERENCES roles (id) ON DELETE CASCADE,
    CONSTRAINT FK_RolePermissions_Permission FOREIGN KEY (permission_id) REFERENCES permissions (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- ============================================================================
-- 2. SECURITY & VERIFICATIONS
-- ============================================================================

CREATE TABLE IF NOT EXISTS events (
    id          BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    type        VARCHAR(50)  NOT NULL,
    description VARCHAR(255) NOT NULL,
    CONSTRAINT UQ_Events_Type UNIQUE (type)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS user_events (
    id         BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT       NOT NULL,
    event_id   BIGINT       NOT NULL,
    device     VARCHAR(100) DEFAULT NULL,
    browser    VARCHAR(50)  DEFAULT NULL,
    ip_address VARCHAR(100) DEFAULT NULL,
    created_at DATETIME(6)  DEFAULT CURRENT_TIMESTAMP(6),
    INDEX IDX_UserEvents_UserId (user_id),
    CONSTRAINT FK_UserEvents_User  FOREIGN KEY (user_id)  REFERENCES users (id)  ON DELETE CASCADE,
    CONSTRAINT FK_UserEvents_Event FOREIGN KEY (event_id) REFERENCES events (id) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS account_verifications (
    id              BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT       NOT NULL,
    url             VARCHAR(255) NOT NULL,
    expiration_date DATETIME(6)  DEFAULT NULL,
    CONSTRAINT UQ_AccountVerifications_UserId UNIQUE (user_id),
    CONSTRAINT UQ_AccountVerifications_Url    UNIQUE (url),
    CONSTRAINT FK_AccountVerifications_User   FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS reset_password_verifications (
    id              BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT       NOT NULL,
    url             VARCHAR(255) NOT NULL,
    expiration_date DATETIME(6)  NOT NULL,
    CONSTRAINT UQ_ResetPasswordVerifications_UserId UNIQUE (user_id),
    CONSTRAINT UQ_ResetPasswordVerifications_Url    UNIQUE (url),
    CONSTRAINT FK_ResetPasswordVerifications_User   FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS two_factor_verifications (
    id              BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT      NOT NULL,
    code            VARCHAR(10) NOT NULL,
    expiration_date DATETIME(6) NOT NULL,
    CONSTRAINT UQ_TwoFactorVerifications_UserId UNIQUE (user_id),
    CONSTRAINT FK_TwoFactorVerifications_User   FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- ============================================================================
-- 3. B2B CRM & SERVICE CATALOG
-- ============================================================================

CREATE TABLE IF NOT EXISTS customers (
    id            BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(255) NOT NULL,
    email         VARCHAR(255) DEFAULT NULL,
    deleted_email VARCHAR(150) DEFAULT NULL,
    phone         VARCHAR(255) DEFAULT NULL,
    address       VARCHAR(255) DEFAULT NULL,
    type          VARCHAR(50)  NOT NULL,
    status        VARCHAR(50)  DEFAULT 'LEAD',
    is_deleted    BIT(1)       NOT NULL DEFAULT 0,
    deleted_at    DATETIME(6)  DEFAULT NULL,
    created_at    DATETIME(6)  DEFAULT CURRENT_TIMESTAMP(6),
    created_by    BIGINT       NOT NULL,
    CONSTRAINT UQ_Customers_Email UNIQUE (email),
    INDEX IDX_Customers_IsDeleted (is_deleted),
    INDEX IDX_Customers_Status    (status),
    CONSTRAINT FK_Customers_CreatedBy FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS customer_activities (
    id          BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT       NOT NULL,
    user_id     BIGINT       NOT NULL,
    action      VARCHAR(255) NOT NULL,
    notes       TEXT         DEFAULT NULL,
    created_at  DATETIME(6)  DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT FK_CustomerActivities_Customer FOREIGN KEY (customer_id) REFERENCES customers (id) ON DELETE CASCADE,
    CONSTRAINT FK_CustomerActivities_User     FOREIGN KEY (user_id)     REFERENCES users (id)     ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS services (
    id          BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(255)   NOT NULL,
    description VARCHAR(255)   DEFAULT NULL,
    price       DECIMAL(15, 2) NOT NULL,
    tax_rate    DECIMAL(5, 2)  NOT NULL DEFAULT 10.00,
    is_active   BIT(1)         NOT NULL DEFAULT 1,
    created_at  DATETIME(6)    DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6)    DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS service_price_history (
    id           BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    service_id   BIGINT         NOT NULL,
    old_price    DECIMAL(15, 2) NOT NULL,
    new_price    DECIMAL(15, 2) NOT NULL,
    old_tax_rate DECIMAL(5, 2)  NOT NULL,
    new_tax_rate DECIMAL(5, 2)  NOT NULL,
    changed_at   DATETIME(6)    DEFAULT CURRENT_TIMESTAMP(6),
    changed_by   BIGINT         DEFAULT NULL,
    CONSTRAINT FK_ServicePriceHistory_Service   FOREIGN KEY (service_id) REFERENCES services (id) ON DELETE CASCADE,
    CONSTRAINT FK_ServicePriceHistory_ChangedBy FOREIGN KEY (changed_by) REFERENCES users (id)    ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- ============================================================================
-- 4. SUBSCRIPTIONS, INVOICES & PAYMENTS
-- ============================================================================

CREATE TABLE IF NOT EXISTS subscriptions (
    id               BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    customer_id      BIGINT         NOT NULL,
    service_id       BIGINT         NOT NULL,
    status           VARCHAR(50)    DEFAULT 'ACTIVE',
    billing_cycle    VARCHAR(50)    NOT NULL,
    contracted_price DECIMAL(15, 2) NOT NULL,
    start_date       DATE           NOT NULL,
    end_date         DATE           DEFAULT NULL,
    next_bill_date   DATE           NOT NULL,
    created_by       BIGINT         NOT NULL,
    created_at       DATETIME(6)    DEFAULT CURRENT_TIMESTAMP(6),
    updated_at       DATETIME(6)    DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    INDEX IDX_Subscriptions_Status_NextBillDate (status, next_bill_date),
    CONSTRAINT FK_Subscriptions_Customer  FOREIGN KEY (customer_id) REFERENCES customers (id) ON DELETE CASCADE,
    CONSTRAINT FK_Subscriptions_Service   FOREIGN KEY (service_id)  REFERENCES services (id)  ON DELETE RESTRICT,
    CONSTRAINT FK_Subscriptions_CreatedBy FOREIGN KEY (created_by)  REFERENCES users (id)     ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS invoices (
    id                    BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    invoice_number        VARCHAR(255)   NOT NULL,
    customer_id           BIGINT         NOT NULL,
    subscription_id       BIGINT         DEFAULT NULL,
    subtotal              DECIMAL(15, 2) NOT NULL,
    discount              DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    tax_rate              DECIMAL(5, 2)  NOT NULL,
    tax_amount            DECIMAL(15, 2) NOT NULL,
    total_amount          DECIMAL(15, 2) NOT NULL,
    status                VARCHAR(50)    DEFAULT 'DRAFT',
    billing_period        VARCHAR(255)   NOT NULL,
    issue_date            DATE           NOT NULL,
    due_date              DATE           NOT NULL,
    notes                 TEXT           DEFAULT NULL,
    last_reminder_sent_at DATETIME(6)    DEFAULT NULL,
    created_by            BIGINT         NOT NULL,
    created_at            DATETIME(6)    DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT UQ_Invoices_InvoiceNumber UNIQUE (invoice_number),
    CONSTRAINT UQ_Invoices_Sub_Period    UNIQUE (subscription_id, billing_period),
    INDEX IDX_Invoices_Status_DueDate (status, due_date),
    CONSTRAINT FK_Invoices_Customer     FOREIGN KEY (customer_id)     REFERENCES customers (id)     ON DELETE CASCADE,
    CONSTRAINT FK_Invoices_Subscription FOREIGN KEY (subscription_id) REFERENCES subscriptions (id) ON DELETE SET NULL,
    CONSTRAINT FK_Invoices_CreatedBy    FOREIGN KEY (created_by)      REFERENCES users (id)         ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS invoice_items (
    id          BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    invoice_id  BIGINT         NOT NULL,
    service_id  BIGINT         DEFAULT NULL,
    description VARCHAR(255)   NOT NULL,
    quantity    INT            NOT NULL DEFAULT 1,
    unit_price  DECIMAL(15, 2) NOT NULL,
    amount      DECIMAL(15, 2) NOT NULL,
    INDEX IDX_InvoiceItems_InvoiceId (invoice_id),
    CONSTRAINT FK_InvoiceItems_Invoice FOREIGN KEY (invoice_id) REFERENCES invoices (id) ON DELETE CASCADE,
    CONSTRAINT FK_InvoiceItems_Service FOREIGN KEY (service_id) REFERENCES services (id) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS payments (
    id             BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    invoice_id     BIGINT         NOT NULL,
    amount         DECIMAL(15, 2) NOT NULL,
    method         VARCHAR(50)    NOT NULL,
    status         VARCHAR(50)    DEFAULT 'PENDING',
    reference_code VARCHAR(255)   DEFAULT NULL,
    notes          TEXT           DEFAULT NULL,
    paid_at        DATETIME(6)    DEFAULT CURRENT_TIMESTAMP(6),
    recorded_by    BIGINT         NOT NULL,
    INDEX IDX_Payments_Status_PaidAt (status, paid_at),
    CONSTRAINT FK_Payments_Invoice    FOREIGN KEY (invoice_id)  REFERENCES invoices (id) ON DELETE RESTRICT,
    CONSTRAINT FK_Payments_RecordedBy FOREIGN KEY (recorded_by) REFERENCES users (id)    ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- ============================================================================
-- 5. SYSTEM SETTINGS & AUDIT LOGS
-- ============================================================================

CREATE TABLE IF NOT EXISTS system_settings (
    id              BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    company_name    VARCHAR(255) NOT NULL,
    tax_code        VARCHAR(255) DEFAULT NULL,
    address         VARCHAR(255) DEFAULT NULL,
    phone           VARCHAR(255) DEFAULT NULL,
    email           VARCHAR(255) DEFAULT NULL,
    logo_url        VARCHAR(255) DEFAULT NULL,
    default_vat     VARCHAR(255) DEFAULT NULL,
    currency        VARCHAR(255) DEFAULT NULL,
    bank_info       TEXT         DEFAULT NULL,
    bank_account    VARCHAR(255) DEFAULT NULL,
    bank_name       VARCHAR(255) DEFAULT NULL,
    billing_day     INT          DEFAULT NULL,
    auto_send_email BIT(1)       DEFAULT NULL,
    auto_suspend    BIT(1)       DEFAULT NULL,
    created_at      DATETIME(6)  DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)  DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS system_audit_logs (
    id          BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    entity_name VARCHAR(255) NOT NULL,
    entity_id   VARCHAR(255) NOT NULL,
    action      VARCHAR(255) NOT NULL,
    old_value   TEXT         DEFAULT NULL,
    new_value   TEXT         DEFAULT NULL,
    changed_by  BIGINT       DEFAULT NULL,
    changed_at  DATETIME(6)  DEFAULT CURRENT_TIMESTAMP(6),
    INDEX IDX_SystemAuditLogs_Entity (entity_name, entity_id),
    CONSTRAINT FK_SystemAuditLogs_ChangedBy FOREIGN KEY (changed_by) REFERENCES users (id) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

SET FOREIGN_KEY_CHECKS = 1;
