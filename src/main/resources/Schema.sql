/*
 * ==============================================================================
 * DATABASE SCHEMA: B2B SUBSCRIPTION BILLING & CRM SYSTEM
 * MySQL / MariaDB — Engine: InnoDB — Charset: utf8mb4
 * ==============================================================================
 */

CREATE SCHEMA IF NOT EXISTS billing_hub;
USE billing_hub;

SET FOREIGN_KEY_CHECKS = 0;
SET NAMES 'utf8mb4';
SET TIME_ZONE = '+07:00';

-- ============================================================================
-- PHẦN 1: HỆ THỐNG USER & SECURITY
-- ============================================================================

DROP TABLE IF EXISTS UserPermissions;
DROP TABLE IF EXISTS RolePermissions;
DROP TABLE IF EXISTS UserRoles;
DROP TABLE IF EXISTS Roles;
DROP TABLE IF EXISTS Permissions;
DROP TABLE IF EXISTS AccountVerifications;
DROP TABLE IF EXISTS ResetPasswordVerifications;
DROP TABLE IF EXISTS TwoFactorVerifications;
DROP TABLE IF EXISTS UserEvents;
DROP TABLE IF EXISTS Events;
DROP TABLE IF EXISTS Users;
DROP TABLE IF EXISTS SystemSettings;
DROP TABLE IF EXISTS SystemAuditLogs;
DROP TABLE IF EXISTS Payments;
DROP TABLE IF EXISTS InvoiceItems;
DROP TABLE IF EXISTS Invoices;
DROP TABLE IF EXISTS Subscriptions;
DROP TABLE IF EXISTS ServicePriceHistory;
DROP TABLE IF EXISTS Services;
DROP TABLE IF EXISTS CustomerActivities;
DROP TABLE IF EXISTS Customers;

CREATE TABLE Users
(
    id         BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT PRIMARY KEY,
    first_name VARCHAR(50)      NOT NULL,
    last_name  VARCHAR(50)      NOT NULL,
    email      VARCHAR(100)     NOT NULL,
    password   VARCHAR(255)     DEFAULT NULL,
    address    VARCHAR(255)     DEFAULT NULL,
    phone      VARCHAR(30)      DEFAULT NULL,
    title      VARCHAR(50)      DEFAULT NULL,
    bio        VARCHAR(255)     DEFAULT NULL,
    enabled    BOOLEAN          DEFAULT FALSE,
    non_locked BOOLEAN          DEFAULT TRUE,
    using_mfa  BOOLEAN          DEFAULT FALSE,
    created_at DATETIME         DEFAULT CURRENT_TIMESTAMP,
    image_url  VARCHAR(255)     DEFAULT 'https://cdn-icons-png.flaticon.com/512/149/149071.png',
    CONSTRAINT UQ_Users_Email UNIQUE (email)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ============================================================================
-- PHẦN 2: RBAC — ROLE-BASED ACCESS CONTROL
-- ============================================================================

CREATE TABLE Roles
(
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(50)     NOT NULL,
    description VARCHAR(255)    DEFAULT NULL,
    created_at  DATETIME        DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT UQ_Roles_Name UNIQUE (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE Permissions
(
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100)    NOT NULL,
    resource    VARCHAR(50)     NOT NULL,
    action      VARCHAR(50)     NOT NULL,
    description VARCHAR(255)    DEFAULT NULL,
    CONSTRAINT UQ_Permissions_Name UNIQUE (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE UserRoles
(
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT UNSIGNED NOT NULL,
    role_id     BIGINT UNSIGNED NOT NULL,
    assigned_at DATETIME        DEFAULT CURRENT_TIMESTAMP,
    assigned_by BIGINT UNSIGNED DEFAULT NULL,
    CONSTRAINT UQ_UserRoles_User_Role UNIQUE (user_id, role_id),
    FOREIGN KEY (user_id)     REFERENCES Users (id) ON DELETE CASCADE,
    FOREIGN KEY (role_id)     REFERENCES Roles (id) ON DELETE RESTRICT,
    FOREIGN KEY (assigned_by) REFERENCES Users (id) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE RolePermissions
(
    id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    role_id       BIGINT UNSIGNED NOT NULL,
    permission_id BIGINT UNSIGNED NOT NULL,
    CONSTRAINT UQ_RolePermissions_Role_Permission UNIQUE (role_id, permission_id),
    FOREIGN KEY (role_id)       REFERENCES Roles (id) ON DELETE CASCADE,
    FOREIGN KEY (permission_id) REFERENCES Permissions (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE UserPermissions
(
    id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id       BIGINT UNSIGNED NOT NULL,
    permission_id BIGINT UNSIGNED NOT NULL,
    is_granted    BOOLEAN         NOT NULL DEFAULT TRUE,
    assigned_at   DATETIME        DEFAULT CURRENT_TIMESTAMP,
    assigned_by   BIGINT UNSIGNED DEFAULT NULL,
    CONSTRAINT UQ_UserPermissions_User_Permission UNIQUE (user_id, permission_id),
    FOREIGN KEY (user_id)       REFERENCES Users (id) ON DELETE CASCADE,
    FOREIGN KEY (permission_id) REFERENCES Permissions (id) ON DELETE CASCADE,
    FOREIGN KEY (assigned_by)   REFERENCES Users (id) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ============================================================================
-- PHẦN 3: SECURITY & VERIFICATION
-- ============================================================================

CREATE TABLE Events
(
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    type        VARCHAR(50)     NOT NULL,
    description VARCHAR(255)    NOT NULL,
    CONSTRAINT UQ_Events_Type UNIQUE (type)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE UserEvents
(
    id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT UNSIGNED NOT NULL,
    event_id   BIGINT UNSIGNED NOT NULL,
    device     VARCHAR(100)    DEFAULT NULL,
    browser    VARCHAR(50)     DEFAULT NULL, -- Added for FE sync
    ip_address VARCHAR(100)    DEFAULT NULL,
    created_at DATETIME        DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id)  REFERENCES Users (id) ON DELETE CASCADE,
    FOREIGN KEY (event_id) REFERENCES Events (id) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE INDEX IDX_UserEvents_UserId ON UserEvents (user_id);

CREATE TABLE AccountVerifications
(
    id      BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NOT NULL,
    url     VARCHAR(255)    NOT NULL,
    CONSTRAINT UQ_AccountVerifications_UserId UNIQUE (user_id),
    CONSTRAINT UQ_AccountVerifications_Url    UNIQUE (url),
    FOREIGN KEY (user_id) REFERENCES Users (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE ResetPasswordVerifications
(
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT UNSIGNED NOT NULL,
    url             VARCHAR(255)    NOT NULL,
    expiration_date DATETIME        NOT NULL,
    CONSTRAINT UQ_ResetPasswordVerifications_UserId UNIQUE (user_id),
    CONSTRAINT UQ_ResetPasswordVerifications_Url    UNIQUE (url),
    FOREIGN KEY (user_id) REFERENCES Users (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE TwoFactorVerifications
(
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT UNSIGNED NOT NULL,
    code            VARCHAR(10)     NOT NULL,
    expiration_date DATETIME        NOT NULL,
    CONSTRAINT UQ_TwoFactorVerifications_UserId UNIQUE (user_id),
    FOREIGN KEY (user_id) REFERENCES Users (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ============================================================================
-- PHẦN 4: B2B CRM & BILLING
-- ============================================================================
CREATE TABLE Customers
(
    id             BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name           VARCHAR(100)     NOT NULL,
    email          VARCHAR(100)     DEFAULT NULL,
    deleted_email  VARCHAR(150)     DEFAULT NULL,
    phone          VARCHAR(30)      DEFAULT NULL,
    address        VARCHAR(255)     DEFAULT NULL,
    type           ENUM('INDIVIDUAL', 'ENTERPRISE') NOT NULL,
    status         ENUM('LEAD', 'ACTIVE', 'SUSPENDED', 'CHURNED') DEFAULT 'LEAD',
    is_deleted     BOOLEAN          DEFAULT FALSE,
    deleted_at     DATETIME         DEFAULT NULL,
    created_at     DATETIME         DEFAULT CURRENT_TIMESTAMP,
    created_by     BIGINT UNSIGNED  NOT NULL,
    CONSTRAINT UQ_Customers_Email UNIQUE (email),
    FOREIGN KEY (created_by) REFERENCES Users (id) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE INDEX IDX_Customers_IsDeleted ON Customers (is_deleted);
CREATE INDEX IDX_Customers_Status    ON Customers (status);

CREATE TABLE CustomerActivities
(
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT UNSIGNED NOT NULL,
    user_id     BIGINT UNSIGNED NOT NULL,
    action      VARCHAR(100)    NOT NULL,
    notes       TEXT            DEFAULT NULL,
    created_at  DATETIME        DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (customer_id) REFERENCES Customers (id) ON DELETE CASCADE,
    FOREIGN KEY (user_id)     REFERENCES Users (id) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE Services
(
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100)   NOT NULL,
    description VARCHAR(255)   DEFAULT NULL,
    price       DECIMAL(15, 2) NOT NULL,
    tax_rate    DECIMAL(5, 2)  NOT NULL DEFAULT 10.00,
    is_active   BOOLEAN        DEFAULT TRUE,
    created_at  DATETIME       DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME       DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE ServicePriceHistory
(
    id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    service_id   BIGINT UNSIGNED NOT NULL,
    old_price    DECIMAL(15, 2)  NOT NULL,
    new_price    DECIMAL(15, 2)  NOT NULL,
    old_tax_rate DECIMAL(5, 2)   NOT NULL,
    new_tax_rate DECIMAL(5, 2)   NOT NULL,
    changed_at   DATETIME        DEFAULT CURRENT_TIMESTAMP,
    changed_by   BIGINT UNSIGNED DEFAULT NULL,
    FOREIGN KEY (service_id) REFERENCES Services (id) ON DELETE CASCADE,
    FOREIGN KEY (changed_by) REFERENCES Users (id) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE Subscriptions
(
    id               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    customer_id      BIGINT UNSIGNED NOT NULL,
    service_id       BIGINT UNSIGNED NOT NULL,
    status           ENUM('ACTIVE', 'EXPIRING', 'CANCELLED') DEFAULT 'ACTIVE',
    billing_cycle    ENUM('MONTHLY', 'QUARTERLY', 'YEARLY')  NOT NULL,
    contracted_price DECIMAL(15, 2)  NOT NULL,
    start_date       DATE            NOT NULL,
    end_date         DATE            DEFAULT NULL,
    next_bill_date   DATE            NOT NULL,
    created_by       BIGINT UNSIGNED NOT NULL,
    created_at       DATETIME        DEFAULT CURRENT_TIMESTAMP,
    updated_at       DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (customer_id) REFERENCES Customers (id) ON DELETE CASCADE,
    FOREIGN KEY (service_id)  REFERENCES Services (id) ON DELETE RESTRICT,
    FOREIGN KEY (created_by)  REFERENCES Users (id) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE Invoices
(
    id              BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT PRIMARY KEY,
    invoice_number  VARCHAR(100)     NOT NULL,
    customer_id     BIGINT UNSIGNED  NOT NULL,
    subscription_id BIGINT UNSIGNED  DEFAULT NULL,
    subtotal        DECIMAL(15, 2)   NOT NULL,
    discount        DECIMAL(15, 2)   NOT NULL DEFAULT 0.00,
    tax_rate        DECIMAL(5, 2)    NOT NULL,
    tax_amount      DECIMAL(15, 2)   NOT NULL,
    total_amount    DECIMAL(15, 2)   NOT NULL,
    status          ENUM('DRAFT', 'ISSUED', 'PAID', 'OVERDUE', 'CANCELLED') DEFAULT 'DRAFT',
    billing_period  VARCHAR(20)      NOT NULL,
    issue_date      DATE             NOT NULL,
    due_date        DATE             NOT NULL,
    notes           TEXT             DEFAULT NULL,
    created_by      BIGINT UNSIGNED  NOT NULL,
    created_at      DATETIME         DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT UQ_Invoices_InvoiceNumber UNIQUE (invoice_number),
    CONSTRAINT UQ_Invoices_Sub_Period    UNIQUE (subscription_id, billing_period),
    FOREIGN KEY (customer_id)     REFERENCES Customers (id) ON DELETE CASCADE,
    FOREIGN KEY (subscription_id) REFERENCES Subscriptions (id) ON DELETE SET NULL,
    FOREIGN KEY (created_by)      REFERENCES Users (id) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE InvoiceItems
(
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    invoice_id  BIGINT UNSIGNED NOT NULL,
    service_id  BIGINT UNSIGNED DEFAULT NULL,
    description VARCHAR(255)   NOT NULL,
    quantity    INT            NOT NULL DEFAULT 1,
    unit_price  DECIMAL(15, 2) NOT NULL,
    amount      DECIMAL(15, 2) NOT NULL,
    FOREIGN KEY (invoice_id) REFERENCES Invoices (id) ON DELETE CASCADE,
    FOREIGN KEY (service_id) REFERENCES Services (id) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE INDEX IDX_InvoiceItems_InvoiceId ON InvoiceItems (invoice_id);

CREATE TABLE Payments
(
    id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    invoice_id     BIGINT UNSIGNED NOT NULL,
    amount         DECIMAL(15, 2)  NOT NULL,
    method         ENUM('BANK_TRANSFER', 'CASH', 'CARD', 'CREDIT_CARD', 'OTHER') NOT NULL, -- Sync: Added CREDIT_CARD
    status         ENUM('PENDING', 'CONFIRMED', 'REJECTED') DEFAULT 'PENDING',
    reference_code VARCHAR(100)    DEFAULT NULL,
    paid_at        DATETIME        DEFAULT CURRENT_TIMESTAMP,
    confirmed_at   DATETIME        DEFAULT NULL, -- Added for FE sync
    confirmed_by   BIGINT UNSIGNED DEFAULT NULL, -- Added for FE sync (Accountant)
    recorded_by    BIGINT UNSIGNED NOT NULL,
    FOREIGN KEY (invoice_id)   REFERENCES Invoices (id) ON DELETE RESTRICT,
    FOREIGN KEY (confirmed_by) REFERENCES Users (id) ON DELETE SET NULL,
    FOREIGN KEY (recorded_by)  REFERENCES Users (id) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE SystemSettings
(
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    `key`       VARCHAR(100)    NOT NULL, -- VD: 'company_logo', 'default_vat', 'billing_day'
    `value`     TEXT            NOT NULL,
    description VARCHAR(255)    DEFAULT NULL,
    updated_at  DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    updated_by  BIGINT UNSIGNED DEFAULT NULL,
    CONSTRAINT UQ_SystemSettings_Key UNIQUE (`key`),
    FOREIGN KEY (updated_by) REFERENCES Users (id) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;


CREATE TABLE SystemAuditLogs
(
    id          BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT PRIMARY KEY,
    entity_name VARCHAR(50)      NOT NULL,
    entity_id   VARCHAR(36)      NOT NULL,
    action      VARCHAR(50)      NOT NULL,
    old_value   TEXT             DEFAULT NULL,
    new_value   TEXT             DEFAULT NULL,
    changed_by  BIGINT UNSIGNED  DEFAULT NULL,
    changed_at  DATETIME         DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (changed_by) REFERENCES Users (id) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE INDEX IDX_SystemAuditLogs_Entity ON SystemAuditLogs (entity_name, entity_id);
