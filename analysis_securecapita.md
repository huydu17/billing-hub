# 🔍 Phân Tích Source Code: SecureCapita

## 📌 Tổng Quan Dự Án

**SecureCapita** là một ứng dụng quản lý hóa đơn và khách hàng (Invoice & Customer Management) với hệ thống bảo mật nâng cao. Đây là backend REST API được xây dựng bằng Spring Boot, thiết kế để kết nối với frontend Angular.

---

## 🏗️ Kiến Trúc

```mermaid
graph TB
    CLIENT["Angular Frontend"]
    
    subgraph "Spring Boot Backend"
        FILTER["CustomAuthorizationFilter<br/>(JWT Filter)"]
        RESOURCE["Resource Layer<br/>(REST Controllers)"]
        SERVICE["Service Layer"]
        REPO["Repository Layer<br/>(Custom JDBC + JPA)"]
        PROVIDER["TokenProvider<br/>(JWT Auth0)"]
        EVENT["Event System<br/>(ApplicationEvent)"]
        REPORT["Report Generator<br/>(Apache POI)"]
    end

    DB[("MySQL Database")]
    EMAIL["📧 Gmail SMTP"]
    SMS["📱 Twilio SMS"]

    CLIENT -->|"HTTP + JWT Bearer"| FILTER
    FILTER --> RESOURCE
    RESOURCE --> SERVICE
    RESOURCE --> PROVIDER
    SERVICE --> REPO
    SERVICE --> EMAIL
    SERVICE --> SMS
    REPO --> DB
    RESOURCE --> EVENT
    EVENT --> REPO
    RESOURCE --> REPORT
```

**Pattern chính:** Layered Architecture (Resource → Service → Repository)

---

## 🛠️ Công Nghệ Sử Dụng

| Thành phần | Công nghệ | Version |
|---|---|---|
| **Core Framework** | Spring Boot | 3.1.1 |
| **Language** | Java | 18 |
| **Security** | Spring Security 6 | - |
| **ORM** | Spring Data JPA + Hibernate | - |
| **JDBC Raw** | NamedParameterJdbcTemplate | - |
| **Database** | MySQL | 8.0.33 |
| **Authentication** | JWT (Auth0 java-jwt) | 4.2.1 |
| **MFA / 2FA** | Twilio SDK | 9.2.0 |
| **Email** | Spring Mail + Gmail SMTP | - |
| **User-Agent Parse** | YAUAA (Yet Another User Agent Analyzer) | 7.16.0 |
| **Report Export** | Apache POI (Excel XLSX) | 5.2.3 |
| **Code Utils** | Lombok, Apache Commons Lang3 | - |
| **Build Tool** | Maven | - |

---

## 📦 Cấu Trúc Package

```
io.getarrays.securecapita/
├── Application.java              # Entry point
├── configuration/                # SecurityConfig (Spring Security 6)
├── constant/                     # PUBLIC_URLS, DATE_FORMAT, TOKEN_PREFIX...
├── domain/                       # Entity & Domain Models
│   ├── Customer.java             # @Entity - Khách hàng
│   ├── Invoice.java              # @Entity - Hóa đơn
│   ├── User.java                 # POJO (không phải @Entity - dùng JDBC)
│   ├── Role.java                 # POJO
│   ├── UserPrincipal.java        # Spring Security UserDetails
│   ├── UserEvent.java            # Activity log
│   ├── Stats.java                # Dashboard stats (customers, invoices, billing)
│   └── HttpResponse.java         # Wrapper response chuẩn hóa
├── dto/
│   └── UserDTO.java              # Data Transfer Object (che giấu sensitive fields)
├── dtomapper/                    # UserDTOMapper (mapping User ↔ UserDTO)
├── enumeration/
│   ├── EventType.java            # LOGIN_ATTEMPT, PROFILE_UPDATE, MFA_UPDATE...
│   ├── RoleType.java             # ROLE_USER, ROLE_MANAGER, ROLE_ADMIN, ROLE_SYSADMIN
│   └── VerificationType.java     # ACCOUNT, PASSWORD
├── event/
│   └── NewUserEvent.java         # Spring ApplicationEvent
├── exception/
│   └── ApiException.java         # Custom Runtime Exception
├── filter/
│   └── CustomAuthorizationFilter # JWT validation filter (per request)
├── form/                         # Request body DTOs (validation)
│   ├── LoginForm.java
│   ├── UpdateForm.java
│   ├── UpdatePasswordForm.java
│   ├── NewPasswordForm.java
│   └── SettingsForm.java
├── handler/
│   ├── CustomAccessDeniedHandler          # 403 Forbidden handler
│   └── CustomAuthenticationEntryPoint     # 401 Unauthorized handler
├── listener/
│   └── NewUserEventListener.java  # Lắng nghe event → ghi log DB
├── provider/
│   └── TokenProvider.java         # Tạo/validate JWT Access + Refresh token
├── query/                         # SQL query constants (raw JDBC)
│   ├── UserQuery.java
│   ├── RoleQuery.java
│   ├── EventQuery.java
│   └── CustomerQuery.java
├── report/
│   └── CustomerReport.java        # Xuất danh sách khách hàng → Excel (.xlsx)
├── repository/                    # Interface + Impl pattern
│   ├── UserRepository.java (interface)
│   ├── implementation/UserRepositoryImpl.java  # JDBC thuần
│   ├── RoleRepository / RoleRepositoryImpl     # JDBC thuần
│   ├── EventRepository / EventRepositoryImpl   # JDBC thuần
│   ├── CustomerRepository (interface JPA)      # Spring Data JPA
│   └── InvoiceRepository (interface JPA)       # Spring Data JPA
├── resource/                      # REST Controllers
│   ├── UserResource.java          # /user/** endpoints
│   └── CustomerResource.java      # /customer/** endpoints
├── rowmapper/                     # ResultSet → Domain Object mappers
├── service/                       # Service interfaces + implementations
└── utils/                         # ExceptionUtils, UserUtils
```

---

## ✅ Những Tính Năng Đã Hoàn Thành

### 🔐 Hệ Thống Bảo Mật (User Management)

| # | Tính năng | Trạng thái |
|---|---|---|
| 1 | Đăng ký tài khoản + xác minh email | ✅ Done |
| 2 | Đăng nhập với JWT (Access Token + Refresh Token) | ✅ Done |
| 3 | Two-Factor Authentication qua SMS (Twilio) | ✅ Done |
| 4 | Chống brute-force - khóa tài khoản sau 6 lần đăng nhập sai | ✅ Done |
| 5 | Reset mật khẩu (gửi link qua email, hết hạn 24h) | ✅ Done |
| 6 | Cập nhật thông tin cá nhân (profile, avatar) | ✅ Done |
| 7 | Quản lý Role & Permission (ACL) - 4 levels | ✅ Done |
| 8 | Activity log tracking (IP, Device, Browser, Date, Event type) | ✅ Done |
| 9 | Bật/tắt MFA, cập nhật mật khẩu khi đã đăng nhập | ✅ Done |
| 10 | Upload ảnh đại diện (MultipartFile) | ✅ Done |
| 11 | Refresh Token tự động | ✅ Done |

### 👥 Quản Lý Khách Hàng (Customer)

| # | Tính năng | Trạng thái |
|---|---|---|
| 1 | CRUD Customer (tên, email, phone, địa chỉ, trạng thái, loại) | ✅ Done |
| 2 | Tìm kiếm khách hàng theo tên (có phân trang) | ✅ Done |
| 3 | Xuất danh sách khách hàng ra Excel (.xlsx) | ✅ Done |
| 4 | Dashboard stats (total customers, invoices, billed amount) | ✅ Done |

### 🧾 Quản Lý Hóa Đơn (Invoice)

| # | Tính năng | Trạng thái |
|---|---|---|
| 1 | Tạo hóa đơn mới | ✅ Done |
| 2 | Thêm hóa đơn vào khách hàng | ✅ Done |
| 3 | Xem danh sách hóa đơn (phân trang) | ✅ Done |
| 4 | Xem chi tiết hóa đơn + khách hàng sở hữu | ✅ Done |

---

## 🏛️ Điểm Đáng Chú Ý Về Kiến Trúc

### Điểm Mạnh
- **Hybrid Repository Pattern**: User/Role/Event dùng JDBC thuần (NamedParameterJdbcTemplate) → kiểm soát SQL 100%. Customer/Invoice dùng Spring Data JPA → nhanh gọn.
- **Event-Driven Activity Tracking**: `ApplicationEventPublisher` + `NewUserEventListener` → ghi log hoạt động bất đồng bộ sạch sẽ.
- **Stateless JWT**: Access Token (ngắn) + Refresh Token (dài), không lưu session phía server.
- **Custom Security Handlers**: 401 và 403 response JSON nhất quán thay vì HTML mặc định.
- **Multi-Profile Config**: `application-dev.yml` và `application-prod.yml` tách biệt môi trường.
- **YAUAA**: Parse User-Agent để lưu device/browser vào activity log.

### Điểm Cần Cải Thiện (Hiện Tại)
- `TimeUnit.SECONDS.sleep()` trong controller → giả lập độ trễ, không nên để trong production.
- Image lưu tại `~/Downloads/images/` → nên dùng S3/cloud storage.
- `System.out.println(verificationUrl)` trong production code → nên xóa, dùng logger.
- Chưa có Swagger/OpenAPI documentation.
- Chưa có unit test (test folder trống).
- JWT secret hardcode trong `application-dev.yml`.

---

## 🚀 Hướng Phát Triển Tiếp Theo

### 🔴 Ưu Tiên Cao (Core Business Expansion)

#### 1. 📊 Dashboard & Analytics Nâng Cao
- Biểu đồ doanh thu theo tháng/quý/năm
- Top 10 khách hàng doanh thu cao nhất
- Thống kê hóa đơn theo trạng thái (pending/paid/overdue)
- Export báo cáo PDF (iText/JasperReports)

#### 2. 💰 Quản Lý Thanh Toán (Payment Tracking)
- Theo dõi trạng thái thanh toán (Paid, Pending, Overdue, Partial)
- Tích hợp cổng thanh toán (Stripe / PayPal API)
- Gửi nhắc nhở tự động khi hóa đơn sắp đến hạn
- Lịch sử thanh toán chi tiết

#### 3. 📧 Email Notification System
- Template email đẹp hơn (Thymeleaf HTML)
- Tự động gửi hóa đơn PDF đính kèm email cho khách hàng
- Nhắc nhở hóa đơn quá hạn qua email/SMS

### 🟡 Ưu Tiên Trung Bình (System Improvements)

#### 4. 📁 File Storage Nâng Cao
- Tích hợp **AWS S3** hoặc **MinIO** cho lưu trữ ảnh/file
- Upload và preview PDF hóa đơn
- Quản lý attachment cho từng invoice

#### 5. 🔎 Advanced Search & Filtering
- Full-text search (Elasticsearch hoặc MySQL FULLTEXT)
- Lọc hóa đơn theo khoảng thời gian, số tiền, trạng thái
- Lọc khách hàng theo type (person/institution), status

#### 6. 📱 API Rate Limiting & Throttling
- Giới hạn số request/phút per user (Bucket4j / Redis)
- Bảo vệ endpoint `/user/login` khỏi brute-force tốt hơn

#### 7. 🧪 Testing Coverage
- Unit test với JUnit 5 + Mockito
- Integration test với @SpringBootTest + Testcontainers (MySQL)
- API test với MockMvc

#### 8. 📖 API Documentation
- Tích hợp **Springdoc OpenAPI (Swagger UI)**
- Tự động sinh tài liệu API từ annotations

### 🟢 Ưu Tiên Thấp (Future Features)

#### 9. 🤖 AI/ML Features (Trendy)
- **Dự đoán khách hàng có nguy cơ không thanh toán** (ML model)
- **Tự động phân loại khách hàng** (clustering)
- **Chatbot hỗ trợ** tích hợp OpenAI API

#### 10. 🔔 Real-time Notifications
- WebSocket / Server-Sent Events cho thông báo real-time
- Thông báo khi có hóa đơn mới, khách hàng cập nhật

#### 11. 🌐 Multi-tenancy
- Hỗ trợ nhiều công ty/tổ chức trên cùng một hệ thống
- Tenant isolation (schema-based hoặc row-based)

#### 12. 📦 Microservices Migration
- Tách `user-service`, `customer-service`, `invoice-service`
- API Gateway (Spring Cloud Gateway)
- Service discovery (Eureka)
- Message broker (Kafka/RabbitMQ) cho async communication

#### 13. 🐳 DevOps & Infrastructure
- Dockerfile + Docker Compose
- CI/CD pipeline (GitHub Actions)
- Kubernetes deployment (Helm charts)
- Monitoring (Prometheus + Grafana)
- Distributed logging (ELK Stack)

---

## 📊 Đánh Giá Tổng Thể

```
Bảo mật:           ████████░░  80% (Rất tốt, có thể thêm rate limiting)
Business Logic:    ██████░░░░  60% (Cơ bản tốt, cần mở rộng payment)
Code Quality:      ███████░░░  70% (Clean, cần thêm tests + docs)
Scalability:       █████░░░░░  50% (Monolith, cần cloud storage, caching)
Documentation:     ███░░░░░░░  30% (Chủ yếu qua code comments)
```

**Tổng kết**: Đây là một **training project rất chất lượng** với nền tảng bảo mật vững chắc. Hướng phát triển thực tế nhất là: thêm **payment tracking**, **PDF generation**, **email templates**, và **unit tests** để đưa lên production.
