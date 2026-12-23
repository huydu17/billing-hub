# BillingHub — Enterprise B2B Billing & Invoice Management Platform (Backend)

[![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3-6DB33F?logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1?logo=mysql&logoColor=white)](https://www.mysql.com/)
[![Redis](https://img.shields.io/badge/Redis-7-DC382D?logo=redis&logoColor=white)](https://redis.io/)
[![RabbitMQ](https://img.shields.io/badge/RabbitMQ-3.13-FF6600?logo=rabbitmq&logoColor=white)](https://www.rabbitmq.com/)
[![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)](https://www.docker.com/)
[![AWS](https://img.shields.io/badge/AWS-EC2%20%7C%20S3-232F3E?logo=amazonaws&logoColor=white)](https://aws.amazon.com/)

A production-deployed B2B SaaS backend built with **Java 21** and **Spring Boot 3** to automate the complete enterprise billing lifecycle: B2B CRM, multi-item recurring subscriptions, per-item VAT invoicing, PDF generation, partial payments, automated dunning, fine-grained RBAC security, and asynchronous event processing.

- **Live Demo:** https://billinghub.duckdns.org
- **Frontend Repository:** https://github.com/huydu17/billing-hub-fe

### Demo Account

| Role | Email | Password |
|---|---|---|
| Demo User (Manager) | `demo@billinghub.vn` | `Demo123@` |

> **Note:** Please avoid modifying core system configurations in the shared demo environment.

---

## System Architecture

```mermaid
flowchart TB
    Client["Web Browser (React 19 SPA)"] --> Nginx["Nginx Reverse Proxy (HTTPS / TLS on AWS EC2)"]
    Nginx --> FE["Frontend Container (Static SPA)"]
    Nginx --> API["Spring Boot 3 API (Java 21)"]

    API --> MySQL[("MySQL 8.0 + Flyway Migrations")]
    API --> Redis[("Redis 7 (Blacklist / Rate Limit / SETNX)")]
    API --> MQ["RabbitMQ 3.13 (Topic Exchange + Retry + DLQ)"]
    API --> S3["AWS S3 (Avatars & Company Logos)"]

    MQ --> Consumer["BillingEmailConsumer (Async PDF + Email)"]
    Consumer --> MySQL
    Consumer --> Redis
    Consumer --> SMTP["SMTP / Mail Service"]
    API --> Twilio["Twilio SMS (2FA OTP)"]
```

---

## Core Business Modules (11 Modules)

| Module | Controller | Key Capabilities |
|---|---|---|
| **Authentication & 2FA** | `AuthController` | JWT access/refresh tokens, SMS/email 2FA verification, password reset, logout via Redis blacklist |
| **RBAC & Access Control** | `RoleController` | 4 roles (`ADMIN`, `MANAGER`, `SALE`, `ACCOUNTANT`), 11 fine-grained permissions enforced via `@PreAuthorize` |
| **User Management** | `UserController` | Staff lifecycle, role assignment, profile & avatar upload to AWS S3 |
| **B2B CRM** | `CustomerController` | Enterprise customer directory, tax codes, status transitions, activity timeline |
| **Service Catalog** | `ServiceController` | Recurring/one-time services, default VAT rates, price history tracking |
| **Subscriptions** | `SubscriptionController` | Multi-item recurring subscriptions, billing cycles, cross-module status guards |
| **Invoicing & PDF** | `InvoiceController` | Per-item VAT calculation, lifecycle (`DRAFT` → `ISSUED` → `PARTIAL` → `PAID` / `OVERDUE`), OpenPDF rendering |
| **Payments** | `PaymentController` | Full & partial payment recording, automatic invoice balance & status reconciliation |
| **Auto-Billing & Dunning** | Scheduled Services | Automated recurring invoice generation and a 15-day dunning lifecycle (reminders, auto-suspend, auto-reactivate, churn) |
| **Dashboard & Analytics** | `DashboardController` | Revenue trends, aging receivables, invoice distribution, subscription KPIs |
| **Audit Logs & Settings** | `AuditLogController`, `SystemSettingController` | AOP-based security/business audit trail, company branding & billing settings |

---

## Key Engineering Highlights

### 1. Multi-Layered Security
- **Stateless JWT + Refresh Token Flow** via custom Spring Security filter chain (`CustomAuthorizationFilter`).
- **Redis Token Blacklisting** on logout and password/role changes with TTL matching remaining token lifetime.
- **Redis Rate Limiting** to mitigate brute-force login and sensitive endpoint abuse (`RateLimiterService`).
- **Fine-Grained RBAC** with `@PreAuthorize` across controllers and AOP-powered audit logging.

### 2. Reliable Asynchronous Processing (RabbitMQ + Redis)
Heavy I/O tasks (PDF invoice rendering and email notifications) are decoupled from HTTP requests and scheduled jobs:

```mermaid
flowchart LR
    Tx["DB Transaction Commit"] -->|"AFTER_COMMIT Event"| Pub["BillingEventPublisher"]
    Pub --> Ex["billing.events.exchange (Topic)"]
    Ex --> Q1["billing.invoice.email.queue"]
    Ex --> Q2["billing.dunning.email.queue"]
    Q1 --> Con["BillingEmailConsumer"]
    Q2 --> Con
    Con -->|"SETNX Idempotency (24h TTL)"| Redis["Redis"]
    Con -->|"3 Retries (Exponential Backoff) Failed"| DLX["billing.dlx.exchange -> billing.dlq"]
```

- **Transactional Safety:** `@TransactionalEventListener(phase = AFTER_COMMIT)` guarantees messages are published only after database commits succeed.
- **Retry & Dead Letter Queue (DLQ):** Failed deliveries retry up to 3 times with exponential backoff (`2s → 4s → 8s`) before routing to `billing.dlq` for inspection.
- **Idempotent Consumers:** Redis `SETNX` locks (`mq:processed:{eventId}`, 24h TTL) prevent duplicate emails under at-least-once delivery, releasing the lock on failure so retries still execute.
- **N+1 Prevention:** Dedicated `LEFT JOIN FETCH` queries (`findByIdWithDetails`) load invoice graphs safely outside HTTP sessions (`open-in-view: false`).

### 3. Testing, Containerization & CI/CD
- **85 Automated Unit Tests** with JUnit 5 & Mockito covering services, dunning logic, RabbitMQ producer/consumer, and idempotency edge cases.
- **Flyway Schema Migrations** (`V1`–`V3`) with `hibernate.ddl-auto: validate` in production.
- **Multi-Stage Docker Build** (`maven:3.9.9-eclipse-temurin-21-alpine` → `eclipse-temurin:21-jre-alpine`).
- **3-Stage GitHub Actions CI/CD** (`.github/workflows/deploy.yml`): Maven Unit Tests → Docker Hub Build & Push → SSH Deploy to AWS EC2 (`docker-compose.prod.yml` orchestrating 5 services behind Nginx HTTPS).

---

## Project Structure

```text
billing-hub/
├── .github/workflows/deploy.yml       # 3-stage CI/CD pipeline (Test -> Build -> Deploy EC2)
├── docker-compose.yml                 # Local development stack (MySQL, Redis, RabbitMQ, BE)
├── docker-compose.prod.yml            # Production stack (5 services behind host Nginx HTTPS)
├── Dockerfile                         # Multi-stage Java 21 build
├── pom.xml
└── src/
    ├── main/java/vn/java/b2bsystem/
    │   ├── aspect/                    # Audit logging AOP aspects
    │   ├── configuration/             # Security, CORS, Redis, S3, OpenAPI configs
    │   ├── controller/                # 11 REST API controllers
    │   ├── dto/ & dtomapper/          # Request/Response DTOs & mappers
    │   ├── entity/ & enumeration/     # JPA entities & domain enums
    │   ├── exception/                 # Centralized @RestControllerAdvice handler
    │   ├── filter/ & provider/        # JWT authorization filter & token provider
    │   ├── messaging/                 # RabbitMQ config, events, publisher & consumer
    │   ├── repository/                # Spring Data JPA repositories
    │   └── service/                   # Service interfaces & implementations
    ├── main/resources/
    │   ├── application.yml
    │   └── db/migration/              # Flyway SQL migrations (V1 - V3)
    └── test/                          # 85 JUnit 5 & Mockito unit tests
```

---

## Getting Started

### Prerequisites
- **Java 21** (JDK 21)
- **Docker & Docker Compose**

### 1. Configure Environment Variables
Copy the template and update credentials (never commit `.env`):

```bash
cp .env.example .env
```

Key environment variables (see `.env.example` for the full list):
- `DB_HOST`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD` — MySQL connection
- `REDIS_HOST`, `REDIS_PORT` — Redis instance
- `RABBITMQ_ENABLED`, `RABBITMQ_HOST`, `RABBITMQ_USERNAME`, `RABBITMQ_PASSWORD` — RabbitMQ broker
- `JWT_SECRET` — Strong random secret (≥ 64 chars for HMAC512)
- `MAIL_HOST`, `MAIL_USERNAME`, `MAIL_PASSWORD` — SMTP server
- `AWS_S3_ENABLED`, `AWS_ACCESS_KEY`, `AWS_SECRET_KEY`, `AWS_S3_BUCKET` — Optional S3 file storage
- `TWILIO_ENABLED`, `TWILIO_SID`, `TWILIO_TOKEN`, `TWILIO_FROM` — Optional 2FA SMS

### 2. Run Infrastructure Services (MySQL, Redis, RabbitMQ)
```bash
docker compose up -d mysql redis rabbitmq
```
- RabbitMQ Management UI: `http://localhost:15672`

### 3. Run the Backend Locally
```bash
./mvnw spring-boot:run
```
- API Base URL: `http://localhost:8081`
- Health Check: `http://localhost:8081/actuator/health`
- Swagger UI (when `SWAGGER_ENABLED=true`): `http://localhost:8081/swagger-ui.html`

### 4. Run Unit Tests
```bash
./mvnw test
```

---

## Author

**Nguyen Huy Du** — Software Engineer (Java / Full-stack)
- GitHub: https://github.com/huydu17
- Email: nguyenhuydu17@gmail.com
