# TÀI LIỆU ĐẶC TẢ KIẾN TRÚC & THIẾT KẾ KỸ THUẬT BACKEND — MOVIEPTIT
**Enterprise Software Design Description & Backend Technical Specification (SDD / TDD — Full Edition)**

> Đối chiếu mã nguồn ngày 2026-12-08, commit `6910d62`.
>
> Cập nhật ngày 2026-12-26 tại `eeba5b0`. Sau mốc đặc tả, dự án đã bổ sung kiểm tra dữ liệu tạo tài khoản, giới hạn nhập sai OTP và ẩn thông tin soát vé trên sơ đồ ghế. Xem [hợp đồng API hiện hành](../04-api/endpoints.md) và [cách xác minh OTP](../06-integrations/email.md#otp). Đối chiếu lại các nhận định rủi ro và danh sách test ở cuối tài liệu với mã trên nhánh đang làm.

---

## Kiểm soát Tài liệu (Document Control)

| Thuộc tính | Giá trị |
| --- | --- |
| **Mã tài liệu** | `TDD-MPT-BE-001` |
| **Tên hệ thống** | MoviePTIT — Hệ thống Đặt vé & Vận hành Chuỗi Rạp Chiếu Phim Đa Chi nhánh |
| **Phạm vi đặc tả** | Toàn bộ mã nguồn & hạ tầng tầng Backend (`backend/`) — Java 21 / Spring Boot 3.4.0 |
| **Phiên bản** | `2.0.0` (Full Deep-Dive Edition — mở rộng đầy đủ cấp cột DB, từng endpoint, DTO, giao thức dây, FMEA, Runbook & hướng dẫn khắc phục) |
| **Chuẩn công nghệ phần mềm** | ISO/IEC/IEEE 42010 · IEEE 1016 (SDD) · Arc42 · C4 Model · STRIDE Threat Modeling · FMEA |
| **Ngày đối chiếu mã nguồn** | `2026-12-08` |
| **Nhánh & Commit nguồn** | `dev` · commit `6910d62` |
| **Độ phủ kiểm chứng** | 100% mã nguồn thực tế: **243** file Java main · **8** file resources (`application.yaml`, `V1`–`V7`) · **54** file test (**240** test methods) · **7** ADRs |
| **Đối tượng sử dụng** | Backend Engineers, Frontend Engineers, QA / SDET, Tech Lead / Solution Architect, DevOps / SRE |

### Lịch sử Phiên bản (Revision History)

| Phiên bản | Ngày | Commit | Tóm tắt thay đổi |
| --- | --- | --- | --- |
| `1.0.0` | `2026-12-08` | `6910d62` | Khởi tạo đặc tả tổng thể 12 chương từ kiểm toán toàn bộ mã nguồn backend. |
| `2.0.0` | `2026-12-08` | `6910d62` | Mở rộng chi tiết cấp doanh nghiệp: đầy đủ 50 services, từ điển dữ liệu từng cột của 21 bảng MySQL, kịch bản Lua Redis nguyên văn, STRIDE Threat Model, tách riêng từng dòng 114 endpoints & 65 mã lỗi, JSON DTO chuẩn, giao thức dây VNPay v2.1.0, FMEA, Runbook kèm SQL/Redis CLI chẩn đoán, bảng kiểm kê 54 file test và hướng dẫn khắc phục ở mức code + DDL `V8`. |

---

## Bảng Thuật ngữ Nghiệp vụ & Kỹ thuật (Glossary)

| Thuật ngữ | Định nghĩa trong hệ thống MoviePTIT |
| --- | --- |
| **Booking (Đơn đặt vé)** | Aggregate Root đại diện cho một giao dịch đặt 1–8 vé cùng một suất chiếu, có thể kèm bắp nước (`booking_foods`) và 1 mã khuyến mãi. Mã định danh nghiệp vụ dạng `BK-YYYYMMDD-XXXXXXXX`. |
| **Seat Hold (Giữ ghế 2 tầng)** | Cơ chế dành riêng ghế trong `booking.holdMinutes` (mặc định 6 phút) bằng cách khóa dòng `tickets` (`HOLDING`) trong MySQL kết hợp khóa có TTL `seat_hold:{showtimeId}:{seatId}` trong Redis ([ADR-0002](../08-decisions/0002-seat-hold-redis-and-db-lock.md)). |
| **POS / Counter Sale (Bán tại quầy)** | Luồng nhân viên (`STAFF`/`ADMIN`) tạo đơn trực tiếp cho khách vãng lai hoặc thành viên qua `POST /api/booking/staff`, cho phép bán trễ tới 15 phút sau giờ chiếu. |
| **Late Payment (Thanh toán trễ)** | Callback VNPay `00/00` đến sau khi ghế đã bị giải phóng (hết hạn/hủy) hoặc suất chiếu đã `CANCELLED`. Hệ thống không xuất vé mà ghi nhận `PaymentStatus.PAID`, đặt `BookingStatus.REFUND_REQUESTED` và `spendingRecorded = false` để hoàn tiền. |
| **Two-Phase Refund (Hoàn tiền 2 pha)** | Mẫu thiết kế tách thao tác gọi cổng VNPay ra khỏi DB transaction (`Propagation.NOT_SUPPORTED`): Tx1 (`REQUIRES_NEW`) ghi marker `PROCESSING` + `refundRequestId` rồi commit → gọi HTTP VNPay → Tx2 (`REQUIRES_NEW`) ghi kết quả ([ADR-0006](../08-decisions/0006-refund-commit-before-gateway.md)). |
| **Claim Lease (60s)** | Cơ chế chống gọi trùng hoàn tiền VNPay: nếu `refundGatewayStatus == PROCESSING` và `refundRequestedAt + 60s > now`, yêu cầu duyệt trùng trả về trạng thái hiện tại mà không gửi thêm request tới cổng. |
| **Single-Use Refresh Rotation** | Mỗi refresh token chỉ tồn tại một key `auth:refresh:active:{jti}` trong Redis và bị tiêu thụ nguyên tử bằng Lua CAS-Delete ngay khi xoay vòng ([ADR-0001](../08-decisions/0001-refresh-token-redis-single-use.md)). |
| **OSIV (`open-in-view: false`)** | Tắt việc giữ Hibernate `EntityManager` mở suốt HTTP request; mọi truy cập lazy & mapping DTO phải hoàn tất bên trong ranh giới `@Transactional` của Service ([ADR-0004](../08-decisions/0004-disable-open-session-in-view.md)). |
| **RoomTechnology vs ScreeningFormat** | Tách biệt phần cứng phòng chiếu (`STANDARD`, `IMAX`, `FOUR_DX`, `SCREEN_X`, `GOLD_CLASS`) khỏi định dạng bản phim của từng suất (`TWO_D`, `THREE_D`) ([ADR-0007](../08-decisions/0007-room-technology-vs-screening-format.md)). |
| **Payment Date Coalescing** | Quy ước tính ngày hạch toán doanh thu trong báo cáo: `COALESCE(p.paid_at, b.updated_at, b.created_at, :now)` (khác với Staff Business Date: `COALESCE(p.paid_at, b.created_at, :startOfDay)`). |

---

## Mục lục

1. [Tổng quan Hệ thống, Ngữ cảnh & Hạ tầng Runtime (C4 Level 1–2 + Deployment)](#1-tổng-quan-hệ-thống-ngữ-cảnh--hạ-tầng-runtime-c4-level-12--deployment)
2. [Kiến trúc Phần mềm, Danh mục 50 Services & Chiến lược Giao dịch (C4 Level 3)](#2-kiến-trúc-phần-mềm-danh-mục-50-services--chiến-lược-giao-dịch-c4-level-3)
3. [Mô hình Miền, Công thức Tài chính & Máy trạng thái Hình thức](#3-mô-hình-miền-công-thức-tài-chính--máy-trạng-thái-hình-thức)
4. [Kiến trúc Dữ liệu: Từ điển 21 Bảng MySQL, 23 Repositories, Flyway & Redis](#4-kiến-trúc-dữ-liệu-từ-điển-21-bảng-mysql-23-repositories-flyway--redis)
5. [Kiến trúc Bảo mật, Phân quyền & Mô hình Đe dọa STRIDE](#5-kiến-trúc-bảo-mật-phân-quyền--mô-hình-đe-dọa-stride)
6. [Đặc tả Giao diện API (114 Endpoints), Hợp đồng DTO, STOMP & 65 Mã lỗi](#6-đặc-tả-giao-diện-api-114-endpoints-hợp-đồng-dto-stomp--65-mã-lỗi)
7. [8 Luồng Kỹ thuật Cốt lõi (Sequence Diagrams & Edge-Case Analysis)](#7-8-luồng-kỹ-thuật-cốt-lõi-sequence-diagrams--edge-case-analysis)
8. [Đặc tả Tích hợp Hệ thống Bên ngoài & Giao thức Dây (Wire Contracts)](#8-đặc-tả-tích-hợp-hệ-thống-bên-ngoài--giao-thức-dây-wire-contracts)
9. [Yêu cầu Phi chức năng, Phân tích Lỗi (FMEA) & Sổ tay Vận hành (Runbook)](#9-yêu-cầu-phi-chức-năng-phân-tích-lỗi-fmea--sổ-tay-vận-hành-runbook)
10. [Chiến lược Kiểm thử, Kiểm kê 54 File Test (240 Methods) & Chất lượng Mã nguồn](#10-chiến-lược-kiểm-thử-kiểm-kê-54-file-test-240-methods--chất-lượng-mã-nguồn)
11. [Nhật ký Quyết định Kiến trúc (ADR-0001 đến ADR-0007)](#11-nhật-ký-quyết-định-kiến-trúc-adr-0001-đến-adr-0007)
12. [Sổ Đăng ký Rủi ro, Hướng dẫn Khắc phục Cấp Code & Lộ trình Cải tiến](#12-sổ-đăng-ký-rủi-ro-hướng-dẫn-khắc-phục-cấp-code--lộ-trình-cải-tiến)

---

## 1. Tổng quan Hệ thống, Ngữ cảnh & Hạ tầng Runtime (C4 Level 1–2 + Deployment)

### 1.1 Mục tiêu & Đặc trưng Kiến trúc

MoviePTIT Backend là một ứng dụng **Layered Modular Monolith** (Java 21, Spring Boot 3.4.0) phục vụ đồng thời 3 nhóm người dùng (Khách hàng Online, Nhân viên Quầy POS/Soát vé, Quản lý Chi nhánh & Quản trị viên Chuỗi) với các nguyên lý thiết kế trọng tâm:

- **Single Source of Truth tại Backend**: toàn bộ tính toán tiền tệ (`BigDecimal`, scale 2), kiểm tra tồn kho bắp nước, giới hạn mã khuyến mãi, điều kiện giữ ghế/hoàn vé và phạm vi dữ liệu theo chi nhánh đều do Backend thực thi; Frontend chỉ hiển thị.
- **Timezone nhất quán tuyệt đối (`Asia/Ho_Chi_Minh`, UTC+07:00)**: ứng dụng inject `Clock` từ [TimeConfig.java](../../backend/src/main/java/com/ltweb/backend/config/TimeConfig.java) và HikariCP chạy `SET time_zone = '+07:00'` cho mọi kết nối MySQL ([application.yaml](../../backend/src/main/resources/application.yaml#L21)).
- **Schema Governance nghiêm ngặt**: Flyway sở hữu 100% DDL (`V1`–`V7`), Hibernate chạy `ddl-auto: validate` và `open-in-view: false`.

### 1.2 Sơ đồ Ngữ cảnh & Triển khai Runtime (C4 Level 1–2 & Deployment View)

```mermaid
flowchart LR
    subgraph Clients["Tầng Client (Browser / External Caller)"]
        Customer["Khách hàng Online (React SPA :5173)"]
        Staff["Nhân viên Quầy POS & Check-in (:5173)"]
        Ops["Manager / Admin Portal (:5173)"]
    end

    subgraph Runtime["MoviePTIT Backend JVM (Java 21 · Spring Boot 3.4.0 · Port 8081 · Context /api)"]
        direction TB
        Sec["Security Filter Chain (CORS + JwtAuthenticationFilter + OAuth2)"]
        Api["REST MVC Layer (24 Controllers · 114 Endpoints · Max Upload 5MB/6MB)"]
        Stomp["STOMP / SockJS Broker (/api/ws -> /topic · StompInboundGuard)"]
        Sched["Single-Thread TaskScheduler (4 @Scheduled Jobs)"]
        LocalFS["Local Disk Store (uploads/movies · UUID.jpg/png/webp)"]
        Sec --> Api
    end

    subgraph Storage["Tầng Lưu trữ Nội bộ"]
        MySQL[("MySQL 8 :3306 / schema cinema · InnoDB utf8mb4 · Hikari +07:00")]
        Redis[("Redis :6379 · StringRedisSerializer · TTL & Lua CAS")]
    end

    subgraph External["Dịch vụ Bên ngoài (Internet)"]
        VNPay["VNPay Sandbox/Prod (Pay v2.1.0 · Merchant API · Timeout 5s/15s)"]
        Google["Google OAuth2 / OIDC (openid, profile, email)"]
        Gmail["Gmail SMTP (smtp.gmail.com:587 · STARTTLS · Timeout 5s)"]
    end

    Customer -->|"HTTPS JSON + Bearer JWT"| Sec
    Staff -->|"HTTPS JSON + Multipart QR"| Sec
    Ops -->|"HTTPS JSON + Binary XLSX"| Sec
    Customer -.->|"SockJS Subscribe /topic/showtime/{id}/seats"| Stomp
    Staff -.->|"SockJS Subscribe"| Stomp

    Api -->|"JPA/Hibernate (OSIV=false, Batch=50)"| MySQL
    Api -->|"String/Lua Ops"| Redis
    Api -->|"Read/Write Poster"| LocalFS
    Api -->|"After-Commit Broadcast"| Stomp
    Sched -->|"120s / 300s / 3600s / 03:00"| MySQL
    Sched -->|"Lua Release on Cleanup"| Redis

    Api <-->|"HTTPS JSON + HMAC-SHA512"| VNPay
    VNPay -->|"Server Callback GET /api/v1/vnpay/ipn"| Sec
    Customer <-->|"Authorization Code Flow"| Google
    Sec <-->|"Token & UserInfo Exchange"| Google
    Api -->|"Sync MIME + Inline ZXing QR / OTP"| Gmail
```

### 1.3 Ma trận Công nghệ, Phụ thuộc & Chuỗi Build (`pom.xml`)

Đối chiếu từ [pom.xml](../../backend/pom.xml):

| Nhóm | Artifact (`groupId:artifactId`) | Phiên bản | Mục đích & Lưu ý kỹ thuật |
| --- | --- | --- | --- |
| **Core** | `spring-boot-starter-parent`, `spring-boot-starter-web`, `spring-boot-starter-validation` | `3.4.0` (Java `21`) | Servlet MVC, Bean Validation (Jakarta), Jackson JSON |
| **Persistence** | `spring-boot-starter-data-jpa`, `mysql-connector-j`, `flyway-core`, `flyway-mysql` | Boot 3.4 managed | Hibernate `MySQLDialect`, Flyway SQL migrations |
| **Cache / Locks** | `spring-boot-starter-data-redis` | Boot 3.4 managed | Lettuce client, `RedisTemplate<String,String>` + `StringRedisTemplate` |
| **Security** | `spring-boot-starter-oauth2-resource-server`, `spring-boot-starter-oauth2-client` | Boot 3.4 managed | Nimbus JOSE/JWT HS512, Spring Security 6, Google OIDC |
| **Realtime** | `spring-boot-starter-websocket` | Boot 3.4 managed | STOMP subprotocol + SockJS fallback |
| **Mail & QR** | `spring-boot-starter-mail`, `com.google.zxing:core`, `com.google.zxing:javase` | `3.5.3` (ZXing) | Gmail SMTP MIME email; sinh QR `240×240` PNG & giải mã ảnh QR |
| **Code Gen** | `org.projectlombok:lombok` (`1.18.44`), `org.mapstruct:mapstruct` (`1.5.5.Final`), `lombok-mapstruct-binding` (`0.2.0`) | Pinned | Thứ tự annotation processor trong `maven-compiler-plugin:3.11.0`: Lombok → MapStruct → Binding; loại trừ Lombok khỏi fat JAR |
| **Export** | Thuần JDK `java.util.zip.ZipOutputStream` | Java 21 | **Không dùng Apache POI** — giảm kích thước artifact và bề mặt CVE |
| **QA & Style** | `spring-boot-starter-test`, `com.h2database:h2` (test), `spotless-maven-plugin` (`2.43.0`) + `googleJavaFormat` (`1.25.2`) | Pinned | Spotless chạy ở Maven phase `validate` với `ratchetFrom = bf27d26c04b17780279ead08e392de319651e475` và `<removeUnusedImports/>` |

**Chuẩn lệnh Build & Verification (chạy trong `backend/`):**
- Biên dịch nhanh: `.\mvnw.cmd -q -DskipTests compile`
- Kiểm thử + Spotless check: `.\mvnw.cmd test` (tách thư mục build khỏi IDE: `.\mvnw.cmd "-Dbackend.build.directory=target/verification" test`)
- Tự động chuẩn hóa format Java: `.\mvnw.cmd spotless:apply`
- Đóng gói fat JAR: `.\mvnw.cmd -q -DskipTests package`

---

## 2. Kiến trúc Phần mềm, Danh mục 50 Services & Chiến lược Giao dịch (C4 Level 3)

### 2.1 Kiến trúc Phân tầng & Quy tắc Phụ thuộc

1. **Điểm vào**: [BackendApplication.java](../../backend/src/main/java/com/ltweb/backend/BackendApplication.java) gắn `@SpringBootApplication`, `@EnableConfigurationProperties(VnpayProperties.class)`, `@EnableScheduling` (lưu ý: **chưa bật `@EnableAsync`**).
2. **Thống kê mã nguồn `backend/src/` (305 file)**:
   - `src/main/java` (**243 file**): `BackendApplication` (1), `config` (15), `controller` (24), `dto` (72: 2 root + 40 request + 30 response), `entity` (20), `enums` (20), `event` (1), `exception` (3), `job` (2), `mapper` (10), `repository` (23), `service` (50), `util` (2).
   - `src/main/resources` (**8 file**): `application.yaml` (1), `db/migration/V1..V7` (7).
   - `src/test/java` (**54 file**): 53 JUnit 5 test classes + `BackendServiceFixtures` (**240** test methods).
3. **Kỷ luật ranh giới tầng**:
   - `controller` chỉ xử lý HTTP binding, `@PreAuthorize`, `@Valid` và bọc `ApiResponse`. Không chứa logic nghiệp vụ *(ngoại lệ hiện tại: `CleanupController`, `MovieMediaController`, `PromotionController.validate`, `AuditLogController.toResponse`)*.
   - `service` không được phép gắn `@PreAuthorize` (kiểm chứng tự động bởi `RoleCheckPlacementTest`).
   - `mapper` chạy trong transaction của `service`; không trả Entity trực tiếp qua Jackson khi có quan hệ lazy.

### 2.2 Biểu đồ Cộng tác Hệ sinh thái Đặt vé & Thanh toán

```mermaid
flowchart TD
    BC["BookingController"] --> BS["BookingService (Facade)"]
    VPC["VnpayController"] --> VPS["VnpayService"]
    VPC --> VPCS["VnpayCallbackService"]

    BS --> BCS["BookingCheckoutService"]
    BS --> BCMD["BookingCommandService"]
    BS --> BQS["BookingQueryService"]
    BS --> BRS["BookingRefundService (NOT_SUPPORTED)"]
    BS --> BMS["BookingMembershipService"]

    BCS --> BPS["BookingPricingService"]
    BCS --> SCS["StaffCustomerService"]
    BCS --> FSS["FoodStockService"]
    BCS --> PS["PromotionService"]
    BCS --> BTE["BookingTransactionEffects"]
    BCS --> BAP["BookingAccessPolicy"]

    BCMD --> BPS
    BCMD --> BREL["BookingReleaseService"]
    BCMD --> BAP
    BCMD --> RP["RefundPolicy"]

    BRS -->|"Tx1/Tx2 REQUIRES_NEW"| VPG["VnpayRefundGateway (HTTP outside Tx)"]
    BRS --> BREL
    BRS --> PES["PaymentEventService"]
    BRS --> BAP
    BRS --> RP

    VPCS --> BREL
    VPCS --> PES
    VPCS --> BTE
    VPCS -->|"BookingPaidEvent"| MUL["MembershipUpdateListener (AFTER_COMMIT)"]
    VPCS -->|"BookingPaidEvent"| BTEL["BookingTicketEmailListener (AFTER_COMMIT)"]
    BCS -->|"BookingPaidEvent (POS CASH)"| MUL
    BCS -->|"BookingPaidEvent (POS CASH)"| BTEL

    MUL --> BMS
    BTEL --> ES["EmailService (SMTP + ZXing QR)"]
    BREL --> FSS
    BREL --> PS
    BREL --> BTE
    VPS -->|"Direct Refund"| BRS
```

### 2.3 Danh mục Đầy đủ Toàn bộ 50 Service (`com.ltweb.backend.service`)

#### Nhóm A — Hệ sinh thái Đặt vé, Thanh toán & Hoàn tiền (18 Services)

| # | Service | Ranh giới `@Transactional` | Cộng tác chính | Trách nhiệm chi tiết |
| --- | --- | --- | --- | --- |
| 1 | `BookingService` | `@Transactional` / `readOnly=true` (*trừ `processRefund` không gắn*) | 5 sub-services đặt vé | Facade giữ hợp đồng ổn định cho Controller và test. |
| 2 | `BookingCheckoutService` | `@Transactional` | `BookingPricingService`, `FoodStockService`, `PromotionService`, `StaffCustomerService`, `BookingTransactionEffects` | Tạo đơn Online (`createBooking`) và POS (`createStaffBooking`); khóa vé theo thứ tự ID, giữ ghế Redis, trừ tồn bắp nước, giữ lượt KM, sinh `BK-YYYYMMDD-XXXXXXXX`, phát `BookingPaidEvent` khi POS trả `CASH`. |
| 3 | `BookingCommandService` | `@Transactional` | `BookingPricingService`, `BookingReleaseService`, `BookingAccessPolicy`, `RefundPolicy`, `NotificationService`, `AuditLogService` | Hủy đơn (`cancelBooking`), cập nhật đơn (`updateBooking`), áp/gỡ mã KM (`applyPromotion` — khóa khi đã chọn `VNPAY`), gửi yêu cầu hoàn (`requestRefund`). |
| 4 | `BookingQueryService` | `@Transactional(readOnly=true)` | `BookingRepository`, `BookingSearchRepository`, `BookingAccessPolicy`, `RefundPolicy`, `BookingMapper` | Xem chi tiết, danh sách "Vé của tôi", tìm kiếm phân trang + `summary` (`searchBookings`), hàng chờ hoàn (`getRefundBookings`), tính động `refundDeadline`. |
| 5 | `BookingRefundService` | `NOT_SUPPORTED` ở entrypoint; `TransactionTemplate(REQUIRES_NEW)` cho Tx1/Tx2 | `VnpayRefundGateway`, `BookingReleaseService`, `PaymentEventService`, `AuditLogService`, `BookingAccessPolicy`, `RefundPolicy` | Xử lý duyệt/từ chối hoàn (`processRefund`) và hoàn trực tiếp từ `/v1/vnpay/refund` (`processDirectRefund`); thực hiện hoàn tiền 2 pha ngoài DB tx + 60s Claim Lease + hoàn trừ `totalSpending`. |
| 6 | `BookingMembershipService` | Chạy trong `REQUIRES_NEW` của listener | `BookingRepository`, `UserRepository` (`FOR UPDATE`), `PromotionService` | Ghi nhận chi tiêu `totalSpending` sau thanh toán (idempotent qua `spendingRecorded`), cập nhật `MembershipTier`, chốt `promotionUsageReserved = false`. |
| 7 | `BookingPricingService` | Tham gia tx caller | `FoodRepository`, `PromotionService` | Xác thực danh sách bắp nước (active, thuộc chi nhánh/global, không trùng ID), tính `ticketTotal`, `foodTotal`, chiết khấu KM và `totalAmount`. |
| 8 | `BookingReleaseService` | Tham gia tx caller | `TicketRepository`, `FoodStockService`, `PromotionService`, `BookingTransactionEffects`, `SimpMessagingTemplate` | **Điểm tập trung duy nhất** trả tài nguyên: `releaseSeats` (trả vé `AVAILABLE`, xóa QR/check-in, STOMP + Redis release sau commit), `releaseUnpaid` (+ hoàn tồn bắp nước + hoàn lượt KM), `releasePromotionUsage`. |
| 9 | `BookingTransactionEffects` | Static utility (`TransactionSynchronizationManager`) | `RedisTemplate<String,String>` | Chiếm khóa `seat_hold:*` (`SET NX EX`), đăng ký nhả khóa tự động nếu rollback, nhả khóa Lua CAS-Delete và chạy callback (STOMP) ở pha `afterCommit`. |
| 10 | `BookingAccessPolicy` | Stateless `@Component` | `User`, `Booking`, `Showtime` | Tập trung toàn bộ quy tắc phân quyền đơn hàng: xem, quản lý, hủy (`MANAGER` bị loại), bán tại quầy (`MANAGER` bị loại), gửi hoàn thay khách (`staffUser != null`), duyệt hoàn. |
| 11 | `RefundPolicy` | Stateless `@Component` | `SystemSettingService`, `Clock` | Kiểm tra `PAID && !checkedIn`, tính `refundDeadline = paidAt + refund.windowHours`, kiểm tra cửa sổ khi gửi yêu cầu (không áp lại hạn khi duyệt). |
| 12 | `StaffCustomerService` | Tham gia tx caller | `UserRepository`, `PasswordEncoder` | Chuẩn hóa SĐT/email, tra cứu khách che giấu PII (`lookup`), đối chiếu xác nhận `confirmedCustomerId` hoặc tạo khách vãng lai `guest_*`. |
| 13 | `VnpayService` | `@Transactional` | `BookingRepository`, `VnpayProperties`, `RestTemplate`, `BookingRefundService` | Sinh URL thanh toán VNPay v2.1.0 đã ký HMAC-SHA512; truy vấn `querydr` trực tiếp; ủy quyền `/v1/vnpay/refund` sang `BookingRefundService.processDirectRefund`. |
| 14 | `VnpayCallbackService` | `@Transactional` | `BookingRepository`, `TicketRepository`, `BookingReleaseService`, `PaymentEventService`, `NotificationService`, `ApplicationEventPublisher` | Xác minh chữ ký callback, xử lý `return` & `ipn` idempotent (`02`), xác nhận thanh toán xuất vé QR hoặc chuyển thanh toán trễ/suất hủy sang `REFUND_REQUESTED`. |
| 15 | `VnpayRefundGateway` | Non-transactional transport | `VnpayProperties`, `RestTemplate`, `ObjectMapper`, `Clock` | Tạo payload & ký HMAC-SHA512 cho lệnh `refund` (13 trường) và `querydr` (9 trường), xác minh phản hồi constant-time (`MessageDigest.isEqual`) trên 13/15 trường. |
| 16 | `VnpayBookings` | Package-private helper | `BookingRepository` | Tra cứu đơn theo `vnp_TxnRef` bằng `findByIdForUpdate` (nếu là số) fallback `findByBookingCodeForUpdate`; kiểm tra `isPendingPayment` & `isShowtimeCancelled`. |
| 17 | `PaymentEventService` | Tham gia tx caller (**không `REQUIRES_NEW`**) | `PaymentEventRepository`, `Clock` | Ghi append-only vào `payment_events` (lọc bỏ `vnp_SecureHash`, quy đổi `vnp_Amount` từ minor unit chia 100, cắt chuỗi theo độ rộng cột). |
| 18 | `MembershipUpdateListener` | `@TransactionalEventListener(AFTER_COMMIT)` + `REQUIRES_NEW` | `BookingMembershipService` | Lắng nghe `BookingPaidEvent`, gọi cập nhật hạng thành viên sau khi DB thanh toán đã commit; catch mọi lỗi và log. |

#### Nhóm B — Vé, Suất chiếu, Rạp, Danh mục, Kho & Khuyến mãi (13 Services)

| # | Service | Ranh giới `@Transactional` | Trách nhiệm chi tiết |
| --- | --- | --- | --- |
| 19 | `TicketService` | `@Transactional` / `readOnly=true` | CRUD vé, hợp nhất sơ đồ ghế DB + Redis `multiGet` (`getTicketsByShowtimeId`), check-in bằng mã QR/mã đơn/ảnh QR (`checkIn`, `checkInByQRImage`), kiểm tra cửa sổ `[-60m, endTime]` và idempotent re-scan. |
| 20 | `QRCodeReaderService` | Non-transactional | Kiểm tra MIME `image/*`, đọc `BufferedImage` và giải mã QR bằng ZXing (`TRY_HARDER`, `ALSO_INVERTED`, `HybridBinarizer`) ở 3 mức tỷ lệ `1x → 2x → 3x` bicubic. |
| 21 | `ShowtimeService` | `@Transactional` / `readOnly=true` | Tạo suất kèm sinh toàn bộ vé `AVAILABLE`, kiểm tra trùng lịch ±15 phút, khóa đổi giá khi đã có vé giữ/bán (`SHOWTIME_PRICE_LOCKED`), hủy đơn `PENDING` khi hủy suất, chặn xóa suất có đơn, gom nhóm lịch theo chi nhánh/ngày, job đóng suất mỗi 5 phút (`autoCloseExpiredShowtimes`). |
| 22 | `RoomService` | `@Transactional` *(trừ `deleteRoom` thiếu)* | Quản lý phòng theo chi nhánh, tự động sinh lưới ghế (`cols = ceil(sqrt(cap * 1.8))`, hàng giữa `VIP`), chặn đổi sức chứa nếu phòng đã có suất chiếu (`ROOM_HAS_SHOWTIMES`). |
| 23 | `SeatService` | `@Transactional` | CRUD ghế, cập nhật layout 2 pha an toàn unique key (`updateSeatLayout`), tự động đồng bộ `rooms.seat_capacity = COUNT(seats)` sau mọi thêm/sửa/xóa. |
| 24 | `BranchService` | Không gắn `@Transactional` | CRUD chi nhánh; phạm vi hóa `MANAGER` chỉ thấy/sửa chi nhánh mình, `ADMIN` quản lý toàn chuỗi. |
| 25 | `MovieService` | `@Transactional` / `readOnly=true` | CRUD phim (mặc định nháp `isPublic=false`), quản lý hiển thị công khai, phân trang catalog qua `MovieCatalogSpecifications` + tải gộp rating (`findStatsByMovieIds`), đánh giá phim 1–5 sao upsert theo `(movieId, userId)`. |
| 26 | `DirectorService` | `@Transactional` | CRUD đạo diễn (`name`, `bio`), chuẩn hóa trim chuỗi. |
| 27 | `GenreService` | Không gắn `@Transactional` | CRUD thể loại và tra cứu theo tập `Set<Long>`. |
| 28 | `FoodService` | `@Transactional` / `readOnly=true` | CRUD bắp nước theo chi nhánh hoặc global (`branchId=null`), soft-disable (`active=false`), khóa không cho `MANAGER` sửa món global. |
| 29 | `FoodStockService` | Tham gia tx caller | Khóa bi quan dòng `foods`, trừ tồn kho (`reserve` — `null` là không giới hạn), phát thông báo `LOW_STOCK` khi giảm chạm ngưỡng (`lowStockThreshold`, mặc định 10) hoặc về `0`; hoàn tồn (`release`). |
| 30 | `PromotionService` | `@Transactional` / `readOnly=true` | CRUD mã KM (soft-disable), xác thực điều kiện (hiệu lực, hạn dùng, giá trị tối thiểu, hạng thành viên, chi nhánh), tính chiết khấu floor + cap, giữ/trả/tăng lượt nguyên tử ở DB. |
| 31 | `BookingTicketEmailListener` | `@TransactionalEventListener(AFTER_COMMIT)` + `REQUIRES_NEW(readOnly=true)` | Lắng nghe `BookingPaidEvent`, tải lại đơn + sắp ghế theo `seatCode`, gọi `EmailService.sendBookingTickets(...)`, bắt & log mọi ngoại lệ. |

#### Nhóm C — Xác thực, Người dùng, Thông báo, Cấu hình & Email (9 Services)

| # | Service | Ranh giới `@Transactional` | Trách nhiệm chi tiết |
| --- | --- | --- | --- |
| 32 | `AuthService` | Không gắn `@Transactional` | Điều phối đăng nhập mật khẩu (`AuthenticationManager`), đăng xuất, xoay vòng refresh token, Google OAuth2 (tự liên kết email hoặc cấp tài khoản mới), ủy quyền khôi phục mật khẩu. |
| 33 | `JwtService` | Non-transactional | Phát hành Access (30m) & Refresh (30d) ký HS512; cổng kiểm tra Pre-Redis 4 bước; blacklist access token và Lua CAS-Delete cho refresh token trong Redis. |
| 34 | `PasswordRecoveryService` | `@Transactional` | Đổi mật khẩu đang đăng nhập, gửi OTP quên mật khẩu (`forgotPassword`), xác thực OTP & cập nhật mật khẩu (`resetPassword`). |
| 35 | `OTPService` | Non-transactional (Redis) | Sinh OTP 6 số bằng `SecureRandom`, rate limit `5 lần/phút` (`otp:limit:*`), lưu mã 5 phút (`otp:code:*`), kiểm tra & xóa OTP. |
| 36 | `CurrentUserProvider` | `@Component` (không cache) | Giải quyết `User` từ `SecurityContextHolder` truy vấn tươi từ DB ở mỗi lời gọi (`getOrNull`, `requireUser`). |
| 37 | `CustomUserDetailService` | Spring `UserDetailsService` | Tải `User` theo `username` cho `DaoAuthenticationProvider`. |
| 38 | `UserService` | Không gắn `@Transactional` | Đăng ký công khai, tạo/tìm/sửa/xóa/đổi trạng thái user cho `ADMIN`/`MANAGER` (ép `MANAGER` chỉ quản `STAFF` cùng chi nhánh), tự xem/sửa hồ sơ `/my-info` (`@PostAuthorize`). |
| 39 | `EmailService` | Non-transactional (SMTP) | Gửi email OTP văn bản và email vé HTML UTF-8 (escape HTML chống XSS trong mail) đính kèm ảnh PNG QR `240×240` dạng inline CID `ticketQr{i}`. |
| 40 | `NotificationService` | `@Transactional` / `readOnly=true` | Phát thông báo `REFUND_REQUEST` & `LOW_STOCK` cho `ADMIN` + `MANAGER` chi nhánh; lọc tối đa 100 thông báo hiển thị; đếm chưa đọc & đánh dấu đã đọc theo từng user qua `notification_reads`. |

#### Nhóm D — Báo cáo, Vận hành, Quản trị & Seed Dữ liệu Demo (10 Services)

| # | Service | Ranh giới `@Transactional` | Trách nhiệm chi tiết |
| --- | --- | --- | --- |
| 41 | `AuditLogService` | Tham gia tx caller / `readOnly` | Ghi `AuditLog` (9 `AuditAction`) với actor từ `SecurityContext`; truy xuất top 100 log mới nhất (`ADMIN` toàn chuỗi, `MANAGER` theo `branchId`). |
| 42 | `SystemSettingService` | `@Transactional` *(lưu ý `@PostConstruct` không đi qua proxy)* | Khởi tạo 6 cấu hình mặc định, đọc số nguyên có fallback (`getInt`), xem & cập nhật cấu hình cho `ADMIN` kèm `AuditLog`. |
| 43 | `AdminAnalyticsService` | `@Transactional(readOnly=true)` | Dựng Dashboard quản trị (mặc định 30 ngày): KPI tổng hợp, chuỗi doanh thu theo ngày, Top 5 phim, Top 5 đồ ăn, tỷ lệ lấp đầy theo chi nhánh, 6 đơn gần nhất. |
| 44 | `RevenueReportService` | `@Transactional(readOnly=true)` | Báo cáo doanh thu đa bộ lọc (`from/to/branch/movie/staff/paymentMethod`), chi tiết tối đa 200 dòng, breakdown top 20 theo chi nhánh/phim/nhân viên và theo phương thức thanh toán. |
| 45 | `OperationsReportService` | `@Transactional(readOnly=true)` | Báo cáo vận hành theo ngày: doanh thu, tổng tiền đã hoàn trong ngày, số đơn `PENDING`, hàng chờ hoàn tối đa 20 đơn, tải từng suất chiếu theo `COUNT(tickets)`. |
| 46 | `StaffOperationsService` | `@Transactional(readOnly=true)` | Dashboard nhân viên hôm nay: doanh thu tiền mặt/thẻ+VNPay, đối soát két tiền mặt (`cashCollected - cashRefunded = cashExpected`), số vé check-in chi nhánh, 6 suất sắp chiếu & 6 đơn gần nhất. |
| 47 | `XlsxExportService` | Stateless | Sinh nhị phân `.xlsx` chuẩn OpenXML (5 file XML đóng gói `ZipOutputStream`), tất cả ô dạng `inlineStr` có escape XML. |
| 48 | `DataSeedService` | `@Transactional` | Seed dữ liệu mẫu lõi: 5 tài khoản demo, 6 món bắp nước, gọi `DemoCatalogSeeder` + `DemoVenueSeeder`, sinh 3 suất/phòng/ngày trong 4 ngày kèm vé `AVAILABLE`. |
| 49 | `DemoCatalogSeeder` | Tham gia tx caller | Upsert 10 thể loại, 9 đạo diễn và 9 phim mẫu (6 `NOW_SHOWING`, 3 `UPCOMING`) theo mốc `Clock`. |
| 50 | `DemoVenueSeeder` | Tham gia tx caller | Upsert 4 chi nhánh (`CN-HCM-01/02`, `CN-HN-01`, `CN-DN-01`), 12 phòng (STANDARD/IMAX/FOUR_DX), 50 ghế/phòng (600 ghế) và gán chi nhánh cho tài khoản `manager`/`staff` demo. |

### 2.4 Ma trận Lan truyền Giao dịch & Quản lý Persistence Context

| Mẫu Transaction | Nơi áp dụng | Lý do kiến trúc |
| --- | --- | --- |
| `@Transactional` (`REQUIRED`) | Hầu hết thao tác ghi đơn lẻ (`createBooking`, `processIpn`, `checkIn`, `createShowtime`) | Gom toàn bộ đọc khóa + biến đổi entity + ghi `PaymentEvent`/`AuditLog` trong 1 đơn vị nguyên tử. |
| `@Transactional(readOnly = true)` | Toàn bộ Query/Report Services | Tắt dirty-checking của Hibernate, giữ session mở vừa đủ để MapStruct đọc quan hệ lazy khi `open-in-view: false`. |
| `Propagation.NOT_SUPPORTED` + `TransactionTemplate(REQUIRES_NEW)` | `BookingRefundService.processRefund` & `processDirectRefund` | Cắt kết nối DB hoàn toàn trong lúc chờ HTTP VNPay (tới 20s); gọi `entityManager.clear()` trước mỗi phase để ép đọc dữ liệu tươi từ DB dưới khóa `FOR UPDATE`. |
| Per-item `TransactionTemplate(REQUIRES_NEW)` | `BookingCleanupJob.releaseExpiredBookings` | Cô lập lỗi theo từng đơn: nếu 1 đơn khóa lỗi/ngoại lệ, các đơn hết hạn khác trong cùng đợt vẫn được giải phóng. |
| `@TransactionalEventListener(AFTER_COMMIT)` + `REQUIRES_NEW` | `MembershipUpdateListener`, `BookingTicketEmailListener` | Chỉ chạy sau khi giao dịch thanh toán đã commit chắc chắn; tạo tx độc lập cho cập nhật hạng thành viên & truy vấn gửi email. |
| `TransactionSynchronization.afterCommit` / `afterCompletion` | `BookingTransactionEffects` | Phát sự kiện STOMP và nhả khóa Redis chỉ sau commit; tự động thu hồi khóa Redis đã chiếm nếu DB rollback. |

---

## 3. Mô hình Miền, Công thức Tài chính & Máy trạng thái Hình thức

### 3.1 Quy tắc Nghiệp vụ & Ví dụ Tính toán Minh họa

#### A. Ví dụ Tính giá Đơn hàng (`BookingPricingService` & `PromotionService`)
Giả sử khách hạng `GOLD` (`totalSpending = 2,500,000`) đặt **3 ghế** (suất giá `90,000 VND`, gồm 2 VIP + 1 STANDARD) và **2 Combo Bắp Nước** (`75,000 VND`/combo), áp mã `VIP20` (`discountPercent = 20`, `maxDiscount = 70,000`, `minOrderAmount = 200,000`, `minMembershipTier = SILVER`):
1. `ticketTotal = 3 × 90,000 = 270,000` *(không phụ thu VIP/COUPLE — mọi ghế dùng `showtime.ticketPrice`)*.
2. `foodTotal = 2 × 75,000 = 150,000`.
3. `originalAmount = 270,000 + 150,000 = 420,000 >= 200,000` (đạt `minOrderAmount`), `GOLD >= SILVER` (đạt hạng).
4. `rawDiscount = floor(420,000 × 20 / 100) = 84,000`.
5. `discountAmount = min(84,000, 70,000) = 70,000`.
6. `totalAmount = max(420,000 - 70,000, 0) = 350,000 VND` (gửi VNPay `vnp_Amount = "35000000"`).
7. **Áp lại mã trên đơn `PENDING`**: `BookingCommandService.applyPromotion` khôi phục `originalAmount = 350,000 + 70,000 = 420,000`, trả 1 lượt mã cũ (`releaseUsage`), giữ 1 lượt mã mới (`reserveUsage`), cập nhật đồng thời `booking.totalAmount` và `payment.amount`. Nếu đơn đã chọn `paymentMethod = VNPAY` thì **chặn** (`INVALID_PAYMENT_STATUS`) vì URL thanh toán đã ký số tiền cũ.

#### B. Ví dụ Đối soát Két Tiền mặt Nhân viên (`StaffOperationsService`)
Trong ngày hôm nay, nhân viên `staff1` bán:
- Đơn A (`CASH`, `paidAt` hôm nay): `200,000` → vẫn `COMPLETED`.
- Đơn B (`CASH`, `paidAt` hôm nay): `150,000` → khách xin hoàn và được duyệt `REFUNDED` ngay hôm nay (`refundAmount = 150,000`, `refundedAt` hôm nay).
- Đơn C (`CASH`, bán & `paidAt` **hôm qua**): `100,000` → hôm nay được duyệt hoàn (`refundedAt` hôm nay).
- Kết quả đối soát:
  - `cashCollected = 200,000 + 150,000 = 350,000` (`cashSales = 2`).
  - `cashRefunded = 150,000 + 100,000 = 250,000` (`cashRefunds = 2`).
  - `cashExpected = 350,000 - 250,000 = 100,000 VND` (khớp chính xác dòng tiền thực vào/ra két hôm nay).

### 3.2 Máy trạng thái Đơn đặt vé (`BookingStatus`) — Sơ đồ & Bảng Chuyển đổi Hình thức

```mermaid
stateDiagram-v2
    [*] --> PENDING: Online checkout / POS non-cash
    [*] --> COMPLETED: POS CASH (tức thì)

    PENDING --> COMPLETED: VNPay 00-00 (ghế còn HOLDING & suất OPEN)
    PENDING --> CANCELLED: Hủy tay · VNPay thất bại · Suất CANCELLED · CleanupJob hết hạn
    PENDING --> REFUND_REQUESTED: VNPay 00-00 trễ (mất ghế hoặc suất CANCELLED)
    CANCELLED --> REFUND_REQUESTED: VNPay 00-00 trễ sau khi đơn đã hủy/hết hạn

    COMPLETED --> REFUND_REQUESTED: Yêu cầu hoàn (chủ đơn hoặc nhân viên quầy)
    REFUND_REQUESTED --> COMPLETED: Admin/Manager từ chối hoàn (gateway chưa PROCESSING/UNKNOWN)
    REFUND_REQUESTED --> REFUNDED: Duyệt hoàn CASH ngay / VNPay Refund SUCCEEDED
```

| Từ trạng thái | Sự kiện / Hành động | Điều kiện canh giữ (Guards / Invariants) | Sang trạng thái | Tác dụng phụ (DB / Redis / STOMP / Audit / Event) | Mã nguồn |
| --- | --- | --- | --- | --- | --- |
| `(mới)` | `createBooking` (Online) | `1..maxTickets`, `showtime OPEN & public & start>now`, `pending < maxPending`, tất cả vé `AVAILABLE`, đủ tồn đồ ăn, đủ lượt KM, chiếm được toàn bộ Redis lock | `PENDING` | `Payment(PENDING)`, `Tickets(HOLDING)`, trừ `foods.stockQuantity`, `usedCount+1`, `promotionUsageReserved=true`, Redis `SET NX`, STOMP `"HOLDING"` | `BookingCheckoutService.java:84` |
| `(mới)` | `createStaffBooking` (`CASH`) | `ADMIN` hoặc `STAFF` cùng CN, `start+15m > now`, vé `AVAILABLE` & không có Redis lock, xác nhận đúng khách | `COMPLETED` | `Payment(PAID, CASH)`, `Tickets(BOOKED + QR)`, trừ tồn & lượt KM, STOMP `"BOOKED"`, `Audit(STAFF_BOOKING_CREATED)`, `BookingPaidEvent` | `BookingCheckoutService.java:115` |
| `(mới)` | `createStaffBooking` (non-`CASH`) | Như POS trên + chiếm được Redis lock | `PENDING` | `Payment(PENDING, method)`, `Tickets(HOLDING)`, Redis `SET NX`, STOMP `"HOLDING"`, `Audit(STAFF_BOOKING_CREATED)` | `BookingCheckoutService.java:155` |
| `PENDING` | VNPay `00/00` (đúng hạn / còn ghế) | Chữ ký hợp lệ, đúng `amount×100`, `payment==PENDING`, tất cả vé còn `HOLDING` thuộc đơn, suất không `CANCELLED` | `COMPLETED` | `Payment(PAID, providerTxnId, paidAt)`, `Tickets(BOOKED + QR)`, ghi `PaymentEvent(00)`, nhả Redis Lua, STOMP `"BOOKED"`, `BookingPaidEvent` | `VnpayCallbackService.java:182` |
| `PENDING` | `cancelBooking` / `updateBooking(CANCELLED)` | Chủ đơn / `ADMIN` / `STAFF` cùng CN (`MANAGER` không hủy hộ), `status==PENDING` | `CANCELLED` | `Payment(CANCELLED)`, `releaseUnpaid` (vé `AVAILABLE`, hoàn tồn đồ ăn, hoàn lượt KM, nhả Redis, STOMP `"AVAILABLE"`) | `BookingCommandService.java:40` |
| `PENDING` | `BookingCleanupJob` (mỗi 120s) | `status==PENDING`, `payment==PENDING`, `expiresAt <= now` dưới `FOR UPDATE` | `CANCELLED` *(không dùng `EXPIRED`)* | `Payment(CANCELLED)`, `releaseUnpaid` (ghế + đồ ăn + KM + Redis + STOMP) | `BookingCleanupJob.java:68` |
| `PENDING` | Hủy suất chiếu (`Showtime → CANCELLED`) | Mọi đơn `PENDING` của suất khóa theo `ORDER BY id` | `CANCELLED` | `Payment(CANCELLED)`, `releaseUnpaid` | `ShowtimeService.java:143` |
| `PENDING` | VNPay thất bại (`!= 00/00`) | `isPendingPayment(now) && seatsHeld` | `CANCELLED` | `Payment(CANCELLED, VNPAY)`, `releaseUnpaid`, ghi `PaymentEvent(00)` | `VnpayCallbackService.java:196` |
| `PENDING` / `CANCELLED` / `EXPIRED` | VNPay `00/00` trễ hoặc suất đã hủy | `payment != PAID`, ghế không còn giữ hoặc suất `CANCELLED` | `REFUND_REQUESTED` | Nếu `PENDING` thì `releaseUnpaid`; `Payment(PAID, refundAmount=amount, refundReason)`, **`spendingRecorded=false`**, thông báo Manager, `PaymentEvent(00)` | `VnpayCallbackService.java:238` |
| `COMPLETED` | `requestRefund` | `PAID`, chưa vé nào check-in, `now <= paidAt + windowHours`; nếu nhân viên gửi thay thì `staffUser != null` + lý do bắt buộc | `REFUND_REQUESTED` | `Payment(refundReason, refundAmount=totalAmount)`, thông báo `ADMIN` + `MANAGER` CN, `Audit(REFUND_REQUESTED)` (nếu quầy gửi thay) | `BookingCommandService.java:126` |
| `REFUND_REQUESTED` | `processRefund(approved=false)` | `ADMIN` hoặc `MANAGER` cùng CN, `refundGatewayStatus` không phải `PROCESSING`/`UNKNOWN` | `COMPLETED` | Xóa `refundReason`, `refundAmount=0`, lưu người/ghi chú xử lý, `Audit(REFUND_REJECTED)` | `BookingRefundService.java:132` |
| `REFUND_REQUESTED` | `processRefund(approved=true)` | `ADMIN` / `MANAGER` CN, `PAID`, chưa check-in; với `VNPAY` sau khi cổng xác nhận `SUCCEEDED` | `REFUNDED` | `Payment(REFUNDED, refundedAt)`, chỉ `releaseSeats` (**giữ tồn đồ ăn & lượt KM**), khóa User trừ `totalSpending` (nếu `spendingRecorded != false`), `Audit(REFUND_APPROVED)` | `BookingRefundService.java:230` |

### 3.3 Máy trạng thái Thanh toán & Cổng Hoàn tiền (`PaymentStatus` · `RefundGatewayStatus`)

```mermaid
stateDiagram-v2
    state "PaymentStatus" as PS {
        [*] --> PENDING: Khởi tạo cùng Booking
        PENDING --> PAID: POS CASH / VNPay 00-00
        PENDING --> CANCELLED: Hủy / Hết hạn / VNPay lỗi
        PAID --> REFUNDED: Hoàn CASH / VNPay SUCCEEDED
    }

    state "RefundGatewayStatus (VNPAY)" as RGS {
        [*] --> PROCESSING: Tx1 commit trước khi gọi cổng (UUID refundRequestId)
        PROCESSING --> SUCCEEDED: Verified 00 + type=02 + state=00 + txnNo
        PROCESSING --> FAILED: Definite Reject (02,03,04,08,13,91,93,95,97) hoặc state=09
        PROCESSING --> UNKNOWN: Timeout / Lỗi mạng / Sig sai / 94,98,99 / state=05,06 / type=01
        FAILED --> PROCESSING: Quản lý duyệt lại (tạo refundRequestId mới)
        UNKNOWN --> SUCCEEDED: QueryDR xác nhận type=02 + state=00
        UNKNOWN --> FAILED: QueryDR xác nhận type=02 + state=09
        UNKNOWN --> UNKNOWN: QueryDR vẫn chưa rõ hoặc trả về giao dịch gốc type=01
    }
```

### 3.4 Bảng Danh mục Toàn bộ 21 Enum Hệ thống

| # | Enum | Giá trị chính xác | Kiểu lưu trữ MySQL |
| --- | --- | --- | --- |
| 1 | `UserRole` | `ADMIN`, `MANAGER`, `STAFF`, `USER` | `users.role`: `VARCHAR(20)` + CHECK; `notifications`/`audit_logs`: `ENUM` |
| 2 | `UserStatus` | `ACTIVE`, `INACTIVE`, `BLOCKED` | `ENUM` |
| 3 | `Gender` | `MALE`, `FEMALE`, `OTHER` | `ENUM` |
| 4 | `MembershipTier` | `BRONZE("Đồng", 0)`, `SILVER("Bạc", 500000)`, `GOLD("Vàng", 2000000)`, `PLATINUM("Bạch Kim", 5000000)` | `ENUM` (`fromSpending(BigDecimal)` — lưu ý NPE nếu null) |
| 5 | `AgeRating` | `P`, `K`, `T13`, `T16`, `T18` | `ENUM` |
| 6 | `MovieStatus` | `UPCOMING`, `NOW_SHOWING`, `ENDED` | `ENUM` |
| 7 | `MovieCatalogSort` | `DEFAULT`, `RATING`, `NEWEST`, `DURATION` | Query param only |
| 8 | `BranchStatus` | `ACTIVE`, `INACTIVE` | `ENUM` |
| 9 | `RoomStatus` | `ACTIVE`, `INACTIVE`, `MAINTENANCE` | `ENUM` |
| 10 | `RoomTechnology` | `STANDARD`, `IMAX`, `FOUR_DX`, `SCREEN_X`, `GOLD_CLASS` | `ENUM` |
| 11 | `SeatType` | `STANDARD`, `VIP`, `COUPLE` | `ENUM` |
| 12 | `ScreeningFormat` | `TWO_D`, `THREE_D` | `ENUM` |
| 13 | `ShowtimeStatus` | `OPEN`, `CLOSED`, `CANCELLED` | `ENUM` |
| 14 | `BookingStatus` | `PENDING`, `CANCELLED`, `EXPIRED`, `COMPLETED`, `REFUND_REQUESTED`, `REFUNDED` | `VARCHAR(50)` + `chk_bookings_status` |
| 15 | `TicketStatus` | `AVAILABLE`, `HOLDING`, `BOOKED` | `ENUM` |
| 16 | `PaymentMethod` | `CASH`, `CARD`, `VNPAY` | `ENUM('CARD','CASH','VNPAY')` |
| 17 | `PaymentStatus` | `PENDING`, `PAID`, `CANCELLED`, `REFUNDED` | `VARCHAR(50)` + `chk_payments_status` (`V3`) |
| 18 | `RefundGatewayStatus` | `PROCESSING`, `UNKNOWN`, `FAILED`, `SUCCEEDED` | `VARCHAR(20)` + `chk_payments_refund_gateway_status` (`V3`) |
| 19 | `PaymentEvent.Type` | `VNPAY_RETURN`, `VNPAY_IPN`, `REFUND_SUBMIT`, `REFUND_QUERY` | `VARCHAR(30)` + `chk_payment_events_type` (`V5`) |
| 20 | `NotificationType` | `BOOKING_STATUS`, `PROMOTION`, `REFUND_REQUEST`, `LOW_STOCK`, `SYSTEM` | `ENUM` |
| 21 | `AuditAction` | `STAFF_BOOKING_CREATED`, `TICKET_CHECKED_IN`, `REFUND_REQUESTED`, `REFUND_APPROVED`, `REFUND_REJECTED`, `FOOD_CREATED`, `FOOD_UPDATED`, `FOOD_DISABLED`, `SYSTEM_SETTING_UPDATED` | `ENUM` (bổ sung `REFUND_REQUESTED` tại `V7`) |


---

## 4. Kiến trúc Dữ liệu: Từ điển 21 Bảng MySQL, 23 Repositories, Flyway & Redis

### 4.1 Thiết kế Quan hệ Thực thể Tổng thể (ERD — 21 Bảng MySQL)

Toàn bộ lược đồ chạy trên **MySQL 8 (InnoDB, `utf8mb4_unicode_ci`)**, phiên HikariCP đặt `SET time_zone = '+07:00'`, Flyway `baseline-on-migrate: true` (mốc `V1`), Hibernate `ddl-auto: validate`, `open-in-view: false`, `hibernate.default_batch_fetch_size: 50`. Có **20 JPA Entities** + **1 bảng nối `@JoinTable` (`movie_genres`)** = **21 bảng MySQL**. Hai entity phụ thuộc aggregate không có repository độc lập là `Payment` (thuộc `Booking.payment`) và `BookingFood` (thuộc `Booking.bookingFoods`).

```mermaid
erDiagram
    branches ||--o{ rooms : "has"
    branches ||--o{ users : "assigns (branch_id)"
    branches ||--o{ foods : "scopes (nullable)"
    branches ||--o{ promotions : "scopes (nullable)"

    directors ||--o{ movies : "directs"
    movies ||--o{ movie_genres : "tagged"
    genres ||--o{ movie_genres : "categorizes"
    movies ||--o{ movie_ratings : "rated_by"
    users ||--o{ movie_ratings : "writes"

    rooms ||--o{ seats : "contains"
    rooms ||--o{ showtimes : "hosts"
    movies ||--o{ showtimes : "screened_in"

    users ||--o{ bookings : "owns (user_id)"
    users ||--o{ bookings : "sells (booked_staff)"
    showtimes ||--o{ bookings : "for"

    bookings ||--|| payments : "1-to-1 (ON DELETE CASCADE)"
    users ||--o{ payments : "processes_refund"
    bookings ||--o{ payment_events : "logs (ON DELETE RESTRICT)"

    showtimes ||--o{ tickets : "generates"
    seats ||--o{ tickets : "maps"
    bookings ||--o{ tickets : "holds_or_books"
    users ||--o{ tickets : "checks_in"

    bookings ||--o{ booking_foods : "includes"
    foods ||--o{ booking_foods : "ordered_as"

    notifications ||--o{ notification_reads : "read_by (ON DELETE CASCADE)"
    users ||--o{ notification_reads : "marks_read (ON DELETE CASCADE)"
```

### 4.2 Từ điển Dữ liệu Vật lý Cấp Cột — Đầy đủ Toàn bộ 21 Bảng (Sau `V7`)

*Mọi bảng entity đều có PK `id BIGINT NOT NULL AUTO_INCREMENT` (`GenerationType.IDENTITY`), không ghi lại dòng `ON DELETE` nghĩa là mặc định `RESTRICT`.*

#### 1. `branches` (`Branch.java`)
- **Ràng buộc/Index**: `uk_branches_branch_code(branch_code)`; `@PrePersist` gán `status = ACTIVE` nếu null.

| Cột MySQL | Trường Java | Kiểu SQL (sau V7) | Null | Mặc định (DB / Java) | Ghi chú |
| --- | --- | --- | :---: | --- | --- |
| `id` | `branchId` | `BIGINT AUTO_INCREMENT` | NO | — | PK *(tên trường Java khác tên cột)* |
| `branch_code` | `branchCode` | `VARCHAR(255)` | NO | — | UNIQUE |
| `name` | `name` | `VARCHAR(255)` | NO | — | Tên chi nhánh |
| `address` | `address` | `VARCHAR(255)` | YES | — | Địa chỉ |
| `city` | `city` | `VARCHAR(255)` | YES | — | Thành phố |
| `phone` | `phone` | `VARCHAR(255)` | YES | — | Số điện thoại |
| `status` | `status` | `ENUM('ACTIVE','INACTIVE')` | NO | `'ACTIVE'` / `ACTIVE` | Trạng thái hoạt động |
| `created_at` | `createdAt` | `DATETIME(6)` | NO | `CURRENT_TIMESTAMP(6)` / `@CreationTimestamp` | `updatable = false` |
| `updated_at` | `updatedAt` | `DATETIME(6)` | NO | `ON UPDATE CURRENT_TIMESTAMP(6)` / `@UpdateTimestamp` | — |

#### 2. `directors` (`Director.java`) & 3. `genres` (`Genre.java`)
- **`directors`**: `id BIGINT PK`, `name VARCHAR(255) NOT NULL` (`idx_directors_name`), `bio VARCHAR(1000) NULL`. Quan hệ `@OneToMany(mappedBy="director") List<Movie>` (LAZY).
- **`genres`**: `id BIGINT PK`, `name VARCHAR(255) NOT NULL` (`uk_genres_name`). Quan hệ `@ManyToMany(mappedBy="genres") Set<Movie>` (LAZY).

#### 4. `users` (`User.java` implements `UserDetails`)
- **FK**: `fk_users_branch(branch_id) → branches(id)`.
- **Unique/Index**: `uk_users_username`, `uk_users_email`, `uk_users_phone_number`, `idx_users_branch_id`.
- **CHECK**: `chk_users_role (role IN ('ADMIN','MANAGER','STAFF','USER'))`, `chk_users_total_spending (total_spending IS NULL OR total_spending >= 0)`.
- **Quan hệ & Callbacks**: `@OneToMany(mappedBy="user", cascade=CascadeType.ALL) bookings` *(cảnh báo `REMOVE` — xem mục 12)*; `@PrePersist/@PreUpdate` dùng `LocalDateTime.now()` *(không dùng injected `Clock`)*.

| Cột MySQL | Trường Java | Kiểu SQL (sau V7) | Null | Mặc định (DB / Java) | Ghi chú |
| --- | --- | --- | :---: | --- | --- |
| `id` | `id` | `BIGINT AUTO_INCREMENT` | NO | — | PK |
| `username` | `username` | `VARCHAR(255)` | NO | — | UNIQUE |
| `password` | `password` | `VARCHAR(255)` | NO | — | BCrypt hash (strength 10) |
| `full_name` | `fullName` | `VARCHAR(255)` | YES | — | Họ tên |
| `email` | `email` | `VARCHAR(255)` | YES | — | UNIQUE (nhiều `NULL` hợp lệ) |
| `phone_number` | `phoneNumber` | `VARCHAR(255)` | YES | — | UNIQUE (nhiều `NULL` hợp lệ) |
| `dob` | `dob` | `DATE` | YES | — | Ngày sinh |
| `gender` | `gender` | `ENUM('MALE','FEMALE','OTHER')` | YES | — | Giới tính |
| `role` | `role` | `VARCHAR(20)` | NO | DB `'USER'` / Java none | `@JdbcTypeCode(VARCHAR)` |
| `branch_id` | `branchId` | `BIGINT` | YES | — | Raw FK (bắt buộc cho `MANAGER`/`STAFF`) |
| `status` | `status` | `ENUM('ACTIVE','INACTIVE','BLOCKED')` | NO | DB `'ACTIVE'` / Java none | `BLOCKED` khóa `isAccountNonLocked()` |
| `membership_tier` | `membershipTier` | `ENUM('BRONZE','SILVER','GOLD','PLATINUM')` | YES | DB none / Java `BRONZE` | Tính từ `total_spending` |
| `total_spending` | `totalSpending` | `DECIMAL(15,2)` | YES | DB none / Java `0` | Tổng chi tiêu tích lũy |
| `created_at` / `updated_at` | `createdAt` / `updatedAt` | `DATETIME(6)` | YES | `@PrePersist/@PreUpdate` | Dùng JVM `LocalDateTime.now()` |

#### 5. `foods` (`Food.java`)
- **FK/Index/CHECK**: `fk_foods_branch(branch_id) → branches(id)`, `idx_foods_branch_id`, `chk_foods_price (price >= 0)`, `chk_foods_stock ((stock_quantity IS NULL OR stock_quantity >= 0) AND (low_stock_threshold IS NULL OR low_stock_threshold >= 0))`.

| Cột MySQL | Trường Java | Kiểu SQL (sau V7) | Null | Mặc định | Ghi chú |
| --- | --- | --- | :---: | --- | --- |
| `id` | `id` | `BIGINT AUTO_INCREMENT` | NO | — | PK |
| `branch_id` | `branchId` | `BIGINT` | YES | — | `NULL` = bán toàn chuỗi (Global) |
| `name` | `name` | `VARCHAR(255)` | NO | — | Tên món/combo |
| `description` | `description` | `VARCHAR(1000)` | YES | — | Mô tả |
| `price` | `price` | `DECIMAL(15,2)` | NO | — | Chuẩn hóa từ `DECIMAL(12,2)` tại `V3` |
| `image_url` | `imageUrl` | `VARCHAR(255)` | YES | — | Ảnh minh họa |
| `stock_quantity` | `stockQuantity` | `INT` | YES | — | `NULL` = không giới hạn tồn |
| `low_stock_threshold` | `lowStockThreshold` | `INT` | YES | — | Ngưỡng cảnh báo (service mặc định `10`) |
| `active` | `active` | `BIT(1)` | NO | `b'1'` / `true` | `DELETE /food/{id}` chuyển về `false` |
| `created_at` / `updated_at` | `createdAt` / `updatedAt` | `DATETIME(6)` | YES | `@Creation/UpdateTimestamp` | — |

#### 6. `promotions` (`Promotion.java`)
- **FK/Unique/Index/CHECK**: `uk_promotions_code(code)`, `idx_promotions_branch_id`, `fk_promotions_branch`, `chk_promotions_discount (0..100)`, `chk_promotions_amounts (>= 0)`, `chk_promotions_usage (used_count >= 0, usage_limit >= 0)`.

| Cột MySQL | Trường Java | Kiểu SQL (sau V7) | Null | Mặc định | Ghi chú |
| --- | --- | --- | :---: | --- | --- |
| `id` | `id` | `BIGINT AUTO_INCREMENT` | NO | — | PK |
| `code` | `code` | `VARCHAR(50)` | NO | — | UNIQUE mã khuyến mãi |
| `description` | `description` | `VARCHAR(255)` | YES | — | Mô tả |
| `discount_percent` | `discountPercent` | `INT` | NO | — | `1..100` (DB cho `0..100`) |
| `max_discount` | `maxDiscount` | `DECIMAL(15,2)` | YES | — | Trần giảm giá (null = không trần) |
| `min_order_amount` | `minOrderAmount` | `DECIMAL(15,2)` | YES | Java `0` | Giá trị đơn tối thiểu |
| `min_membership_tier` | `minMembershipTier` | `ENUM('BRONZE','SILVER','GOLD','PLATINUM')` | YES | — | Hạng tối thiểu |
| `branch_id` | `branchId` | `BIGINT` | YES | — | `NULL` = áp toàn chuỗi |
| `start_date` / `end_date` | `startDate` / `endDate` | `DATETIME(6)` | YES | — | Khung thời gian hiệu lực |
| `usage_limit` / `used_count` | `usageLimit` / `usedCount` | `INT` | YES / NO | `NULL` / `0` | Tăng/giảm nguyên tử ở DB |
| `active` | `active` | `BIT(1)` | NO | `b'1'` / `true` | `DELETE /promotion/{id}` đặt `false` |
| `created_at` | `createdAt` | `DATETIME(6)` | YES | `@CreationTimestamp` | — |

#### 7. `movies` (`Movie.java`) & 8. `movie_genres` (`@JoinTable`)
- **`movies`** FK/Index: `fk_movies_director(director_id) → directors(id)`, `idx_movies_director_id`.
- **`movie_genres`**: PK ghép `(movie_id BIGINT, genre_id BIGINT)`, `idx_movie_genres_genre_id(genre_id)`, FK `movies(id)` và `genres(id)`.

| Cột MySQL (`movies`) | Trường Java | Kiểu SQL (sau V7) | Null | Mặc định | Ghi chú |
| --- | --- | --- | :---: | --- | --- |
| `id` | `id` | `BIGINT AUTO_INCREMENT` | NO | — | PK |
| `movie_name` / `original_title` | `movieName` / `originalTitle` | `VARCHAR(255)` | NO / YES | — | Tên phim hiển thị & tên gốc |
| `cast_names` / `description` | `castNames` / `description` | `TEXT` | YES | — | Diễn viên & tóm tắt nội dung |
| `thumbnail_url` / `banner_url` / `trailer_url` | `thumbnailUrl` / `bannerUrl` / `trailerUrl` | `VARCHAR(500)` | YES | — | URL media / YouTube ID |
| `is_public` | `isPublic` | `BOOLEAN` (`TINYINT(1)`) | NO | DB `TRUE` / Service `false` | Ẩn phim nháp khỏi non-ADMIN |
| `duration_minutes` | `durationMinutes` | `INT` | YES | — | Thời lượng (phút) |
| `age_rating` | `ageRating` | `ENUM('P','K','T13','T16','T18')` | YES | — | Phân loại độ tuổi |
| `language` / `subtitle` | `language` / `subtitle` | `VARCHAR(255)` | YES | — | Ngôn ngữ & phụ đề |
| `release_date` / `end_date` | `releaseDate` / `endDate` | `DATE` | YES | — | Dùng cho job `syncMovieStatuses` |
| `status` | `status` | `ENUM('UPCOMING','NOW_SHOWING','ENDED')` | YES | — | Trạng thái chiếu |
| `director_id` | `director` (`@ManyToOne LAZY`) | `BIGINT` | YES | — | FK `directors(id)` |
| `created_at` / `updated_at` | `createdAt` / `updatedAt` | `DATETIME(6)` | NO | `CURRENT_TIMESTAMP(6)` | `@CreationTimestamp`/`@UpdateTimestamp` |

#### 9. `rooms` (`Room.java`) & 10. `seats` (`Seat.java`)
- **`rooms`**: `id BIGINT PK`, `code VARCHAR(50) NOT NULL`, `name VARCHAR(255) NULL`, `room_technology ENUM('STANDARD','IMAX','FOUR_DX','SCREEN_X','GOLD_CLASS') NOT NULL DEFAULT 'STANDARD'`, `seat_capacity INT NULL` (`chk_rooms_seat_capacity >= 0`, `V6`), `status ENUM('ACTIVE','INACTIVE','MAINTENANCE') NOT NULL DEFAULT 'ACTIVE'`, `branch_id BIGINT NOT NULL` (`fk_rooms_branch`). Unique: `uk_rooms_branch_code(branch_id, code)`. `@PrePersist` điền mặc định `status`/`roomTechnology`.
- **`seats`**: `id BIGINT PK`, `room_id BIGINT NOT NULL` (`fk_seats_room`), `seat_code VARCHAR(255) NOT NULL`, `row_label VARCHAR(255) NULL`, `seat_number INT NULL`, `seat_type ENUM('STANDARD','VIP','COUPLE') NOT NULL DEFAULT 'STANDARD'`. Unique: `uk_seats_room_seat_code(room_id, seat_code)`, `uk_seats_room_row_number(room_id, row_label, seat_number)`.

#### 11. `showtimes` (`Showtime.java`)
- **FK/Index/CHECK**: `fk_showtimes_room`, `fk_showtimes_movie`, `idx_showtimes_room_start(room_id, start_time)`, `idx_showtimes_movie_start(movie_id, start_time)`, `chk_showtimes_end_after_start (end_time > start_time)` (kèm `@Check` Hibernate), `chk_showtimes_ticket_price (ticket_price >= 0)`.

| Cột MySQL | Trường Java | Kiểu SQL (sau V7) | Null | Mặc định | Ghi chú |
| --- | --- | --- | :---: | --- | --- |
| `id` | `id` | `BIGINT AUTO_INCREMENT` | NO | — | PK |
| `room_id` | `room` (`@ManyToOne LAZY`) | `BIGINT` | NO | — | FK `rooms(id)` |
| `movie_id` | `movie` (`@ManyToOne LAZY`) | `BIGINT` | NO | — | FK `movies(id)` |
| `start_time` / `end_time` | `startTime` / `endTime` | `DATETIME(6)` | NO | — | `end_time > start_time` |
| `status` | `status` | `ENUM('OPEN','CLOSED','CANCELLED')` | NO | — | Trạng thái suất |
| `screening_format` | `screeningFormat` | `ENUM('TWO_D','THREE_D')` | NO | `'TWO_D'` | Định dạng chiếu ([ADR-0007](../08-decisions/0007-room-technology-vs-screening-format.md)) |
| `ticket_price` | `ticketPrice` | `DECIMAL(15,2)` | NO | `75000` | Chuẩn hóa từ `(38,2)` tại `V3` |

#### 12. `bookings` (`Booking.java` — Aggregate Root)
- **FK**: `fk_bookings_user`, `fk_bookings_booked_staff`, `fk_bookings_showtime`.
- **Unique/Index**: `uk_bookings_booking_code`, `idx_bookings_user_status_expires(user_id, status, expires_at)`, `idx_bookings_status_expires(status, expires_at)`, `idx_bookings_booked_staff`, `idx_bookings_showtime_id`.
- **CHECK**: `chk_bookings_status`, `chk_bookings_amounts (total_amount >= 0 AND discount_amount >= 0)`.
- **Quan hệ sở hữu**: `payment` (`@OneToOne(mappedBy="booking", cascade=ALL, orphanRemoval=true)` — **EAGER** mặc định; `@PrePersist attachPayment()` tự gắn và đồng bộ `payment.amount = totalAmount`), `tickets` (`@OneToMany` LAZY không cascade), `bookingFoods` (`@OneToMany(cascade=ALL, orphanRemoval=true)` + **`@BatchSize(100)`**).

| Cột MySQL | Trường Java | Kiểu SQL (sau V7) | Null | Mặc định | Ghi chú |
| --- | --- | --- | :---: | --- | --- |
| `id` | `id` | `BIGINT AUTO_INCREMENT` | NO | — | PK (cũng là `vnp_TxnRef`) |
| `booking_code` | `bookingCode` | `VARCHAR(255)` | NO | — | UNIQUE (`BK-YYYYMMDD-XXXXXXXX`) |
| `user_id` | `user` (`@ManyToOne LAZY`) | `BIGINT` | YES | — | Khách sở hữu đơn |
| `booked_staff` | `staffUser` (`@ManyToOne LAZY`) | `BIGINT` | YES | — | `NULL` = Online; non-null = POS |
| `showtime_id` | `showtime` (`@ManyToOne LAZY`) | `BIGINT` | NO | — | Suất chiếu |
| `total_amount` | `totalAmount` | `DECIMAL(15,2)` | NO | `0` | Tổng phải trả sau chiết khấu (`V3`) |
| `promotion_code` | `promotionCode` | `VARCHAR(255)` | YES | — | Mã KM đã áp (tối đa 1) |
| `discount_amount` | `discountAmount` | `DECIMAL(15,2)` | NO | `0` | Tiền giảm giá (`V3`) |
| `status` | `status` | `VARCHAR(50)` | NO | — | `BookingStatus` + CHECK |
| `expires_at` | `expiresAt` | `DATETIME(6)` | YES | — | Mốc hết hạn giữ ghế |
| `promotion_usage_reserved` | `promotionUsageReserved` | `BIT(1)` | YES | — | Cờ idempotency giữ/trả lượt KM (`NULL`=legacy) |
| `spending_recorded` | `spendingRecorded` | `BIT(1)` | YES | — | Cờ idempotency cộng/trừ `total_spending` (`NULL`=legacy) |
| `created_at` / `updated_at` | `createdAt` / `updatedAt` | `DATETIME(6)` | YES | `@Creation/UpdateTimestamp` | — |

#### 13. `payments` (`Payment.java` — Owned by `Booking`)
- **FK**: `fk_payments_booking(booking_id) → bookings(id) ON DELETE CASCADE`, `fk_payments_refund_processed_by → users(id)`.
- **Unique/Index**: `uk_payments_booking_id(booking_id)`, `idx_payments_refund_processed_by`.
- **CHECK**: `chk_payments_amounts`, `chk_payments_status` (`V3`), `chk_payments_refund_gateway_status` (`V3`).

| Cột MySQL | Trường Java | Kiểu SQL (sau V7) | Null | Mặc định | Ghi chú |
| --- | --- | --- | :---: | --- | --- |
| `id` | `id` | `BIGINT AUTO_INCREMENT` | NO | — | PK |
| `booking_id` | `booking` (`@OneToOne LAZY`) | `BIGINT` | NO | — | UNIQUE + `ON DELETE CASCADE` |
| `amount` | `amount` | `DECIMAL(15,2)` | NO | Java `0` | Số tiền thanh toán (`V3`) |
| `payment_method` | `paymentMethod` | `ENUM('CARD','CASH','VNPAY')` | YES | — | Phương thức thanh toán |
| `payment_status` | `paymentStatus` | `VARCHAR(50)` | YES | `'PENDING'` | `PaymentStatus` + CHECK (`V3`) |
| `provider_txn_id` | `providerTxnId` | `VARCHAR(255)` | YES | — | `vnp_TransactionNo` của VNPay |
| `paid_at` | `paidAt` | `DATETIME(6)` | YES | — | Mốc thanh toán thành công |
| `payment_created_at` | `paymentCreatedAt` | `DATETIME(6)` | YES | — | `vnp_CreateDate` gốc (bắt buộc cho `querydr`/`refund`) |
| `refund_reason` / `refund_process_note` | `refundReason` / `refundProcessNote` | `VARCHAR(255)` / `VARCHAR(1000)` | YES | — | Lý do yêu cầu & ghi chú duyệt hoàn |
| `refund_processed_by` | `refundProcessedBy` (`@ManyToOne LAZY`) | `BIGINT` | YES | — | Admin/Manager duyệt hoàn |
| `refund_processed_at` / `refunded_at` | `refundProcessedAt` / `refundedAt` | `DATETIME(6)` | YES | — | Mốc xử lý & mốc hoàn tất tiền |
| `refund_amount` | `refundAmount` | `DECIMAL(15,2)` | YES | `0` | Số tiền hoàn (`V3`) |
| `refund_request_id` | `refundRequestId` | `VARCHAR(32)` | YES | — | UUID 32 hex chống gửi trùng lần thử hoàn |
| `refund_gateway_status` | `refundGatewayStatus` | `VARCHAR(20)` | YES | — | `PROCESSING/UNKNOWN/FAILED/SUCCEEDED` (`V3`) |
| `refund_requested_at` | `refundRequestedAt` | `DATETIME(6)` | YES | — | Mốc bắt đầu Claim Lease 60s |
| `refund_gateway_code` / `refund_gateway_message` | `refundGatewayCode` / `refundGatewayMessage` | `VARCHAR(10)` / `VARCHAR(500)` | YES | — | Mã phản hồi & thông điệp cổng gần nhất |
| `created_at` / `updated_at` | `createdAt` / `updatedAt` | `DATETIME(6)` | NO | `CURRENT_TIMESTAMP(6)` | — |

#### 14. `payment_events` (`PaymentEvent.java` — Append-Only Ledger, `V5`)
- **FK/Index/CHECK**: `fk_payment_events_booking(booking_id) → bookings(id)` (**RESTRICT** — chống xóa nhầm đơn có lịch sử giao dịch), `idx_payment_events_booking(booking_id, created_at)`, `idx_payment_events_created_at`, `chk_payment_events_type`.
- **Cột**: `id BIGINT PK`, `booking_id BIGINT NULL`, `event_type VARCHAR(30) NOT NULL`, `reference VARCHAR(100) NULL`, `provider_txn_id VARCHAR(100) NULL`, `amount DECIMAL(15,2) NULL`, `response_code VARCHAR(20) NULL`, `transaction_status VARCHAR(20) NULL`, `valid_signature BIT(1) NULL`, `outcome VARCHAR(50) NULL`, `message VARCHAR(500) NULL`, `created_at DATETIME(6) NOT NULL` *(caller truyền từ `Clock`, không có `@CreationTimestamp`)*.

#### 15. `tickets` (`Ticket.java`)
- **FK/Unique/Index/CHECK**: `uk_tickets_showtime_seat(showtime_id, seat_id)`, `uk_tickets_qr_code(qr_code)`, `idx_tickets_booking_id`, `idx_tickets_seat_id`, `idx_tickets_checked_in_by`; 4 FK (`bookings`, `showtimes`, `seats`, `users`); `chk_tickets_price (price >= 0)`.
- **Cột**: `id BIGINT PK`, `booking_id BIGINT NULL`, `showtime_id BIGINT NOT NULL`, `seat_id BIGINT NOT NULL`, `price DECIMAL(15,2) NOT NULL` (`V3`), `ticket_status ENUM('AVAILABLE','HOLDING','BOOKED') NOT NULL`, `qr_code VARCHAR(255) NULL`, `checked_in_at DATETIME(6) NULL`, `checked_in_by BIGINT NULL`.

#### 16. `booking_foods` (`BookingFood.java`) & 17. `movie_ratings` (`MovieRating.java`)
- **`booking_foods`**: `id BIGINT PK`, `booking_id BIGINT NOT NULL` (`idx_booking_foods_booking_id`), `food_id BIGINT NOT NULL` (`idx_booking_foods_food_id`), `quantity INT NOT NULL`, `unit_price DECIMAL(15,2) NOT NULL` (`V3`), `subtotal DECIMAL(15,2) NOT NULL` (`V3`). CHECK: `quantity > 0 AND unit_price >= 0 AND subtotal >= 0`.
- **`movie_ratings`**: `id BIGINT PK`, `movie_id BIGINT NOT NULL`, `user_id BIGINT NOT NULL` (`idx_movie_ratings_user_id`), `score INT NOT NULL` (`chk_movie_ratings_score: 1..5`), `comment TEXT NULL`, `created_at/updated_at DATETIME(6) NOT NULL`. Unique: `uk_movie_ratings_movie_user(movie_id, user_id)`.

#### 18. `system_settings` (`SystemSetting.java`)
- `id BIGINT PK`, `setting_key VARCHAR(120) NOT NULL` (`uk_system_settings_key`), `setting_value VARCHAR(1000) NOT NULL`, `description VARCHAR(500) NULL`, `created_at/updated_at DATETIME(6) NULL` (`@PrePersist/@PreUpdate` dùng `LocalDateTime.now()`).

#### 19. `notifications` (`Notification.java`), 20. `notification_reads` (`NotificationRead.java`, `V4`) & 21. `audit_logs` (`AuditLog.java`, `V7`)
- **`notifications`**: `id BIGINT PK`, `recipient_user_id BIGINT NULL`, `recipient_role ENUM('ADMIN','MANAGER','STAFF','USER') NULL`, `branch_id BIGINT NULL`, `type ENUM('BOOKING_STATUS','PROMOTION','REFUND_REQUEST','LOW_STOCK','SYSTEM') NOT NULL`, `title VARCHAR(255) NOT NULL`, `message VARCHAR(1000) NOT NULL`, `target_type VARCHAR(255) NULL`, `target_id VARCHAR(255) NULL`, `created_at DATETIME(6) NULL` (`idx_notifications_created_at`). *(Cột `read_at` đã bỏ tại `V4`.)*
- **`notification_reads`**: `id BIGINT PK`, `notification_id BIGINT NOT NULL`, `user_id BIGINT NOT NULL`, `read_at DATETIME(6) NOT NULL`. Unique `uk_notification_reads_notification_user(notification_id, user_id)`, index `idx_notification_reads_user(user_id, notification_id)`, 2 FK `ON DELETE CASCADE`.
- **`audit_logs`**: `id BIGINT PK`, `actor_id BIGINT NULL`, `actor_username VARCHAR(255) NULL`, `actor_role ENUM(...) NULL`, `branch_id BIGINT NULL`, `action ENUM(... 9 values, V7) NOT NULL`, `target_type VARCHAR(255) NULL`, `target_id VARCHAR(255) NULL`, `details VARCHAR(1000) NULL`, `created_at DATETIME(6) NULL` (`idx_audit_logs_created_at`).

---

### 4.3 Kiến trúc Repository, Khóa Bi quan & Truy vấn Động (23 Files)

#### A. Bảng Toàn bộ Khóa Bi quan (`@Lock(PESSIMISTIC_WRITE)`) & Cập nhật Nguyên tử (`@Modifying`)

| Repository & Method | Loại khóa / SQL | Thứ tự khóa & Nhận xét kỹ thuật |
| --- | --- | --- |
| `TicketRepository.findSeatsForUpdate(showtimeId, seatIds)` | `PESSIMISTIC_WRITE` | **`ORDER BY t.id`** — chống deadlock AB-BA tuyệt đối khi nhiều khách đặt trùng tập ghế. |
| `TicketRepository.findByShowtimeIdForUpdate(showtimeId)` | `PESSIMISTIC_WRITE` | **`ORDER BY t.id`** — dùng khi kiểm tra khóa giá suất chiếu (`ShowtimeService.update`). |
| `BookingRepository.findPendingByShowtimeIdForUpdate(showtimeId)` | `PESSIMISTIC_WRITE` | **`ORDER BY b.id`** — dùng khi hủy suất chiếu để hủy an toàn mọi đơn `PENDING`. |
| `BookingRepository.findByIdForUpdate(id)` / `findByBookingCodeForUpdate(code)` | `PESSIMISTIC_WRITE` | Khóa đơn lẻ cho callback VNPay, hủy đơn, cleanup job, hoàn tiền 2 pha. |
| `UserRepository.findByIdForUpdate(id)` | `PESSIMISTIC_WRITE` | Tuần tự hóa cộng/trừ `users.total_spending` & cập nhật `MembershipTier`. |
| `FoodRepository.findByIdIn(ids)` | `PESSIMISTIC_WRITE` | **Thiếu `ORDER BY f.id`** và đặt trùng tên method đọc phổ thông (xem `REL-05`). |
| `PromotionRepository.reserveUsage` / `releaseUsage` / `incrementUsage` | `@Modifying(flushAutomatically=true)` | Thiếu `clearAutomatically=true`; `WHERE upper(p.code) = upper(:code)` **vô hiệu hóa index `uk_promotions_code`** (xem `REL-05`). |
| `MovieRepository.startShowing(today)` / `finishShowing(today)` | `@Modifying` | Bulk transition 1 chiều; thiếu `flushAutomatically`/`clearAutomatically`. |

#### B. Kiến trúc `@EntityGraph`, Criteria API & JPA Specifications
- **`BookingRepository`**: gắn 10-path `@EntityGraph` (`user`, `staffUser`, `payment`, `payment.refundProcessedBy`, `showtime`, `showtime.movie`, `showtime.room`, `showtime.room.branch`, `tickets`, `tickets.seat`) trên 11 phương thức đọc; tách `bookingFoods` sang `@BatchSize(100)`. `findRecent(branchId, staffId, limit)` chạy 2 bước: `findRecentIds(..., PageRequest.of(0, limit))` → `findDetailedByIdIn(ids)` → sắp xếp lại trong Java.
- **`BookingSearchRepositoryImpl`** (Criteria API): `searchIds(BookingSearchFilter, Pageable)` trả `Page<Long>` (`createdAt DESC, id DESC`), `totals(filter)` chạy 1 câu Criteria `Tuple` tính đồng thời `completed`, `refundRequested`, `paidAmount` trên toàn tập khớp lọc. Hỗ trợ khớp chuỗi `q` (escape `%`, `_`, `!` bằng `'!'`) trên `bookingCode`, `user.username`, `movie.movieName`, `branch.name`, và subquery `EXISTS` trên `Ticket`/`Seat` (`seatCode` hoặc `ticket.id` tối đa 18 chữ số).
- **`MovieCatalogSpecifications`** (`JpaSpecificationExecutor`): lọc `isPublic`, `movieName` (escaped LIKE), `status`, `ageRating`, `genreId` (dùng `EXISTS` subquery tránh nhân dòng), sắp xếp DB (`DEFAULT`, `NEWEST`, `DURATION`, `RATING` bằng correlated `COALESCE(AVG(r.score), 0.0)`), rồi 2 truy vấn gộp `findByIdIn` + `movieRatingRepository.findStatsByMovieIds`.
- **Các Repository đọc/báo cáo khác**:
  - `BookingRepository`: `findPaidByPaymentDate`, `findPaidByShowtimeStart`, `findStaffBookingsByBusinessDate`, `findStaffCashMovements`, `countByStatusInBranch`, `countByStatusCreatedBetween`, `sumRefundedAmount`, `findExpiredBookingIds` (`ORDER BY b.id`).
  - `TicketRepository`: 9-path `@EntityGraph` trên `findById`/`findByQrCode`; `countGroupedByShowtimeIds`; `countCheckedInBetween`.
  - `ShowtimeRepository`: `existsOverlappingShowtime` / `Excluding` (`startTime < newEnd + 15m AND endTime > newStart - 15m`), `findByBranchAndDate` *(thiếu `@EntityGraph`)*, `findStartingBetween`, `findUpcoming`, `findMovieIdsByBranchId`.
  - `NotificationRepository`: `findVisibleCandidates(userId, role, branchId, PageRequest.of(0, 100))`.
  - `AuditLogRepository`: `findTop100ByOrderByCreatedAtDesc`, `findTop100ByBranchIdOrderByCreatedAtDesc`.
  - `PaymentEventRepository`: `findByBookingIdOrderByCreatedAtAscIdAsc`.

---

### 4.4 Lịch sử Tiến hóa Schema Flyway (`V1` → `V7`)

| Phiên bản | File Migration | Tóm tắt kỹ thuật chi tiết |
| --- | --- | --- |
| **V1** | [V1__baseline_schema.sql](../../backend/src/main/resources/db/migration/V1__baseline_schema.sql) (378 dòng) | Dựng toàn bộ 19 bảng InnoDB `utf8mb4_unicode_ci`, tên khóa ngoại/unique/index trùng khớp `@Table` entity, 15 `CHECK` constraints (ban đầu tiền tệ hỗn hợp `DECIMAL(38,2)`/`(12,2)`/`(15,2)`). |
| **V2** | [V2__legacy_catch_up.sql](../../backend/src/main/resources/db/migration/V2__legacy_catch_up.sql) (376 dòng) | Catch-up idempotent (4 stored procedures tạm tự drop cuối file) cho DB cũ trước Flyway: thêm 5 cột refund gateway, 2 cờ `bookings`, chuyển `users.role` thành `VARCHAR(20)`, chạy **18 pre-flight checks (`SIGNAL SQLSTATE '45000'`)** kiểm tra dữ liệu bẩn (role/status sai, tiền/tồn/điểm âm, trùng genre/QR, `branch_id` mồ côi), chuẩn hóa NULL và bổ sung 11 index, 14 CHECK, 3 FK chi nhánh. |
| **V3** | [V3__money_precision_and_enum_checks.sql](../../backend/src/main/resources/db/migration/V3__money_precision_and_enum_checks.sql) (88 dòng) | Pre-flight kiểm tra không có số tiền vượt `9,999,999,999,999.99` và giá trị enum hợp lệ; chuẩn hóa mọi cột tiền sang **`DECIMAL(15,2)`**; thêm `chk_payments_status` và `chk_payments_refund_gateway_status`. |
| **V4** | [V4__notification_reads.sql](../../backend/src/main/resources/db/migration/V4__notification_reads.sql) (32 dòng) | Tạo `notification_reads` (2 FK `ON DELETE CASCADE`), `INSERT IGNORE` backfill từ `notifications.read_at IS NOT NULL` sang từng user khớp phạm vi, rồi `DROP COLUMN read_at`. |
| **V5** | [V5__payment_events.sql](../../backend/src/main/resources/db/migration/V5__payment_events.sql) (27 dòng) | Tạo bảng `payment_events` append-only với FK `RESTRICT` tới `bookings(id)` và `chk_payment_events_type`. |
| **V6** | [V6__room_seat_capacity.sql](../../backend/src/main/resources/db/migration/V6__room_seat_capacity.sql) (9 dòng) | Backfill `rooms.seat_capacity = COUNT(seats)` cho các phòng đã có ghế và bổ sung `chk_rooms_seat_capacity`. |
| **V7** | [V7__audit_refund_requested.sql](../../backend/src/main/resources/db/migration/V7__audit_refund_requested.sql) (8 dòng) | Mở rộng `audit_logs.action` thêm `'REFUND_REQUESTED'` ở cuối danh sách ENUM (an toàn với `EnumType.STRING`). |

---

### 4.5 Đặc tả Keyspace Redis & Kịch bản Lua Nguyên tử

Tất cả key/value dùng `StringRedisSerializer` ([RedisConfig.java](../../backend/src/main/java/com/ltweb/backend/config/RedisConfig.java)).

| Key Pattern | Value | TTL | Thao tác đọc/ghi | Hành vi khi Redis lỗi |
| --- | --- | --- | --- | --- |
| `auth:access:revoked:{jti}` | `"1"` | `Duration.between(now, exp)` (`<= 30m`) | `SET EX` (logout), `EXISTS` (mỗi request JWT hợp lệ) | Request JWT fail 500 |
| `auth:refresh:active:{jti}` | `{username}` | `Duration.between(now, exp)` (`<= 30d`) | `SET EX` (login/refresh), **Lua CAS-DEL** (refresh/logout) | Refresh fail; mất dữ liệu Redis buộc đăng nhập lại |
| `seat_hold:{showtimeId}:{seatId}` | `{bookingCode}` | `booking.holdMinutes` (mặc định `6m`) | `SET NX EX` (checkout), `MGET` (seat map), **Lua CAS-DEL** (afterCommit/rollback) | Checkout online fail; `getTicketsByShowtimeId` hiện lỗi (chưa fallback DB); release sau commit catch & log |
| `otp:limit:{email}` | Số nguyên đếm | `1 phút` (reset TTL ở mọi lần `INCR`) | `INCR` + `EXPIRE`; chặn nếu `count > 5` | Quên mật khẩu lỗi 500 |
| `otp:code:{email}` | `6 chữ số` (`SecureRandom`) | `5 phút` | `SET EX`, `GET`, `DEL` | Quên/đặt lại mật khẩu lỗi 500 |

**Kịch bản Lua Compare-And-Delete nguyên tử dùng chung (nguyên văn trong [JwtService.java](../../backend/src/main/java/com/ltweb/backend/service/JwtService.java#L38-L41) và [BookingTransactionEffects.java](../../backend/src/main/java/com/ltweb/backend/service/BookingTransactionEffects.java#L18-L21)):**
```lua
if redis.call('get', KEYS[1]) == ARGV[1] then
    return redis.call('del', KEYS[1])
else
    return 0
end
```
- Trong `JwtService`: `KEYS[1] = "auth:refresh:active:" + jti`, `ARGV[1] = sub` (username) — đảm bảo trong cuộc đua đa luồng chỉ đúng 1 request nhận `1L` (winner), mọi request trùng nhận `0L` → `401 TOKEN_INVALID`.
- Trong `BookingTransactionEffects`: `KEYS[1] = "seat_hold:" + showtimeId + ":" + seatId`, `ARGV[1] = bookingCode` — đảm bảo đơn cũ bị dọn trễ không bao giờ xóa nhầm khóa ghế của đơn mới đã chiếm lại ghế đó.


---

## 5. Kiến trúc Bảo mật, Phân quyền & Mô hình Đe dọa STRIDE

### 5.1 Chuỗi Filter Spring Security & Luồng Xử lý Request

```mermaid
flowchart LR
    REQ["HTTP Request (/api/**)"] --> CORS["CorsFilter (allowed-origins, allowCredentials=true)"]
    CORS --> JWTF["JwtAuthenticationFilter (@BearerTokenAuthenticationFilter)"]
    JWTF -->|"Không có Bearer"| OA2["OAuth2LoginFilter (/oauth2/**, /login/oauth2/**)"]
    JWTF -->|"Có Bearer -> lỗi"| EP["JwtAuthenticationEntryPoint (401 ErrorResponse JSON)"]
    JWTF -->|"Có Bearer -> hợp lệ"| RASC["RequestAttributeSecurityContextRepository (role -> ROLE_*)"]
    RASC --> AUTHZ["AuthorizationFilter (SecurityConfig URL rules)"]
    OA2 --> AUTHZ
    AUTHZ -->|"JWT hợp lệ, sai URL role"| B403["BearerTokenAccessDeniedHandler (403 Empty + WWW-Authenticate)"]
    AUTHZ -->|"Anonymous vào URL private"| EP
    AUTHZ -->|"Đạt URL rule"| AOP["@EnableMethodSecurity (@PreAuthorize trên Controller)"]
    AOP -->|"Thiếu role"| GEH403["GlobalExceptionHandler (403 ErrorResponse JSON)"]
    AOP -->|"Đạt"| SVC["Service Policy (CurrentUserProvider · Ownership · Branch Scoping)"]
```

- **Chú ý quan trọng khi thiết kế Security**:
  - `JwtAuthenticationFilter` không đăng ký làm Spring `@Component` bean mà khởi tạo thủ công trong `SecurityConfig.addFilterAt(...)` để tránh Spring Boot đăng ký trùng vào Servlet Filter Chain.
  - Mọi request mang header `Authorization: Bearer <invalid>` kể cả tới **public endpoint** đều bị `JwtAuthenticationFilter` từ chối ngay bằng `401` (không fallback về anonymous).
  - Không cấu hình `SessionCreationPolicy.STATELESS` (mặc định `IF_REQUIRED` để phục vụ trạng thái OAuth2 state/nonce).

### 5.2 Giải phẫu JWT (HS512) & Cổng Kiểm tra Pre-Redis 4 Bước

```json
// Header
{ "alg": "HS512" }

// Payload (JwtService.java:45-81)
{
  "sub": "staff_hcm1",
  "iat": 1765169000,
  "exp": 1765170800,
  "jti": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d",
  "token_use": "access",
  "role": "STAFF",
  "branchId": 1
}
```

- **Thời gian sống**: `access` = **30 phút**, `refresh` = **30 ngày** (tính theo `Clock` múi giờ `Asia/Ho_Chi_Minh`).
- **Pre-Redis Validation Gate** (`JwtService.validate(token, expectedUse)`, `L141–173`) — **0 lời gọi Redis** nếu bất kỳ bước nào sau đây thất bại:
  1. Chuỗi non-blank → `SignedJWT.parse()` thành công → Header đúng `JWSAlgorithm.HS512` → Chữ ký `MACVerifier(secretKey UTF-8)` hợp lệ.
  2. `token_use` khớp tuyệt đối `"access"` hoặc `"refresh"`; `sub`, `jti`, `role` đều non-blank.
  3. Mốc thời gian hợp lệ: `exp != null && exp > now`, `iat != null && iat <= now`, `exp > iat`, `nbf == null || nbf <= now`.
  4. `UserRole.valueOf(role)` hợp lệ.
- Sau khi qua cả 4 bước:
  - **Access token**: kiểm tra `!Boolean.TRUE.equals(redis.hasKey("auth:access:revoked:" + jti))`.
  - **Refresh token**: thực thi Lua CAS-Delete trên `auth:refresh:active:{jti}` so khớp `ARGV[1] == sub`.

### 5.3 Ma trận Kiểm soát Truy cập Chi tiết (RBAC · Ownership · Branch Scoping)

| Nghiệp vụ | Policy / Enforcement | `ADMIN` | `MANAGER` | `STAFF` | `USER` | Anonymous |
| --- | --- | :---: | :---: | :---: | :---: | :---: |
| **Xem phim công khai / Catalog / Đánh giá** | `MovieService.canViewMovie` | Cả phim nháp (`isPublic=false`) | Chỉ `isPublic=true` (`GET /movie` bị lọc theo suất CN mình) | Chỉ `isPublic=true` | Chỉ `isPublic=true` | Chỉ `isPublic=true` |
| **Xem chi nhánh (`GET /branch`)** | `BranchService.getAllBranches` | Tất cả | Chỉ CN mình | Tất cả | Tất cả | Tất cả |
| **Xem sơ đồ ghế (`GET /ticket/showtime/{id}`)** | `TicketService:245-262` | Tất cả | Chỉ CN mình | Chỉ CN mình | Tất cả | Tất cả |
| **Đặt vé Online (`POST /booking`)** | Authenticated | Có | Có | Có | Có | 401 |
| **Áp mã khuyến mãi (`PATCH /booking/{id}/apply-promotion`)** | `BookingAccessPolicy.requireOwner` | Chỉ đơn tự đặt | Chỉ đơn tự đặt | Chỉ đơn tự đặt | Chỉ đơn tự đặt | 401 |
| **Bán vé tại Quầy & Tra cứu khách** | `requireCanCreateAtCounter` | Mọi CN | **403** | Chỉ CN mình | **403** | 401 |
| **Xem chi tiết & Tìm kiếm đơn (`GET /booking/{id}`, `/search`)** | `requireCanView`, `toFilter` | Mọi CN | Chỉ CN mình | Chỉ CN mình | Chỉ đơn mình (không vào `/search`) | 401 |
| **Hủy đơn `PENDING` (`DELETE /booking/{id}`)** | `requireCanCancel` | Mọi CN | **403** *(trừ đơn tự đặt)* | Chỉ CN mình | Chỉ đơn mình | 401 |
| **Tạo URL VNPay (`POST /v1/vnpay/payment-url`)** | `VnpayService:72-85` (inline) | Mọi đơn | Chỉ đơn tự đặt | Chỉ đơn tự bán (`staffUser`) | Chỉ đơn mình | 401 |
| **Gửi yêu cầu hoàn (`POST /booking/{id}/refund-request`)** | `requireCanRequestRefund` | Đơn mình + mọi đơn POS | Đơn mình + đơn POS cùng CN | Đơn mình + đơn POS cùng CN | Chỉ đơn mình | 401 |
| **Duyệt/Từ chối hoàn, `querydr`, `/v1/vnpay/refund`** | `requireRefundOperator` + `requireCanRefund` | Mọi CN | Chỉ CN mình (`ACTIVE` & `!BLOCKED`) | **403** | **403** | 401 |
| **Soát vé Check-in (QR text/ảnh / Mã đơn)** | `TicketService.requireBookingCheckInAccess` | Mọi CN | Chỉ CN mình (`403 TICKET_WRONG_BRANCH`) | Chỉ CN mình (`403 TICKET_WRONG_BRANCH`) | **403** | 401 |
| **Quản lý Phòng / Ghế / Suất chiếu** | `Room/Seat/ShowtimeService` | Mọi CN (duy nhất xóa suất) | Chỉ CN mình (không xóa suất) | Chỉ `GET /showtime/today` | Public reads | Public reads |
| **Quản lý Đồ ăn / Khuyến mãi** | `FoodService` / `PromotionService` | Mọi CN + Global (`branchId=null`) | Chỉ CN mình (**cấm sửa/xóa Global**) | Đọc theo CN | Public/Auth reads | Public `GET /food` |
| **Quản lý Người dùng (`/users`)** | `UserService.requireUserAccess` | Mọi vai trò | Chỉ `STAFF` cùng CN | **403** | Chỉ `/my-info` | Chỉ `POST /sign-up` |
| **Báo cáo Doanh thu / Vận hành / Analytics / Audit / XLSX** | `resolveScopedBranchId` | Mọi CN | Khóa cứng vào CN mình | Chỉ `/staff/dashboard` | **403** | 401 |
| **Phim / Đạo diễn / Thể loại / Media / System Settings / Cleanup** | `@PreAuthorize("hasRole('ADMIN')")` | Toàn quyền | **403** | **403** | **403** | 401 |

### 5.4 Mô hình Đe dọa STRIDE (Backend Security Threat Model)

| Mối đe dọa STRIDE | Cơ chế phòng thủ hiện có | Lỗ hổng tồn dư phát hiện trong mã nguồn (xem Chương 12) |
| --- | --- | --- |
| **S — Spoofing** (Giả mạo danh tính) | JWT ký `HS512`, `token_use` tách `access`/`refresh`, kiểm tra `jti` blacklist & Lua CAS-Delete refresh, BCrypt password, magic-byte kiểm tra ảnh. | **SEC-01**: OTP 6 chữ số không giới hạn số lần nhập sai + bypass rate-limit bằng hoa/thường email. **SEC-02**: OAuth2 chấp nhận `email_verified=null`, tự động liên kết tài khoản `ADMIN`/`MANAGER` cùng email, chưa hủy `JSESSIONID` sau callback. |
| **T — Tampering** (Giả mạo dữ liệu/giao dịch) | Server tự tính giá, khóa dòng `FOR UPDATE`, HMAC-SHA512 trên VNPay (`MessageDigest.isEqual` ở RefundGateway), `StompInboundGuard` chặn client gửi frame STOMP, `UserMapper.updateProfile` allowlist 5 trường. | **SEC-04**: `VnpayUtil.hmacSHA512` trả `""` khi lỗi crypto, lỗi dư `&`, callback dùng `equalsIgnoreCase`. **REL-07**: thiếu `@Valid` trên nhiều DTO, `UserMapper.updateUser` ghi đè `null`. |
| **R — Repudiation** (Chối bỏ hành vi) | `audit_logs` (9 `AuditAction`), `payment_events` append-only với FK `RESTRICT` chống xóa đơn, lưu `refundProcessedBy` & `checkedInBy`. | `AuditLogService` ghi `branchId` theo actor (khi `ADMIN` thao tác, `MANAGER` CN không thấy) và chạy cùng transaction (rollback nếu thao tác thất bại); chưa audit thao tác hủy đơn/đổi mật khẩu/thay đổi phim. |
| **I — Information Disclosure** (Lộ lọt thông tin) | Ẩn chi tiết SQL trong `DataIntegrityViolationException`, che PII trong `StaffCustomerService.lookup`, bỏ `bookingId` trong `TicketMapper`, không lưu `vnp_SecureHash` trong `payment_events`. | **SEC-03**: `GlobalExceptionHandler` trả `ex.toString() + ex.getMessage()` ở 500; OAuth2 redirect rò `exception.getMessage()`; `forgotPassword` gây account enumeration; `DataSeedService` log mật khẩu mặc định qua `log.warn` và nhúng email cá nhân; `NotificationService.canView` có nguy cơ lộ thông báo cá nhân cho `ADMIN`/`MANAGER`. |
| **D — Denial of Service** (Từ chối dịch vụ) | Pre-Redis JWT gate chặn rác trước Redis, `max-file-size: 5MB`, `maxPendingPerUser = 2`, `maxTicketsPerTransaction = 8`, `RestTemplate` timeout 5s/15s, SMTP timeout 5s. | **PERF-02**: `GET /users` không chặn max `size`; báo cáo doanh thu/analytics không giới hạn khoảng ngày (nguy cơ OOM); `BookingTicketEmailListener` chạy SMTP đồng bộ làm nghẽn thread pool; `VnpayService.queryDr` giữ `FOR UPDATE` suốt 20s; `PromotionRepository` khóa toàn bảng `promotions`. |
| **E — Elevation of Privilege** (Leo thang đặc quyền) | `@EnableMethodSecurity`, `RoleCheckPlacementTest`, `BookingAccessPolicy`, `UserService` ép `role=USER` ở `/sign-up` và `role=STAFF` cho `MANAGER`. | **SEC-02**: HTTP session còn sống kết hợp tắt CSRF & `allowCredentials=true` sau Google OAuth2. **SEC-05**: `AccessDeniedException` trong `JwtDecoderConfig` thoát khỏi filter thành 500. |

---

## 6. Đặc tả Giao diện API (114 Endpoints), Hợp đồng DTO, STOMP & 65 Mã lỗi

### 6.1 Quy ước REST Toàn cục & Envelopes

- **Base URL**: `http://<host>:8081/api` (`server.port: 8081`, `server.servlet.context-path: /api`).
- **Multipart Upload**: `max-file-size: 5MB`, `max-request-size: 6MB`.
- **Standard Envelopes**:
  - `ApiResponse<T>` (`@JsonInclude(NON_NULL)`): `{ "code": 200, "message": "...", "result": <T> }` — mọi JSON API đều trả HTTP **200 OK**.
  - `ErrorResponse`: `{ "code": <int>, "error": "<HTTP reason>", "message": "...", "timestamp": "<ISO-8601 +07:00>", "path": "/api/..." }`.
  - `PageResponse<List<T>>` (**1-based `page`**, payload dưới **`data`**): dùng cho `/movie/catalog`, `/movie/{id}/ratings`, `/users`.
  - `BookingPageResponse` (**0-based `page`**, payload dưới **`content`**, kèm `summary { completed, refundRequested, paidAmount }`): dùng cho `/booking/search`.
  - **Raw / Binary responses** (không bọc `ApiResponse`): `GET /v1/vnpay/ipn` (raw `Map<String,String>`), `GET /movie/media/{filename}` (`Resource`, cache 30 ngày), `GET /admin/reports/export/*.xlsx` (`byte[]` OpenXML).

### 6.2 Danh mục Đầy đủ Toàn bộ 114 Endpoints (115 URL Mappings — 24 Controllers)

*Đường dẫn đã lược bỏ tiền tố `/api`. Cột **Security** nêu rõ `HTTP rule / @PreAuthorize`.*

#### 1. `AuthController` (6 endpoints)
| # | Method | Path | Security (`HTTP` / `@PreAuthorize`) | Input & Validation | Response & Service |
| --: | --- | --- | --- | --- | --- |
| 1 | `POST` | `/auth/login` | `permitAll` / — | Body `LoginRequest` *(thiếu `@Valid`)* | `ApiResponse<LoginResponse>` → `AuthService.login` |
| 2 | `POST` | `/auth/logout` | `permitAll` / — | Header `Authorization` (opt) + Body `LogoutRequest` (opt) | `ApiResponse<Void>` → `AuthService.logout` |
| 3 | `POST` | `/auth/refresh` | `permitAll` / — | Body `RefreshTokenRequest` *(thiếu `@Valid`)* | `ApiResponse<LoginResponse>` → `AuthService.refresh` |
| 4 | `POST` | `/auth/change-password` | `authenticated` / — | Body `ChangePasswordRequest` *(thiếu `@Valid`)* | `ApiResponse<Void>` → `AuthService.changePassword` |
| 5 | `POST` | `/auth/forgot-password` | `permitAll` / — | `@Valid ForgotPasswordRequest` (`email @NotBlank @Email`) | `ApiResponse<Void>` → `AuthService.forgotPassword` |
| 6 | `POST` | `/auth/reset-password` | `permitAll` / — | `@Valid ResetPasswordRequest` (`email`, `otp`/`OTP`, `newPassword >= 6`) | `ApiResponse<Void>` → `AuthService.resetPassword` |

#### 2. `UserController` (9 handlers / 10 URL mappings)
| # | Method | Path | Security (`HTTP` / `@PreAuthorize`) | Input & Validation | Response & Service |
| --: | --- | --- | --- | --- | --- |
| 7 | `POST` | `/sign-up` | `permitAll` / — | `@Valid CreateUserRequest` *(chỉ `password @Size(min=6)`)* | `ApiResponse<UserResponse>` → `UserService.createUser` |
| 8 | `POST` | `/users` & `/user` | `/user` `permitAll`, `/users` auth / `ADMIN,MANAGER` | `@Valid CreateUserRequest` | `ApiResponse<UserResponse>` → `UserService.createUserByAdmin` |
| 9 | `GET` | `/users` | auth / `ADMIN,MANAGER` | Query `page=1`, `size=10` *(không chặn max)*, `username`, `email`, `phone` | `ApiResponse<PageResponse<List<UserResponse>>>` → `UserService.searchUsers` |
| 10 | `GET` | `/users/{id}` | auth / `ADMIN,MANAGER` | Path `id` | `ApiResponse<UserResponse>` → `UserService.getUserById` |
| 11 | `PUT` | `/users/{id}` | auth / `ADMIN,MANAGER` | Path `id`, `@Valid UpdateUserRequest` *(0 constraints)* | `ApiResponse<UserResponse>` → `UserService.updateUser` |
| 12 | `DELETE` | `/users/{id}` | auth / `ADMIN,MANAGER` | Path `id` | `ApiResponse<String>` (`result=null`) → `UserService.deleteUser` |
| 13 | `PUT` | `/users/{id}/status` | auth / `ADMIN,MANAGER` | Path `id`, Query `status` (`UserStatus`, required) | `ApiResponse<UserResponse>` → `UserService.updateUserStatus` |
| 14 | `GET` | `/my-info` | auth / — (`@PostAuthorize`) | — | `ApiResponse<UserResponse>` → `UserService.getMyInfo` |
| 15 | `PUT` | `/my-info` | auth / — (`@PostAuthorize`) | `@Valid UpdateProfileRequest` (`dob @PastOrPresent`, `gender`, `email`) | `ApiResponse<UserResponse>` → `UserService.updateMyInfo` |

#### 3. `BookingController` (`/booking` — 13 endpoints)
| # | Method | Path | Security (`HTTP` / `@PreAuthorize`) | Input & Validation | Response & Service |
| --: | --- | --- | --- | --- | --- |
| 16 | `POST` | `/booking` | auth / — | `@Valid CreateBookingRequest` (`showtimeId`, `seatIds`, `foods` qty `1..50`, `promotionCode`) | `ApiResponse<BookingResponse>` → `BookingService.createBooking` |
| 17 | `POST` | `/booking/staff` | auth / `ADMIN,STAFF` | `@Valid StaffBookingRequest` (`showtimeId`, `seatIds`, `foods`, `customer*`, `confirmedCustomerId`, `paymentMethod`) | `ApiResponse<BookingResponse>` → `BookingService.createStaffBooking` |
| 18 | `GET` | `/booking/search` | auth / `ADMIN,STAFF,MANAGER` | Query `BookingSearchRequest` (`q,status,paymentStatus,branchId,from,to,showtimeDate,checkedInDate,page=0,size=15..100`) | `ApiResponse<BookingPageResponse>` → `BookingService.searchBookings` |
| 19 | `GET` | `/booking/refunds` | auth / `ADMIN,MANAGER` | — | `ApiResponse<List<BookingResponse>>` → `BookingService.getRefundBookings` |
| 20 | `GET` | `/booking/{id}` | auth / — *(service policy)* | Path `id` | `ApiResponse<BookingResponse>` → `BookingService.getBookingById` |
| 21 | `GET` | `/booking/my-bookings/list` | auth / — | — | `ApiResponse<List<BookingResponse>>` → `BookingService.getMyBookingsList` |
| 22 | `GET` | `/booking/my-bookings/{id}` | auth / — | Path `id` | `ApiResponse<BookingResponse>` → `BookingService.getMyBookings` |
| 23 | `PUT` | `/booking/{id}` | auth / `ADMIN,STAFF` | Path `id`, `@Valid UpdateBookingRequest` *(0 constraints)* | `ApiResponse<BookingResponse>` → `BookingService.updateBooking` |
| 24 | `DELETE` | `/booking/{id}` | auth / — *(service policy)* | Path `id` | `ApiResponse<String>` (`result=null`) → `BookingService.cancelBooking` |
| 25 | `PATCH` | `/booking/{id}/apply-promotion` | auth / — *(owner)* | Path `id`, Body `Map<String,String> {promotionCode}` | `ApiResponse<BookingResponse>` → `BookingService.applyPromotion` |
| 26 | `POST` | `/booking/{id}/refund-request` | auth / — *(policy)* | Path `id`, Body `Map<String,String> {reason}` | `ApiResponse<BookingResponse>` → `BookingService.requestRefund` |
| 27 | `POST` | `/booking/{id}/refund-process` | auth / `ADMIN,MANAGER` | Path `id`, Body `Map<String,Object> {approved,note}` *(legacy)* | `ApiResponse<BookingResponse>` → `BookingService.processRefund` |
| 28 | `POST` | `/booking/{id}/refund-decision` | auth / `ADMIN,MANAGER` | Path `id`, `@Valid ProcessRefundRequest` (`approved @NotNull`, `note <= 1000`) | `ApiResponse<BookingResponse>` → `BookingService.processRefund` |

#### 4. `TicketController` (`/ticket` — 7 endpoints) & 5. `StaffController` (`/staff` — 2 endpoints)
| # | Method | Path | Security (`HTTP` / `@PreAuthorize`) | Input & Validation | Response & Service |
| --: | --- | --- | --- | --- | --- |
| 29 | `GET` | `/ticket` | auth / `ADMIN` | — | `ApiResponse<List<TicketResponse>>` → `TicketService.getAllTickets` |
| 30 | `GET` | `/ticket/showtime/{showtimeId}` | `permitAll` / — *(ops scoped CN)* | Path `showtimeId` | `ApiResponse<List<TicketResponse>>` → `TicketService.getTicketsByShowtimeId` |
| 31 | `GET` | `/ticket/{id}` | auth / — | Path `id` | `ApiResponse<TicketResponse>` → `TicketService.getTicketById` |
| 32 | `POST` | `/ticket/check-in` | auth / `ADMIN,STAFF,MANAGER` | `@Valid CheckInTicketRequest` (`code @NotBlank`) | `ApiResponse<TicketCheckInResponse>` → `TicketService.checkIn` |
| 33 | `POST` | `/ticket/check-in/qr-image` | auth / `ADMIN,STAFF,MANAGER` | Multipart `qrImage` | `ApiResponse<TicketCheckInResponse>` → `TicketService.checkInByQRImage` |
| 34 | `PUT` | `/ticket/{id}` | auth / `ADMIN` | Path `id`, `UpdateTicketRequest` *(thiếu `@Valid`)* | `ApiResponse<TicketResponse>` → `TicketService.updateTicket` |
| 35 | `DELETE` | `/ticket/{id}` | auth / `ADMIN` | Path `id` | `ApiResponse<String>` → `TicketService.deleteTicket` |
| 36 | `GET` | `/staff/dashboard` | auth / `ADMIN,STAFF` | — | `ApiResponse<StaffDashboardResponse>` → `StaffOperationsService.getDashboard` |
| 37 | `GET` | `/staff/customers/lookup` | auth / `ADMIN,STAFF` | Query `email`, `phone` (opt) | `ApiResponse<StaffCustomerLookupResponse>` → `StaffCustomerService.lookup` |

#### 6. `VnpayController` (`/v1/vnpay` — 5 endpoints)
| # | Method | Path | Security (`HTTP` / `@PreAuthorize`) | Input & Validation | Response & Service |
| --: | --- | --- | --- | --- | --- |
| 38 | `POST` | `/v1/vnpay/payment-url` | auth / — *(owner/seller/admin)* | `@Valid CreateVnpayRequest` (`@lombok.NonNull` bug, `@Min(1)` on `amount`) + IP | `ApiResponse<Map<String,Object>>` → `VnpayService.createPaymentUrl` |
| 39 | `POST` | `/v1/vnpay/querydr` | `ADMIN,MANAGER` (HTTP + Method) | `@Valid QueryRequest` (`orderId`, `transDate`) + IP | `ApiResponse<String>` → `VnpayService.queryDr` |
| 40 | `POST` | `/v1/vnpay/refund` | `ADMIN,MANAGER` (HTTP + Method) | `@Valid RefundRequest` (`trantype`, `orderId`, `transDate`, `user`, `amount >= 1`) + IP | `ApiResponse<String>` → `VnpayService.refund` |
| 41 | `GET` | `/v1/vnpay/return` | `permitAll` / — | Query `Map<String,String>` (`vnp_*`) | `ApiResponse<Map<String,Object>>` → `VnpayCallbackService.processReturnUrl` |
| 42 | `GET` | `/v1/vnpay/ipn` | `permitAll` / — | Query `Map<String,String>` (`vnp_*`) | **Raw `Map<String,String>`** → `VnpayCallbackService.processIpn` |

#### 7. `MovieController` (`/movie` — 11) & 8. `MovieMediaController` (`/movie/media` — 2)
| # | Method | Path | Security (`HTTP` / `@PreAuthorize`) | Input & Validation | Response & Service |
| --: | --- | --- | --- | --- | --- |
| 43 | `POST` | `/movie` | auth / `ADMIN` | `@Valid CreateMovieRequest` (`movieName`, `thumbnailUrl`, `durationMinutes > 0`, `genreIds`) | `ApiResponse<MovieResponse>` → `MovieService.createMovie` |
| 44 | `GET` | `/movie` | `permitAll` / — | Query `movieName` (opt) | `ApiResponse<List<MovieResponse>>` → `MovieService.getAllMovies` |
| 45 | `GET` | `/movie/catalog` | `permitAll` / — | Query `movieName,status,genreId,ageRating,sort=DEFAULT,page=1,size=8` | `ApiResponse<PageResponse<List<MovieResponse>>>` → `MovieService.getCatalog` |
| 46 | `GET` | `/movie/upcoming` | `permitAll` / — | — | `ApiResponse<List<MovieResponse>>` → `MovieService.getUpcomingMovies` |
| 47 | `GET` | `/movie/now-showing` | `permitAll` / — | — | `ApiResponse<List<MovieResponse>>` → `MovieService.getNowShowingMovies` |
| 48 | `GET` | `/movie/{id}` | `permitAll` / — | Path `id` | `ApiResponse<MovieResponse>` → `MovieService.getMovieById` |
| 49 | `PUT` | `/movie/{id}` | auth / `ADMIN` | Path `id`, `@Valid UpdateMovieRequest` | `ApiResponse<MovieResponse>` → `MovieService.updateMovie` |
| 50 | `DELETE` | `/movie/{id}` | auth / `ADMIN` | Path `id` | `ApiResponse<String>` → `MovieService.deleteMovie` |
| 51 | `POST` | `/movie/{id}/rating` | auth / — | Path `id`, `@Valid RateMovieRequest` (`score 1..5`, `comment <= 500`) | `ApiResponse<MovieRatingResponse>` → `MovieService.rateMovie` |
| 52 | `GET` | `/movie/{id}/rating/my` | `permitAll` / **`isAuthenticated()`** | Path `id` | `ApiResponse<MovieRatingResponse>` → `MovieService.getMyRating` |
| 53 | `GET` | `/movie/{id}/ratings` | `permitAll` / — | Path `id`, Query `page=1`, `size=10` | `ApiResponse<PageResponse<List<MovieRatingResponse>>>` → `MovieService.getMovieRatings` |
| 54 | `POST` | `/movie/media` | auth / `ADMIN` | Multipart `file` (JPEG/PNG/WebP magic bytes, `<= 5MB`) | `ApiResponse<String>` (`"/movie/media/<uuid>.<ext>"`) |
| 55 | `GET` | `/movie/media/{filename}` | `permitAll` / — | Path `filename` (`[a-f0-9-]{36}\.(jpg\|png\|webp)`) | `ResponseEntity<Resource>` (cache 30d) |

#### 9. `DirectorController` (`/director` — 5) & 10. `GenreController` (`/genre` — 5)
| # | Method | Path | Security (`HTTP` / `@PreAuthorize`) | Input & Validation | Response & Service |
| --: | --- | --- | --- | --- | --- |
| 56 | `GET` | `/director` | `permitAll` / — | — | `ApiResponse<List<DirectorResponse>>` → `DirectorService.getAllDirectors` |
| 57 | `GET` | `/director/{id}` | `permitAll` / — | Path `id` | `ApiResponse<DirectorResponse>` → `DirectorService.getDirectorById` |
| 58 | `POST` | `/director` | auth / `ADMIN` | `@Valid CreateDirectorRequest` (`name @NotBlank <= 255`, `bio <= 1000`) | `ApiResponse<DirectorResponse>` → `DirectorService.createDirector` |
| 59 | `PUT` | `/director/{id}` | auth / `ADMIN` | Path `id`, `@Valid UpdateDirectorRequest` | `ApiResponse<DirectorResponse>` → `DirectorService.updateDirector` |
| 60 | `DELETE` | `/director/{id}` | auth / `ADMIN` | Path `id` | `ApiResponse<String>` → `DirectorService.deleteDirector` |
| 61 | `POST` | `/genre` | auth / `ADMIN` | `@Valid CreateGenreRequest` (`name @NotBlank <= 100`) | `ApiResponse<GenreResponse>` → `GenreService.createGenre` |
| 62 | `GET` | `/genre` | `permitAll` / — | — | `ApiResponse<List<GenreResponse>>` → `GenreService.getAllGenres` |
| 63 | `GET` | `/genre/{id}` | `permitAll` / — | Path `id` | `ApiResponse<GenreResponse>` → `GenreService.getGenreById` |
| 64 | `PUT` | `/genre/{id}` | auth / `ADMIN` | Path `id`, `@Valid UpdateGenreRequest` | `ApiResponse<GenreResponse>` → `GenreService.updateGenre` |
| 65 | `DELETE` | `/genre/{id}` | auth / `ADMIN` | Path `id` | `ApiResponse<String>` → `GenreService.deleteGenre` |

#### 11. `BranchController` (`/branch` — 5), 12. `RoomController` (`/room` — 5) & 13. `SeatController` (`/seat` — 6)
| # | Method | Path | Security (`HTTP` / `@PreAuthorize`) | Input & Validation | Response & Service |
| --: | --- | --- | --- | --- | --- |
| 66 | `POST` | `/branch` | auth / `ADMIN` | `@Valid CreateBranchRequest` (`branchCode <= 50`, `name <= 255`) | `ApiResponse<BranchResponse>` → `BranchService.createBranch` |
| 67 | `GET` | `/branch` | `permitAll` / — | — | `ApiResponse<List<BranchResponse>>` → `BranchService.getAllBranches` |
| 68 | `GET` | `/branch/{id}` | `permitAll` / **`ADMIN,MANAGER`** | Path `id` | `ApiResponse<BranchResponse>` → `BranchService.getBranchById` |
| 69 | `PUT` | `/branch/{id}` | auth / `ADMIN,MANAGER` | Path `id`, `@Valid UpdateBranchRequest` | `ApiResponse<BranchResponse>` → `BranchService.updateBranch` |
| 70 | `DELETE` | `/branch/{id}` | auth / `ADMIN` | Path `id` | `ApiResponse<String>` → `BranchService.deleteBranch` |
| 71 | `POST` | `/room` | auth / `ADMIN,MANAGER` | `@Valid CreateRoomRequest` (`code`, `seatCapacity >= 1`, `branchId`, `roomTechnology`) | `ApiResponse<RoomResponse>` → `RoomService.createRoom` |
| 72 | `GET` | `/room` | `permitAll` / **`ADMIN,MANAGER`** | Query `branchId`, `status` (`RoomStatus`) | `ApiResponse<List<RoomResponse>>` → `RoomService.getAllRooms` |
| 73 | `GET` | `/room/{id}` | `permitAll` / **`ADMIN,MANAGER`** | Path `id` | `ApiResponse<RoomResponse>` → `RoomService.getRoomById` |
| 74 | `PUT` | `/room/{id}` | auth / `ADMIN,MANAGER` | Path `id`, `@Valid UpdateRoomRequest` | `ApiResponse<RoomResponse>` → `RoomService.updateRoom` |
| 75 | `DELETE` | `/room/{id}` | auth / `ADMIN,MANAGER` | Path `id` | `ApiResponse<String>` → `RoomService.deleteRoom` |
| 76 | `POST` | `/seat` | auth / `ADMIN,MANAGER` | `@Valid CreateSeatRequest` (`roomId`, `seatCode`) | `ApiResponse<SeatResponse>` → `SeatService.createSeat` |
| 77 | `PUT` | `/seat/{id}` | auth / `ADMIN,MANAGER` | Path `id`, `UpdateSeatRequest` *(**THIẾU `@Valid`**)* | `ApiResponse<SeatResponse>` → `SeatService.updateSeat` |
| 78 | `DELETE` | `/seat/{id}` | auth / `ADMIN,MANAGER` | Path `id` | `ApiResponse<String>` → `SeatService.deleteSeat` |
| 79 | `PUT` | `/seat/room/{roomId}/layout` | auth / `ADMIN,MANAGER` | Path `roomId`, `UpdateSeatLayoutRequest` *(thiếu `@Valid`)* | `ApiResponse<List<SeatResponse>>` → `SeatService.updateSeatLayout` |
| 80 | `GET` | `/seat/{id}` | auth / — | Path `id` | `ApiResponse<SeatResponse>` → `SeatService.getSeatById` |
| 81 | `GET` | `/seat/room/{roomId}` | auth / — | Path `roomId` | `ApiResponse<List<SeatResponse>>` → `SeatService.getSeatsByRoom` |

#### 14. `ShowtimeController` (`/showtime` — 9), 15. `FoodController` (`/food` — 6) & 16. `PromotionController` (`/promotion` — 6)
| # | Method | Path | Security (`HTTP` / `@PreAuthorize`) | Input & Validation | Response & Service |
| --: | --- | --- | --- | --- | --- |
| 82 | `GET` | `/showtime` | `permitAll` / — | — | `ApiResponse<List<ShowtimeResponse>>` → `ShowtimeService.getAll` |
| 83 | `GET` | `/showtime/today` | `permitAll` / **`ADMIN,STAFF`** | — | `ApiResponse<List<ShowtimeResponse>>` → `ShowtimeService.getToday` |
| 84 | `POST` | `/showtime` | auth / `ADMIN,MANAGER` | `@Valid CreateShowtimeRequest` (`ticketPrice >= 1`, `start/end @Future`, `screeningFormat`) | `ApiResponse<ShowtimeResponse>` → `ShowtimeService.createShowtime` |
| 85 | `PUT` | `/showtime/{id}` | auth / `ADMIN,MANAGER` | Path `id`, `@Valid UpdateShowtimeRequest` | `ApiResponse<ShowtimeResponse>` → `ShowtimeService.update` |
| 86 | `DELETE` | `/showtime/{id}` | auth / `ADMIN` | Path `id` | `ApiResponse<String>` → `ShowtimeService.delete` |
| 87 | `GET` | `/showtime/{id}` | `permitAll` / — | Path `id` | `ApiResponse<ShowtimeResponse>` → `ShowtimeService.getById` |
| 88 | `GET` | `/showtime/room/{roomId}` | `permitAll` / **`ADMIN,MANAGER`** | Path `roomId` | `ApiResponse<List<ShowtimeResponse>>` → `ShowtimeService.getByRoom` |
| 89 | `GET` | `/showtime/movie/{movieId}` | `permitAll` / — | Path `movieId` | `ApiResponse<List<ShowtimeResponse>>` → `ShowtimeService.getByMovie` |
| 90 | `GET` | `/showtime/branch/{branchId}` | `permitAll` / — | Path `branchId`, Query `date` (ISO opt) | `ApiResponse<List<Map<String,Object>>>` → `ShowtimeService.getByBranch` |
| 91 | `POST` | `/food` | auth / `ADMIN,MANAGER` | `@Valid CreateFoodRequest` (`name`, `price > 0`, `stock >= 0`) | `ApiResponse<FoodResponse>` → `FoodService.createFood` |
| 92 | `GET` | `/food` | `permitAll` / — | — | `ApiResponse<List<FoodResponse>>` → `FoodService.getAvailableFoods` |
| 93 | `GET` | `/food/all` | `permitAll` / **`ADMIN,MANAGER`** | — | `ApiResponse<List<FoodResponse>>` → `FoodService.getAllFoods` |
| 94 | `GET` | `/food/{id}` | `permitAll` / — | Path `id` | `ApiResponse<FoodResponse>` → `FoodService.getFoodById` |
| 95 | `PUT` | `/food/{id}` | auth / `ADMIN,MANAGER` | Path `id`, `@Valid UpdateFoodRequest` (`unlimitedStock`) | `ApiResponse<FoodResponse>` → `FoodService.updateFood` |
| 96 | `DELETE` | `/food/{id}` | auth / `ADMIN,MANAGER` | Path `id` | `ApiResponse<String>` (soft-disable) → `FoodService.deleteFood` |
| 97 | `POST` | `/promotion` | auth / `ADMIN,MANAGER` | `@Valid CreatePromotionRequest` (`code`, `discountPercent 1..100`, `start/endDate`) | `ApiResponse<PromotionResponse>` → `PromotionService.createPromotion` |
| 98 | `GET` | `/promotion` | auth / `ADMIN,MANAGER` | — | `ApiResponse<List<PromotionResponse>>` → `PromotionService.getAllPromotions` |
| 99 | `GET` | `/promotion/available` | auth / `isAuthenticated()` | — | `ApiResponse<List<PromotionResponse>>` → `PromotionService.getAvailablePromotions` |
| 100 | `PUT` | `/promotion/{id}` | auth / `ADMIN,MANAGER` | Path `id`, `@Valid CreatePromotionRequest` | `ApiResponse<PromotionResponse>` → `PromotionService.updatePromotion` |
| 101 | `DELETE` | `/promotion/{id}` | auth / `ADMIN,MANAGER` | Path `id` | `ApiResponse<String>` (soft-disable) → `PromotionService.deletePromotion` |
| 102 | `POST` | `/promotion/validate` | auth / `isAuthenticated()` | Body `Map{code, orderAmount, branchId}` *(không `@Valid`)* | `ApiResponse<Map<String,Object>>` → `PromotionService.validatePromotion` |

#### 17–24. Các Controller Quản trị, Báo cáo, Xuất XLSX, Thông báo, Cấu hình & Bảo trì (12 endpoints)
| # | Controller | Method | Path | Security | Input / Response / Service |
| --: | --- | --- | --- | --- | --- |
| 103 | `AdminAnalyticsController` | `GET` | `/admin/analytics/dashboard` | `ADMIN,MANAGER` | Query `from`, `to` → `AdminAnalyticsResponse` (`AdminAnalyticsService.getDashboard`) |
| 104 | `RevenueReportController` | `GET` | `/admin/reports/revenue` | `ADMIN,MANAGER` | Query `from,to,branchId,movieId,staffId,paymentMethod` → `RevenueReportResponse` |
| 105 | `OperationsReportController` | `GET` | `/admin/operations/daily-report` | `ADMIN,MANAGER` | Query `date`, `branchId` → `OperationsReportResponse` |
| 106 | `ReportExportController` | `GET` | `/admin/reports/export/revenue.xlsx` | `ADMIN,MANAGER` | Query giống `/revenue` → Binary `.xlsx` (`revenue-report.xlsx`, max 200 rows) |
| 107 | `ReportExportController` | `GET` | `/admin/reports/export/operations.xlsx` | `ADMIN,MANAGER` | Query `date`, `branchId` → Binary `.xlsx` (`operations-report.xlsx`, 5 KPIs) |
| 108 | `AuditLogController` | `GET` | `/admin/audit-logs` | `ADMIN,MANAGER` | — → Top 100 `AuditLogResponse` (`AuditLogService.getRecentLogs`) |
| 109 | `NotificationController` | `GET` | `/notifications` | `isAuthenticated()` | — → Tối đa 100 `NotificationResponse` (`NotificationService.getMyNotifications`) |
| 110 | `NotificationController` | `GET` | `/notifications/unread-count` | `isAuthenticated()` | — → `ApiResponse<Long>` (`NotificationService.countUnread`) |
| 111 | `NotificationController` | `POST` | `/notifications/{id}/read` | `isAuthenticated()` | Path `id` → `NotificationResponse` (`NotificationService.markRead`) |
| 112 | `SystemSettingController` | `GET` | `/admin/settings` | `ADMIN` | — → `List<SystemSettingResponse>` (`SystemSettingService.getAllSettings`) |
| 113 | `SystemSettingController` | `PUT` | `/admin/settings/{settingKey}` | `ADMIN` | Path `settingKey`, `@Valid UpdateSystemSettingRequest` → `SystemSettingResponse` |
| 114 | `CleanupController` | `DELETE` | `/v1/cleanup/database` | `ADMIN` + `dev & !prod` + `cleanup-enabled=true` | Truncate 16 bảng + re-seed `DataSeedService` → `ApiResponse<String>` |

### 6.3 Hợp đồng JSON Chuẩn các DTO Trọng tâm & 10 MapStruct Mappers

**Cấu trúc `BookingResponse` (38 trường — phẳng hóa 14 trường `Payment` theo ADR-0003):**
```json
{
  "bookingId": 42,
  "bookingCode": "BK-20261208-7K9M2P4Q",
  "userId": 4,
  "username": "user",
  "showtimeId": 101,
  "totalAmount": 350000.00,
  "status": "COMPLETED",
  "promotionCode": "VIP20",
  "discountAmount": 70000.00,
  "expiresAt": "2026-12-08T19:06:00",
  "createdAt": "2026-12-08T19:00:00",
  "updatedAt": "2026-12-08T19:02:15",
  "seatCodes": ["C5", "C6"],
  "paymentMethod": "VNPAY",
  "paymentStatus": "PAID",
  "providerTxnId": "14567890",
  "paidAt": "2026-12-08T19:02:15",
  "refundDeadline": "2026-12-09T19:02:15",
  "paymentCreatedAt": "2026-12-08T19:00:10",
  "movieName": "Dune: Part Two",
  "movieThumbnailUrl": "/movie/media/...",
  "roomName": "Phòng 02 - IMAX",
  "branchId": 1,
  "branchName": "MoviePTIT Quận 1",
  "showtimeStart": "2026-12-08T20:30:00",
  "showtimeEnd": "2026-12-08T23:16:00",
  "tickets": [{ "id": 801, "price": 90000, "ticketStatus": "BOOKED", "displayStatus": "BOOKED", "showtimeId": 101, "seatId": 25, "seatCode": "C5", "rowLabel": "C", "seatNumber": 5, "qrCode": "CINEMAHUB|BOOKING=...|TICKET=801|SEAT=C5", "checkedInAt": null, "checkedInBy": null, "checkedInByName": null }],
  "foods": [{ "foodId": 1, "foodName": "Combo Đôi", "quantity": 2, "unitPrice": 75000, "subtotal": 150000 }],
  "refundReason": null, "refundProcessNote": null, "refundProcessedById": null, "refundProcessedByUsername": null,
  "refundProcessedAt": null, "refundedAt": null, "refundAmount": 0.00, "refundGatewayStatus": null, "refundGatewayMessage": null,
  "staffUserId": null, "staffUsername": null
}
```

**Tóm tắt cấu trúc 4 DTO Báo cáo/Vận hành & 10 MapStruct Mappers:**
- **`AdminAnalyticsResponse`**: `{ fromDate, toDate, summary: { revenue, ticketRevenue, foodRevenue, paidBookings, ticketsSold, totalCapacity, occupancyRate, averageOrderValue }, revenueTrend: [{ date, label, revenue, bookings, tickets }], topMovies: [{ movieId, movieName, revenue, ticketsSold, showtimes, capacity, occupancyRate }], foodSales: [{ foodId, foodName, quantity, revenue }], occupancyByBranch: [{ branchId, branchName, ticketsSold, capacity, occupancyRate }], recentBookings }`.
- **`RevenueReportResponse`**: `{ fromDate, toDate, summary: { revenue, ticketRevenue, foodRevenue, bookings, ticketsSold, averageOrderValue }, rows (<=200), branchBreakdown (<=20), movieBreakdown (<=20), staffBreakdown (<=20), paymentBreakdown }`.
- **`OperationsReportResponse`**: `{ reportDate, branchId, branchName, summary: { revenue, ticketRevenue, foodRevenue, refundedAmount, completedBookings, pendingBookings, refundRequests, ticketsSold, showtimes, totalCapacity, occupancyRate }, paymentBreakdown, refundQueue (<=20), showtimeLoads }`.
- **`StaffDashboardResponse`**: `{ summary: { revenue, cashRevenue, cardRevenue, foodRevenue, paidBookings, pendingBookings, ticketsSold, checkedInTickets, refundRequests, cashCollected, cashSales, cashRefunded, cashRefunds, cashExpected }, upcomingShowtimes (<=6), recentBookings (<=6) }`.
- **10 MapStruct Mappers (`componentModel="spring"`)**: `BookingMapper` (phẳng hóa 14 trường `payment.*`, ignore `refundDeadline`), `TicketMapper` (ignore `bookingId`, copy `ticketStatus→displayStatus`), `ShowtimeMapper` (ignore `availableSeats/totalSeats`, `roomTechnology` dạng `String`), `MovieMapper` (ignore `averageRating/ratingCount`), `UserMapper` (`updateProfile` allowlist + `@Named("emptyToNull")`, **`updateUser` thiếu `IGNORE` null**), `BranchMapper`, `RoomMapper`, `SeatMapper`, `DirectorMapper`, `GenreMapper`.

### 6.4 Đặc tả Kênh Realtime WebSocket / STOMP

- **Endpoint**: `/api/ws` (SockJS, allowed origins = `app.cors.allowed-origins`).
- **Broker**: simple in-memory broker `/topic`; application prefix `/app`.
- **Guard**: `StompInboundGuard` từ chối mọi `SimpMessageType.MESSAGE` từ client (`"Client chỉ được đăng ký nhận sự kiện"`).
- **Topic & Event**: `/topic/showtime/{showtimeId}/seats` → `SeatStatusEvent { "seatId": 25, "status": "HOLDING" | "BOOKED" | "AVAILABLE" }` — chỉ phát trong `TransactionSynchronization.afterCommit()`.

### 6.5 Danh mục Đầy đủ Toàn bộ 65 Mã lỗi (`ErrorCode.java`) & `GlobalExceptionHandler`

*Lưu ý: trong `ErrorCode.java`, trường `code` luôn trùng với `status.value()` (chưa tách sub-code nghiệp vụ riêng), và toàn bộ mã `*_NOT_FOUND` đang trả HTTP `400`.*

| # | Enum `ErrorCode` | HTTP | Message chính xác | # | Enum `ErrorCode` | HTTP | Message chính xác |
| --: | --- | :---: | --- | --: | --- | :---: | --- |
| 1 | `INTERNAL_ERROR` | 500 | `Unexpected error occurred` | 34 | `BOOKING_PENDING_LIMIT` | 400 | `You have too many bookings awaiting payment...` |
| 2 | `UNAUTHORIZED` | 401 | `Unauthorized` | 35 | `MAX_TICKET_PER_TRANSACTION` | 400 | `Cannot book more than 8 tickets in a single transaction` |
| 3 | `LOGIN_FAILED` | 401 | `Username or password incorrect` | 36 | `TICKET_NOT_FOUND` | 400 | `Ticket does not exist` |
| 4 | `ACCESS_DENIED` | 403 | `Access denied` | 37 | `TICKET_ALREADY_EXISTS` | 400 | `Ticket already exists for this showtime and seat` |
| 5 | `TOKEN_INVALID` | 401 | `Invalid JWT token` | 38 | `TICKET_NOT_AVAILABLE` | 400 | `One or more selected tickets are not available` |
| 6 | `TOKEN_SIGNING_FAILED` | 500 | `Failed to sign JWT token` | 39 | `INVALID_TICKET_CHECKIN` | 400 | `Ticket is not valid for check-in` |
| 7 | `OTP_INVALID` | 400 | `Invalid OTP` | 40 | `TICKET_WRONG_BRANCH` | 403 | `Vé không thuộc chi nhánh này` |
| 8 | `OTP_RATE_LIMIT` | 429 | `Too many OTP requests. Please try again later` | 41 | `CHECKIN_TOO_EARLY` | 400 | `Chưa tới giờ soát vé... (60 phút trước giờ chiếu)` |
| 9 | `PASSWORD_INCORRECT` | 400 | `Password incorrect` | 42 | `CHECKIN_SHOWTIME_ENDED` | 400 | `Suất chiếu đã kết thúc, vé không còn dùng để vào phòng` |
| 10 | `OAUTH2_EMAIL_MISSING` | 400 | `Google account does not provide an email` | 43 | `CHECKIN_CODE_NOT_ACCEPTED` | 400 | `Không soát vé bằng số vé. Hãy quét mã QR hoặc nhập mã đơn (BK-...)` |
| 11 | `OAUTH2_EMAIL_NOT_VERIFIED` | 401 | `Google email is not verified` | 44 | `CHECKIN_SHOWTIME_CANCELLED` | 400 | `Suất chiếu đã bị hủy, không thể soát vé` |
| 12 | `USER_EXISTED` | 400 | `User already exists` | 45 | `INVALID_QR_IMAGE` | 400 | `Invalid QR code image file` |
| 13 | `USER_NOT_FOUND` | 400 | `Email không tồn tại trong hệ thống` | 46 | `QR_CODE_NOT_FOUND` | 400 | `QR code not found in image` |
| 14 | `VALIDATION_ERROR` | 400 | `Request validation failed` | 47 | `PAYMENT_NOT_FOUND` | 400 | `Payment does not exist` |
| 15 | `MISSING_REQUEST_HEADER` | 400 | `Required request header is missing` | 48 | `INVALID_PAYMENT_STATUS` | 400 | `Invalid payment status for this operation` |
| 16 | `BRANCH_NOT_FOUND` | 400 | `Branch does not exist` | 49 | `PROMOTION_NOT_FOUND` | 400 | `Promotion code does not exist` |
| 17 | `ROOM_NOT_FOUND` | 400 | `Room does not exist` | 50 | `PROMOTION_EXPIRED` | 400 | `Promotion code has expired or is inactive` |
| 18 | `ROOM_NOT_AVAILABLE` | 400 | `Room is not available for scheduling` | 51 | `PROMOTION_USAGE_LIMIT` | 400 | `Promotion code has reached its usage limit` |
| 19 | `ROOM_HAS_SHOWTIMES` | 400 | `Cannot change room structure because it has scheduled showtimes` | 52 | `PROMOTION_TIER_NOT_MET` | 400 | `Your membership tier does not meet the requirement` |
| 20 | `SEAT_NOT_FOUND` | 400 | `Seat does not exist` | 53 | `PROMOTION_MIN_ORDER` | 400 | `Order amount does not meet minimum requirement...` |
| 21 | `SEAT_DUPLICATE` | 400 | `SeatCode duplicate` | 54 | `BOOKING_CANNOT_REFUND` | 400 | `This booking cannot be refunded` |
| 22 | `MOVIE_NOT_FOUND` | 400 | `Movie does not exist` | 55 | `BOOKING_ALREADY_REFUNDED` | 400 | `This booking has already been refunded` |
| 23 | `GENRE_NOT_FOUND` | 400 | `Genre does not exist` | 56 | `REFUND_WINDOW_EXPIRED` | 400 | `Refund request window has expired (24 hours after payment)` |
| 24 | `DIRECTOR_NOT_FOUND` | 400 | `Director does not exist` | 57 | `REFUND_REASON_REQUIRED` | 400 | `Cần nhập lý do khi gửi yêu cầu hoàn tiền thay khách` |
| 25 | `FOOD_NOT_FOUND` | 400 | `Food does not exist` | 58 | `CUSTOMER_PHONE_INVALID` | 400 | `Số điện thoại khách phải gồm 10 chữ số và bắt đầu bằng 0` |
| 26 | `FOOD_OUT_OF_STOCK` | 400 | `One or more food items are out of stock` | 59 | `CUSTOMER_EMAIL_INVALID` | 400 | `Email khách không hợp lệ` |
| 27 | `SHOWTIME_NOT_FOUND` | 400 | `Showtime does not exist` | 60 | `CUSTOMER_CONTACT_CONFLICT` | 409 | `Số điện thoại và email thuộc hai tài khoản khác nhau` |
| 28 | `SHOWTIME_CANCELLED` | 400 | `Suất chiếu đã bị hủy nên đơn không thể thanh toán` | 61 | `CUSTOMER_NOT_ELIGIBLE` | 400 | `Thông tin liên hệ thuộc tài khoản không thể nhận vé...` |
| 29 | `SHOWTIME_PRICE_LOCKED` | 400 | `Không thể đổi giá suất chiếu đã có ghế đang giữ hoặc vé đã bán` | 62 | `CUSTOMER_CONFIRMATION_REQUIRED` | 409 | `Thông tin liên hệ trùng tài khoản khách. Kiểm tra và xác nhận...` |
| 30 | `SHOWTIME_TIME_OVERLAP` | 400 | `Showtime time overlaps with an existing schedule` | 63 | `DATA_INTEGRITY_VIOLATION` | 400 | `Database constraint violated` |
| 31 | `SHOWTIME_HAS_BOOKINGS` | 400 | `Suất chiếu đã có đơn đặt vé nên không xóa được...` | 64 | `RESOURCE_IN_USE` | 409 | `This record is still used by other data... Deactivate it instead` |
| 32 | `BOOKING_NOT_FOUND` | 400 | `Booking does not exist` | 65 | `DUPLICATE_VALUE` | 409 | `A record with the same unique value already exists` |
| 33 | `BOOKING_CANNOT_CANCEL` | 400 | `Only pending bookings can be cancelled` | | | | |


---

## 7. 8 Luồng Kỹ thuật Cốt lõi (Sequence Diagrams & Edge-Case Analysis)

### 7.1 Luồng 1 — Đặt vé Online, Giữ ghế 2 tầng & Rollback Bù trừ

```mermaid
sequenceDiagram
    autonumber
    participant SPA as Web SPA
    participant BCS as BookingCheckoutService (@Transactional)
    participant DB as MySQL 8 (InnoDB)
    participant Redis as Redis
    participant STOMP as STOMP Broker

    SPA->>BCS: POST /api/booking {showtimeId, seatIds, foods, promotionCode}
    BCS->>DB: Check bookable (OPEN, movie.isPublic, room/branch ACTIVE, start > now) + pendingCount < maxPendingPerUser
    BCS->>DB: SELECT tickets WHERE showtime_id=? AND seat_id IN (...) ORDER BY id FOR UPDATE
    alt Count != uniqueSeatIds.size hoặc có vé != AVAILABLE
        BCS-->>SPA: 400 TICKET_NOT_FOUND / TICKET_NOT_AVAILABLE (Rollback)
    end
    opt Có đặt bắp nước
        BCS->>DB: FoodStockService.reserve() -> Lock foods (PESSIMISTIC_WRITE), trừ stock, notifyLowStock nếu chạm ngưỡng
    end
    BCS->>BCS: BookingPricingService.price() (ticketTotal + foodTotal - promoDiscount)
    opt Có promotionCode
        BCS->>DB: Atomic UPDATE promotions SET used_count=used_count+1 WHERE used < limit (0 rows -> 400)
    end
    BCS->>Redis: Loop SET seat_hold:{showtimeId}:{seatId} = bookingCode NX EX holdMinutes
    alt Chiếm khóa Redis thất bại giữa chừng
        BCS->>Redis: Lua CAS-DEL các khóa đã lấy ở vòng lặp trước
        BCS-->>SPA: 400 TICKET_NOT_AVAILABLE (Rollback DB)
    end
    BCS->>DB: INSERT bookings(PENDING) + payments(PENDING) + booking_foods; UPDATE tickets(HOLDING)
    BCS->>BCS: Register TransactionSynchronization (afterCompletion!=COMMITTED -> Lua DEL; afterCommit -> STOMP)
    BCS->>DB: COMMIT
    BCS->>STOMP: SEND /topic/showtime/{showtimeId}/seats {seatId, status: "HOLDING"}
    BCS-->>SPA: 200 ApiResponse<BookingResponse>
```

- **Edge cases đã xử lý**:
  - Sinh mã đơn `BK-YYYYMMDD-XXXXXXXX` (8 ký tự Crockford base32 bằng `SecureRandom`) thử tối đa `5` lần kiểm tra `existsByBookingCode`.
  - Lỗi DB lúc commit (VD: timeout/constraint) tự kích hoạt `afterCompletion(STATUS_ROLLED_BACK)` để thu hồi toàn bộ khóa Redis đã chiếm bằng Lua CAS-Delete.

### 7.2 Luồng 2 — Bán vé tại Quầy (POS) & Xác nhận Khách hàng Che PII

```mermaid
sequenceDiagram
    autonumber
    participant POS as Staff POS UI
    participant SCS as StaffCustomerService
    participant BCS as BookingCheckoutService (@Transactional)
    participant DB as MySQL 8
    participant Redis as Redis
    participant Post as After-Commit (STOMP + Event)

    opt Nhân viên tra cứu khách trước khi bán
        POS->>SCS: GET /api/staff/customers/lookup?phone=0901234567
        SCS->>DB: findByPhoneNumber / findByEmail (chuẩn hóa +84/84 -> 0)
        SCS-->>POS: 200 {matched, customerId, maskedName, maskedEmail, maskedPhone, guestAccount}
    end

    POS->>BCS: POST /api/booking/staff {showtimeId, seatIds, customer*, confirmedCustomerId, paymentMethod}
    BCS->>BCS: requireCanCreateAtCounter (ADMIN hoặc STAFF cùng CN; MANAGER bị 403) + grace 15 phút sau startTime
    BCS->>DB: findSeatsForUpdate ORDER BY id + check Redis seat_hold:* (chặn đè ghế online đang giữ)
    BCS->>SCS: getOrCreateStaffCustomer(req)
    alt Email và Phone thuộc 2 user khác nhau
        SCS-->>POS: 409 CUSTOMER_CONTACT_CONFLICT
    else Khớp user cũ nhưng confirmedCustomerId không khớp
        SCS-->>POS: 409 CUSTOMER_CONFIRMATION_REQUIRED
    else Không khớp user nào
        SCS->>DB: Tạo guest_* (USER, ACTIVE, mật khẩu UUID BCrypt)
    end
    BCS->>DB: Trừ tồn đồ ăn + tính giá + giữ lượt KM + ghi Audit(STAFF_BOOKING_CREATED)
    alt paymentMethod == null hoặc CASH
        BCS->>DB: Booking=COMPLETED, Payment=PAID(CASH), Tickets=BOOKED+QR, COMMIT
        BCS->>Post: STOMP "BOOKED" + BookingPaidEvent (Membership + Email QR)
    else paymentMethod == VNPAY / CARD
        BCS->>Redis: SET NX seat_hold:* EX holdMinutes
        BCS->>DB: Booking=PENDING, Payment=PENDING, Tickets=HOLDING, COMMIT
        BCS->>Post: STOMP "HOLDING"
    end
    BCS-->>POS: 200 ApiResponse<BookingResponse>
```

### 7.3 Luồng 3 — Thanh toán VNPay (Create URL · Return · IPN · Late Payment)

```mermaid
sequenceDiagram
    autonumber
    participant SPA as Web SPA
    participant VP as VnpayService / VnpayCallbackService
    participant DB as MySQL 8
    participant Redis as Redis
    participant VNP as VNPay Gateway
    participant Post as After-Commit Listeners & STOMP

    SPA->>VP: POST /api/v1/vnpay/payment-url {bookingId}
    VP->>DB: findByTxnRef(FOR UPDATE) -> check owner/seller/ADMIN, !showtimeCancelled, PENDING & expiresAt>now
    VP->>DB: Set paymentMethod=VNPAY, khởi tạo paymentCreatedAt=now (nếu null) -> COMMIT
    VP-->>SPA: 200 {paymentUrl (vnp_ExpireDate=booking.expiresAt, ký HMAC-SHA512)}
    SPA->>VNP: Khách thanh toán trên cổng VNPay

    par Server-to-Server IPN
        VNP->>VP: GET /api/v1/vnpay/ipn?vnp_*
    and Browser Return Redirect
        VNP-->>SPA: Redirect /payment/vnpay-return?vnp_*
        SPA->>VP: GET /api/v1/vnpay/return?vnp_*
    end

    VP->>VP: Verify HMAC-SHA512 (sai -> ghi PaymentEvent(valid=false, outcome=97) -> RspCode 97)
    VP->>DB: findByTxnRef(FOR UPDATE) -> thiếu đơn (01) -> sai amount*100 (04)
    alt paymentStatus == PAID (Idempotent)
        VP->>DB: Ghi PaymentEvent(outcome=02)
        VP-->>VNP: {RspCode:"02", Message:"Order already confirmed"}
    else 00/00 & PENDING & toàn bộ ghế còn HOLDING & suất !CANCELLED
        VP->>DB: Booking=COMPLETED, Payment=PAID+providerTxnId+paidAt, Tickets=BOOKED+QR, PaymentEvent(00), COMMIT
        VP->>Post: Lua DEL Redis + STOMP "BOOKED" + BookingPaidEvent
        VP-->>VNP: {RspCode:"00", Message:"Confirm Success"}
    else 00/00 TRỄ (ghế đã trả hoặc suất đã CANCELLED)
        VP->>DB: Nếu PENDING thì releaseUnpaid(); Payment=PAID, Booking=REFUND_REQUESTED, spendingRecorded=false, Notify Manager, PaymentEvent(00), COMMIT
        VP-->>VNP: {RspCode:"00", Message:"Confirm Success"}
    else Lỗi (non-00) & còn PENDING+seatsHeld
        VP->>DB: Booking=CANCELLED, Payment=CANCELLED, releaseUnpaid(), PaymentEvent(00), COMMIT
        VP->>Post: Lua DEL Redis + STOMP "AVAILABLE"
        VP-->>VNP: {RspCode:"00", Message:"Confirm Success"}
    end
```

### 7.4 Luồng 4 — Hoàn tiền 2 Pha qua VNPay (Out-of-Transaction + 60s Claim Lease)

```mermaid
sequenceDiagram
    autonumber
    participant Ops as Admin / Manager
    participant Ref as BookingRefundService (NOT_SUPPORTED)
    participant DB as MySQL (TransactionTemplate REQUIRES_NEW)
    participant GW as VnpayRefundGateway (RestTemplate)
    participant VNP as VNPay Merchant API

    Ops->>Ref: POST /api/booking/{id}/refund-decision {approved, note}
    rect rgb(244, 250, 240)
        Note over Ref,DB: Phase 1 — Tx1 (REQUIRES_NEW)
        Ref->>DB: entityManager.clear() + findByIdForUpdate(id) + check requireCanRefund & RefundPolicy
        alt approved == false (Từ chối)
            Ref->>DB: Chặn nếu gateway PROCESSING/UNKNOWN -> status=COMPLETED, refundAmount=0, Audit(REFUND_REJECTED), COMMIT
            Ref-->>Ops: 200 BookingResponse (COMPLETED)
        else Thanh toán CASH
            Ref->>DB: Complete ngay (REFUNDED, releaseSeats, Lock User trừ totalSpending, Audit(REFUND_APPROVED)), COMMIT
            Ref-->>Ops: 200 BookingResponse (REFUNDED)
        else VNPAY & đang PROCESSING < 60s (Claim Lease)
            Ref-->>Ops: 200 BookingResponse (chưa gọi cổng, trả trạng thái hiện tại)
        else VNPAY (SUBMIT mới hoặc QUERY lại khi UNKNOWN / PROCESSING >= 60s)
            Ref->>DB: Ghi refundRequestId (UUID 32 hex), status=PROCESSING, refundRequestedAt=now, COMMIT Tx1
        end
    end

    rect rgb(255, 248, 240)
        Note over Ref,VNP: Network I/O — NGOÀI mọi DB Transaction (5s connect / 15s read)
        Ref->>GW: refund(Order) hoặc query(Order)
        GW->>VNP: POST vnpay.api-url (JSON + HMAC-SHA512 pipe-delimited)
        VNP-->>GW: JSON Response
        GW->>GW: Verify constant-time MessageDigest.isEqual + tmnCode + txnRef + command + responseId + amount
    end

    rect rgb(240, 246, 255)
        Note over Ref,DB: Phase 2 — Tx2 (REQUIRES_NEW)
        Ref->>DB: entityManager.clear() + findByIdForUpdate(id) + Append PaymentEvent (REFUND_SUBMIT/QUERY)
        alt SUCCEEDED & refundRequestId còn khớp
            Ref->>DB: Re-check !checkedIn -> REFUNDED, releaseSeats (giữ food/promo), Lock User trừ spending, Audit(REFUND_APPROVED), COMMIT Tx2
            Ref->>Ref: After-Commit STOMP "AVAILABLE"
        else FAILED hoặc UNKNOWN
            Ref->>DB: Ghi refundGatewayStatus/Code/Message (giữ REFUND_REQUESTED), COMMIT Tx2
        end
    end
    Ref-->>Ops: 200 BookingResponse
```

### 7.5 Luồng 5 — Soát vé Check-in QR (Text · Image ZXing · Mã đơn)

1. **Giải mã đầu vào**:
   - `POST /api/ticket/check-in/qr-image`: `QRCodeReaderService` kiểm tra `Content-Type` bắt đầu `image/`, đọc `BufferedImage` và giải mã bằng ZXing `MultiFormatReader` (`TRY_HARDER`, `ALSO_INVERTED`, `HybridBinarizer`) thử lần lượt ảnh gốc `1x` → phóng bicubic `2x` → `3x` (không thấy → `400 QR_CODE_NOT_FOUND`).
   - `POST /api/ticket/check-in`: từ chối chuỗi chỉ gồm chữ số (`^\d+$` → `400 CHECKIN_CODE_NOT_ACCEPTED`).
2. **Định vị vé**:
   - Nếu chuỗi chứa token `TICKET=<id>` (định dạng `CINEMAHUB|BOOKING=<code>|TICKET=<id>|SEAT=<seat>`): nạp vé theo `id` và đòi hỏi `code.equals(ticket.qrCode)` tuyệt đối → soát đúng **1 vé**.
   - Nếu không khớp QR: tra `bookingRepository.findByBookingCode(code)` → soát đồng loạt **toàn bộ vé** thuộc đơn.
3. **Kiểm tra điều kiện & Idempotency**:
   - Quyền chi nhánh (`ADMIN` toàn chuỗi; `STAFF`/`MANAGER` sai CN → `403 TICKET_WRONG_BRANCH`).
   - Trạng thái: `booking == COMPLETED`, `payment == PAID`, `ticket == BOOKED` (nếu sai → `400 INVALID_TICKET_CHECKIN`).
   - Cửa sổ soát vé (chỉ kiểm tra khi `ticket.checkedInAt == null`): suất `CANCELLED` → `CHECKIN_SHOWTIME_CANCELLED`; `now < startTime - 60m` → `CHECKIN_TOO_EARLY`; `now > endTime` → `CHECKIN_SHOWTIME_ENDED`.
   - Vé đã check-in trước đó: giữ nguyên `checkedInAt`/`checkedInBy`, trả `alreadyCheckedIn = true` (idempotent). Ghi `AuditAction.TICKET_CHECKED_IN`.

### 7.6 Luồng 6 — Xác thực, Xoay vòng Refresh Token, Google OAuth2 & OTP

```mermaid
sequenceDiagram
    autonumber
    participant Client as Web SPA
    participant Auth as AuthController / AuthService
    participant JWT as JwtService
    participant Redis as Redis
    participant DB as MySQL

    Client->>Auth: POST /api/auth/refresh {refreshToken}
    Auth->>JWT: verifyRefreshToken(refreshToken)
    JWT->>JWT: Pre-Redis 4-step gate (HS512, token_use="refresh", exp/iat/nbf, UserRole)
    JWT->>Redis: EVAL Lua CAS-DEL auth:refresh:active:{jti} ARGV=sub
    alt Return 0 (đã dùng / bị thu hồi / thua cuộc đua)
        Redis-->>JWT: 0
        JWT-->>Client: 401 TOKEN_INVALID
    else Return 1 (duy nhất 1 winner)
        Redis-->>JWT: 1
        Auth->>DB: findByUsername(sub) -> kiểm tra ACTIVE & !BLOCKED
        Auth->>JWT: Sinh cặp Access (30m) + Refresh (30d) với role/branchId mới nhất từ DB
        JWT->>Redis: SET auth:refresh:active:{newJti} = sub EX 30d
        Auth-->>Client: 200 {accessToken, refreshToken}
    end
```

- **Google OAuth2**: `OAuth2LoginSuccessHandler` gọi `AuthService.loginWithGoogle(OAuth2User)` (tìm theo `email`; nếu có cập nhật `fullName` trống, nếu chưa có tạo tài khoản mới `USER`/`ACTIVE` với mật khẩu UUID BCrypt và username chuẩn hóa thêm hậu tố `_1, _2` khi trùng), kiểm tra không bị khóa, rồi redirect 302 kèm `#accessToken=...&refreshToken=...`.
- **Quên mật khẩu OTP**: `forgotPassword(email)` → kiểm tra `existsByEmail` → `OTPService.generateOTP` (tăng `otp:limit:{email}` TTL 1 phút, chặn `> 5` → `429 OTP_RATE_LIMIT`; lưu 6 chữ số `SecureRandom` vào `otp:code:{email}` TTL 5 phút) → gửi email SMTP. `resetPassword` → khớp `otp` → đổi mật khẩu BCrypt → xóa `otp:code:{email}`.

### 7.7 Luồng 7 — Sự kiện Hậu Commit (`BookingPaidEvent`)

Phát ngay trước khi commit trong `BookingCheckoutService` (POS `CASH`) và `VnpayCallbackService` (VNPay `00/00`):
1. **`MembershipUpdateListener`** (`@TransactionalEventListener(AFTER_COMMIT)` + `REQUIRES_NEW`): kiểm tra `booking.spendingRecorded == null` → đặt `true`, chốt `promotionUsageReserved = false`, khóa `users.findByIdForUpdate`, cộng `totalAmount` vào `totalSpending`, cập nhật `MembershipTier`.
2. **`BookingTicketEmailListener`** (`@TransactionalEventListener(AFTER_COMMIT)` + `REQUIRES_NEW(readOnly=true)`): tải lại booking kèm vé sắp theo `seatCode`, dùng ZXing sinh ảnh QR PNG `240×240` cho từng vé nhúng nội tuyến (`Content-ID: ticketQr0`, `ticketQr1`, ...), gửi MIME HTML UTF-8 qua Gmail SMTP. *(Chú ý: chưa bật `@Async`, chạy đồng bộ trên HTTP thread — xem `REL-02`.)*

### 7.8 Luồng 8 — 4 Scheduled Jobs & Vòng đời Seed Dữ liệu Demo

| Job | Schedule | Ranh giới Transaction | Hành vi chi tiết |
| --- | --- | --- | --- |
| `BookingCleanupJob.releaseExpiredBookings` | `fixedRate = 120_000` (2 phút) | Outer non-tx; mỗi đơn 1 `TransactionTemplate(REQUIRES_NEW)` + `findByIdForUpdate` | Tìm đơn `PENDING` quá `expiresAt`, re-verify `PENDING/PENDING`, chuyển `CANCELLED` và gọi `releaseUnpaid()`. Lỗi từng đơn được catch riêng. |
| `ShowtimeService.autoCloseExpiredShowtimes` | `fixedRate = 300_000` (5 phút) | `@Transactional` | Chuyển các suất `OPEN` có `endTime < now(clock)` sang `CLOSED`. |
| `DataConsistencyJob.syncMovieStatuses` | `initialDelay = 60_000`, `fixedDelay = 3_600_000` | `@Transactional` | Chuyển 1 chiều `UPCOMING→NOW_SHOWING` và `→ENDED` theo `LocalDate.now(clock)`. |
| `DataConsistencyJob.reconcileSpending` | `cron = "0 0 3 * * *"`, zone `Asia/Ho_Chi_Minh` | `@Transactional(readOnly=true)` | Chỉ đọc & cảnh báo `WARN` (tối đa 10 mẫu lệch) khi `users.total_spending` hoặc `membership_tier` lệch tổng đơn đã ghi nhận. |

- **Demo Seeders** (chỉ kích hoạt khi `@Profile("dev & !prod")` **VÀ** `app.demo.seed-enabled=true`): `ApplicationInitConfig` (`ApplicationRunner`, không `@Order` → `LOWEST_PRECEDENCE`) gọi `DataSeedService.seedInitialData()` (5 users, 6 foods, 10 genres, 9 directors, 9 movies, 4 branches, 12 rooms, 600 seats, suất chiếu 4 ngày); `DataSeeder` (`CommandLineRunner`, `@Order(2)`) dọn dữ liệu >30 ngày và seed suất/đơn/hoàn tiền quá khứ. *(Cảnh báo đảo thứ tự khởi động — xem `OPS-01`.)*

---

## 8. Đặc tả Tích hợp Hệ thống Bên ngoài & Giao thức Dây (Wire Contracts)

### 8.1 Đặc tả Giao thức Dây VNPay API v2.1.0

#### A. Tạo URL Thanh toán (`vnp_Command = pay`)
- **Tham số gửi đi** (sắp xếp key theo thứ tự alphabet, bỏ giá trị rỗng, `hashData` encode US-ASCII phần value, `query` encode cả key và value, ký `HMAC-SHA512(secretKey, hashData)`):
  `vnp_Version="2.1.0"`, `vnp_Command="pay"`, `vnp_TmnCode`, `vnp_Amount` (`amount × 100` số nguyên không thập phân), `vnp_CurrCode="VND"`, `vnp_BankCode` (tùy chọn), `vnp_TxnRef` (`String.valueOf(booking.id)`), `vnp_OrderInfo` (mặc định `"Thanh toán đơn hàng:" + txnRef`), `vnp_OrderType` (`"other"`), `vnp_Locale` (`"vn"`), `vnp_ReturnUrl`, `vnp_IpAddr`, `vnp_CreateDate` (`paymentCreatedAt`, định dạng `yyyyMMddHHmmss`), `vnp_ExpireDate` (`booking.expiresAt`).

#### B. Merchant API JSON (`vnp_Command = querydr` & `refund`) — Ký nối dấu `|` (Pipe-Delimited)
- **`querydr` Request (9 trường nối `|`)**:
  `vnp_RequestId|vnp_Version|vnp_Command|vnp_TmnCode|vnp_TxnRef|vnp_TransactionDate|vnp_CreateDate|vnp_IpAddr|vnp_OrderInfo`
- **`refund` Request (13 trường nối `|`, `vnp_TransactionType = "02"` hoàn toàn phần)**:
  `vnp_RequestId|vnp_Version|vnp_Command|vnp_TmnCode|vnp_TransactionType|vnp_TxnRef|vnp_Amount|vnp_TransactionNo|vnp_TransactionDate|vnp_CreateBy|vnp_CreateDate|vnp_IpAddr|vnp_OrderInfo`
- **Xác minh Chữ ký Phản hồi (`VnpayRefundGateway.send`, dùng constant-time `MessageDigest.isEqual` trên chuỗi 128 ký tự hex)**:
  - Phản hồi `refund` (13 trường nối `|`): `vnp_ResponseId|vnp_Command|vnp_ResponseCode|vnp_Message|vnp_TmnCode|vnp_TxnRef|vnp_Amount|vnp_BankCode|vnp_PayDate|vnp_TransactionNo|vnp_TransactionType|vnp_TransactionStatus|vnp_OrderInfo`.
  - Phản hồi `querydr` (15 trường nối `|`): 13 trường trên + `|vnp_PromotionCode|vnp_PromotionAmount`.
- **Bảng Ánh xạ Mã Phản hồi VNPay**:
  - **IPN `RspCode` trả về VNPay**: `00` (`Confirm Success`), `01` (`Order not Found`), `02` (`Order already confirmed` hoặc `Order is no longer payable`), `04` (`Invalid Amount`), `97` (`Invalid Checksum`).
  - **Tập `DEFINITE_REJECTIONS` của lệnh `refund`** (chuyển `FAILED`): `{"02", "03", "04", "08", "13", "91", "93", "95", "97"}` hoặc (`code == "00" && type == "02" && state == "09"`).
  - **Mã `vnp_ResponseCode` hiển thị ở Return URL (`14` mã)**: `00` (Thành công), `07` (Nghi ngờ gian lận), `09` (Chưa ĐK InternetBanking), `10` (Sai xác thực >3 lần), `11` (Hết hạn thanh toán), `12` (Thẻ bị khóa), `13` (Sai OTP), `24` (Khách hủy), `51` (Không đủ số dư), `65` (Vượt hạn mức ngày), `75` (Ngân hàng bảo trì), `79` (Sai mật khẩu thanh toán quá số lần), `99` (Lỗi khác).
  - **Mã `vnp_TransactionStatus` (`8` mã)**: `00` (Thành công), `01` (Chưa hoàn tất), `02` (Bị lỗi), `04` (Giao dịch đảo), `05` (Đang xử lý), `06` (Đã gửi hoàn sang Ngân hàng), `07` (Nghi ngờ gian lận), `09` (Hoàn trả bị từ chối).

### 8.2 Google OAuth2, Gmail SMTP, ZXing, OpenXML XLSX & Local Media

| Tích hợp | Đặc tả kỹ thuật chính xác |
| --- | --- |
| **Google OAuth2** | Spring Client registration `google`, scopes `openid, profile, email`. Callback `/api/login/oauth2/code/google` → `OAuth2LoginSuccessHandler` redirect 302 tới `${APP_OAUTH2_SUCCESS_URL}#accessToken=...&refreshToken=...`. |
| **Gmail SMTP + ZXing** | `smtp.gmail.com:587`, `auth=true`, `starttls.required=true`, 3 timeout đều `5000ms`. Email vé HTML dùng `MimeMessageHelper(multipart=true, UTF-8)`, nhúng `ByteArrayResource` PNG `240×240` cho mỗi vé qua CID `ticketQr{i}`; mọi trường động (tên phim, tên khách, chi nhánh) đều được HTML-escape. |
| **OpenXML XLSX (`XlsxExportService`)** | Tạo file `.xlsx` thuần bằng `ZipOutputStream` gồm đúng **5 mục XML**: `[Content_Types].xml`, `_rels/.rels`, `xl/workbook.xml`, `xl/_rels/workbook.xml.rels`, `xl/worksheets/sheet1.xml`. Mọi ô xuất kiểu `t="inlineStr"` (chống Excel formula injection `=CMD\|...`). |
| **Local Media Storage (`MovieMediaController`)** | Thư mục `${app.movie-media-directory:uploads/movies}`. Kiểm tra magic bytes: JPEG (`FF D8 FF`), PNG (`89 50 4E 47 0D 0A 1A 0A`), WebP (`RIFF....WEBP`); lưu `<UUID>.<ext>`; trả `Cache-Control: max-age=2592000`. |

---

## 9. Yêu cầu Phi chức năng, Phân tích Lỗi (FMEA) & Sổ tay Vận hành (Runbook)

### 9.1 Ma trận Biến Môi trường & Cấu hình Động (`application.yaml` & `system_settings`)

- **Biến môi trường bắt buộc (không có giá trị mặc định)**: `SPRING_DATASOURCE_PASSWORD`, `JWT_SECRET_KEY`, `VNPAY_TMN_CODE`, `VNPAY_SECRET_KEY`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD`.
- **Biến tùy chọn**: `GOOGLE_CLIENT_ID/SECRET`, `APP_CORS_ALLOWED_ORIGINS`, `APP_OAUTH2_SUCCESS_URL`, `APP_OAUTH2_FAILURE_URL`, `SPRING_JPA_SHOW_SQL` (`false`), `app.movie-media-directory` (`uploads/movies`), `app.demo.seed-enabled` (`false`), `app.maintenance.cleanup-enabled` (`false`).
- **6 Khóa cấu hình động trong `system_settings`** (`SystemSettingService`): `booking.holdMinutes` (`6`), `booking.maxTicketsPerTransaction` (`8`), `booking.maxPendingPerUser` (`2`), `refund.windowHours` (`24`), `cinema.supportEmail` (`support@movieptit.vn`), `cinema.supportHotline` (`1900 0000`).

### 9.2 Giới hạn Mở rộng Ngang (Horizontal Scaling Blockers)

Hệ thống hiện phù hợp triển khai **1 instance (Single-Node Production)**; để chạy `>= 2` instance sau Load Balancer, bắt buộc xử lý 4 điểm nghẽn kiến trúc sau:
1. **STOMP In-Memory Broker (`/topic`)**: khách kết nối tới Node A không nhận được sự kiện ghế do Node B phát ra → cần chuyển sang STOMP Broker Relay (RabbitMQ / ActiveMQ) hoặc Redis Pub/Sub bridge.
2. **4 Scheduled Jobs không có Distributed Lock**: chạy trùng đồng thời trên mọi node → cần bổ sung **ShedLock** (dùng MySQL hoặc Redis).
3. **Local Filesystem Media (`uploads/movies`)**: poster tải lên Node A sẽ 404 khi yêu cầu đọc rơi vào Node B → cần chuyển sang Object Storage (S3 / MinIO / Cloud Storage).
4. **OAuth2 HTTP Session cục bộ**: redirect giữa `/oauth2/authorization/google` và `/login/oauth2/code/google` cần Sticky Session hoặc Spring Session Redis (hoặc chuyển sang stateless `CookieOAuth2AuthorizationRequestRepository`).

### 9.3 Phân tích Chế độ Lỗi & Tác động (FMEA)

| Thành phần | Chế độ lỗi (Failure Mode) | Phạm vi ảnh hưởng (Blast Radius) | Cách phát hiện | Giảm nhẹ hiện có | Rủi ro tồn dư |
| --- | --- | --- | --- | --- | --- |
| **VNPay Gateway** | Timeout ở lệnh `refund` lần đầu (sau khi commit Tx1) | Đơn kẹt `REFUND_REQUESTED + UNKNOWN` | `payment_events` (`REFUND_SUBMIT` + `UNKNOWN`) | Tx1 đã commit chống gửi trùng; Claim Lease 60s | **Cao (`REL-01`)**: nếu VNPay chưa nhận lệnh, `querydr` trả `type=01` làm đơn kẹt vô hạn. |
| **VNPay IPN** | IPN tới chậm sau khi `BookingCleanupJob` đã nhả ghế | Tiền đã trừ, ghế đã mất | Log `WARN` + Notification Manager + `payment_events` | `recordLatePayment` chuyển tự động `REFUND_REQUESTED`, `spendingRecorded=false`, trả `RspCode=00` | Thấp (cần vận hành duyệt hoàn tiền cho khách). |
| **Gmail SMTP** | SMTP chậm hoặc treo tới 5s–15s | Chậm phản hồi IPN VNPay & POS cash | Timeout log từ `BookingTicketEmailListener` | Chạy `AFTER_COMMIT`, catch lỗi không rollback thanh toán | **Cao (`REL-02`)**: chạy đồng bộ trên HTTP thread, gây nghẽn pool hoặc VNPay retry IPN. |
| **Redis** | Redis down hoặc restart mất RAM | Hỏng đăng nhập/refresh, đặt vé online, OTP, xem sơ đồ ghế | Connection exception trong log | DB vẫn khóa `FOR UPDATE` chống bán trùng tuyệt đối | **Trung bình**: `getTicketsByShowtimeId` chưa catch fallback DB; mất refresh token buộc login lại. |
| **MySQL** | Deadlock trên giao dịch đồng thời `foods` / khóa bảng `promotions` | Lỗi 500 trên checkout đồng thời | MySQL error `1213` / lock wait timeout `1205` | `tickets` đã khóa theo `ORDER BY id` | **Cao (`REL-05`)**: `FoodRepository.findByIdIn` thiếu `ORDER BY`, `PromotionRepository` dùng `upper(code)`. |
| **JVM Clock** | Server chạy múi giờ UTC thay vì `+07:00` | Lệch 7 giờ ở `users`/`system_settings` timestamps & Bean Validation `@Future` | Lệch so với `bookings.created_at` | `TimeConfig` ép `Asia/Ho_Chi_Minh`, Hikari chạy `SET time_zone='+07:00'` | Trung bình (`User`/`SystemSetting` gọi `LocalDateTime.now()`). |

### 9.4 Sổ tay Xử lý Sự cố Production (Operational Runbook với Lệnh Chẩn đoán)

#### Runbook 1 — Đơn hoàn VNPay kẹt ở `REFUND_REQUESTED` / `UNKNOWN`
```sql
-- 1. Kiểm tra trạng thái đơn và payment hiện tại
SELECT b.id, b.booking_code, b.status, p.payment_status, p.provider_txn_id,
       p.amount, p.refund_request_id, p.refund_gateway_status,
       p.refund_requested_at, p.refund_gateway_code, p.refund_gateway_message
FROM bookings b JOIN payments p ON p.booking_id = b.id
WHERE b.booking_code = 'BK-YYYYMMDD-XXXXXXXX';

-- 2. Xem toàn bộ nhật ký gọi cổng (append-only)
SELECT id, event_type, reference, provider_txn_id, amount,
       response_code, transaction_status, valid_signature, outcome, message, created_at
FROM payment_events WHERE booking_id = <booking_id> ORDER BY created_at ASC, id ASC;
```
- **Hành động**: đối chiếu `provider_txn_id` và `reference` trên VNPay Merchant Portal. **Tuyệt đối không cập nhật tay `refund_gateway_status = 'FAILED'`** nếu chưa có xác nhận chắc chắn từ VNPay là chưa hoàn tiền.

#### Runbook 2 — Đối soát cảnh báo lệch `total_spending` / `membership_tier` lúc 03:00
```sql
-- So sánh tổng chi tiêu lưu trong users với tổng đơn đã ghi nhận thực tế
SELECT u.id, u.username, u.total_spending AS stored_spending, u.membership_tier,
       COALESCE(SUM(b.total_amount), 0) AS expected_spending
FROM users u
LEFT JOIN bookings b ON b.user_id = u.id
LEFT JOIN payments p ON p.booking_id = b.id
WHERE u.id = <user_id>
  AND (b.spending_recorded = TRUE
       OR (b.spending_recorded IS NULL AND p.payment_status = 'PAID'
           AND b.status IN ('COMPLETED', 'REFUND_REQUESTED')))
GROUP BY u.id, u.username, u.total_spending, u.membership_tier;
```

#### Runbook 3 — Kiểm tra Ghế bị kẹt `HOLDING` hoặc Xung đột Khóa Redis
```bash
# Kiểm tra khóa giữ ghế của một suất chiếu trên Redis (không dùng KEYS * trên prod lớn, dùng SCAN)
redis-cli --scan --pattern "seat_hold:<showtimeId>:*"
redis-cli GET "seat_hold:<showtimeId>:<seatId>"
redis-cli TTL "seat_hold:<showtimeId>:<seatId>"
```
```sql
-- Đối chiếu trạng thái vé & đơn quá hạn trong MySQL
SELECT t.id AS ticket_id, t.seat_id, t.ticket_status, b.id AS booking_id,
       b.booking_code, b.status, b.expires_at, p.payment_status
FROM tickets t
LEFT JOIN bookings b ON b.id = t.booking_id
LEFT JOIN payments p ON p.booking_id = b.id
WHERE t.showtime_id = <showtimeId> AND t.ticket_status = 'HOLDING';
```

#### Runbook 4 — Khởi động thất bại do Flyway / Hibernate `ddl-auto: validate`
```sql
SELECT installed_rank, version, description, script, checksum, success, installed_on
FROM flyway_schema_history ORDER BY installed_rank;
```
- Không bật `ddl-auto: update` và không sửa file `V1`–`V7` đã chạy. Nếu `V2`/`V3` dừng với `SQLSTATE '45000'`, sửa dữ liệu vi phạm trên DB theo thông báo lỗi, xóa bản ghi thất bại (nếu Flyway repair cần) rồi chạy lại.


---

## 10. Chiến lược Kiểm thử, Kiểm kê 54 File Test (240 Methods) & Chất lượng Mã nguồn

### 10.1 Kiến trúc Kim tự tháp Kiểm thử Thực tế

Toàn bộ mã kiểm thử nằm tại `backend/src/test/java/com/ltweb/backend/service/` (**54 file Java**: **53 class JUnit 5** + **1 lớp dựng fixture dùng chung** [BackendServiceFixtures.java](../../backend/src/test/java/com/ltweb/backend/service/BackendServiceFixtures.java)), tổng cộng **240 phương thức kiểm thử** (**220** `@Test` + **20** `@ParameterizedTest`), không có tệp trong `src/test/resources/`.

| Tầng kiểm thử | Số class | Số method | Công cụ & Môi trường chạy | Chạy mặc định trong `mvnw test`? |
| --- | ---: | ---: | --- | :---: |
| **1. Pure Unit / Service-Graph (Mockito)** | 44 | 189 | JUnit 5 + Mockito + `Clock.fixed` + 2 bài test đa luồng giả lập (`CountDownLatch`, `ConcurrentHashMap`) | **Có** |
| **2. Lightweight Web Filter & Context Runner** | 4 | 17 | `WebApplicationContextRunner` (`SecurityConfig` thật + `MockMvc`), `MockMvcBuilders.standaloneSetup`, `ApplicationContextRunner` | **Có** |
| **3. Repository `@DataJpaTest` (H2 MySQL Mode)** | 2 | 15 | `jdbc:h2:mem:...;MODE=MySQL`, `flyway.enabled=false`, `ddl-auto=create-drop` | **Có** |
| **4. Full `@SpringBootTest` Smoke (H2)** | 1 | 6 | Boot toàn ứng dụng + `DataSeedService` + quét **56 GET × 5 vai trò = 280 requests** + OSIV check + 3 write flows | **Có** |
| **5. Real MySQL `@DataJpaTest` Integration** | 1 | 6 | MySQL thật `ddl-auto=validate` sau Flyway; điều kiện `PAYMENT_TEST_DATABASE=cinema_payment_test_<14 digits>` | **Không (Opt-in)** |
| **6. Architectural Guard / Metamodel Tests** | *(3 trong nhóm 1)* | *(3)* | Hibernate `SessionFactory` offline + Reflection classpath scanning | **Có** |

### 10.2 Bảng Kiểm kê Toàn bộ 54 File Kiểm thử (240 Methods)

| Nhóm miền | Danh sách đầy đủ các class & số lượng test methods | Tầng chính |
| --- | --- | --- |
| **Auth, Security, JWT & Guards** *(9 classes · 44 methods)* | `JwtSecurityTest` (17), `SensitiveApiSecurityTest` (10), `PasswordRecoveryServiceTest` (4), `UserProfileSecurityTest` (4), `BackendPoliciesTest` (4), `StompInboundGuardTest` (2), `ClockedJwtServiceTest` (1), `PromotionCorsTest` (1), `RoleCheckPlacementTest` (1) | Mockito / `WebAppContextRunner` / Standalone `MockMvc` / Reflection |
| **Booking Checkout, Pricing, Search & Effects** *(8 classes + 1 fixture · 31 methods)* | `BookingCheckoutRulesTest` (13), `BookingSearchServiceTest` (5), `BookingTransactionEffectsTest` (4), `BookingPricingServiceTest` (3), `BookingServicePaymentTest` (2), `BookingTicketLimitTest` (2), `BookingCleanupJobTest` (1), `BookingServiceWiringTest` (1), `BackendServiceFixtures` (helper — 0) | Mockito / `AppContextRunner` |
| **Refund & VNPay** *(9 classes · 58 methods)* | `VnpayPaymentTest` (14), `BookingRefundFlowTest` (12), `VnpayManagementSecurityTest` (12), `VnpayRefundGatewayTest` (7), `CounterRefundRequestTest` (6), `BookingRefundDeadlineTest` (3), `BookingServiceRefundTest` (2), `RefundDecisionResponseTest` (1), `PaymentMappingTest` (1) | Mockito (kèm multi-thread harness) |
| **Tickets & Staff Operations** *(5 classes · 26 methods)* | `TicketServiceTest` (12), `StaffCustomerServiceTest` (8), `TicketQrCodeTest` (3), `StaffOperationsServiceTest` (2), `TicketCheckInMappingTest` (1) | Mockito |
| **Catalog, Venue, Showtime & Food** *(13 classes · 46 methods)* | `MovieCatalogDatabaseTest` (7), `MovieEditorTest` (5), `ShowtimePricingTest` (5), `FoodStockServiceTest` (5), `FoodAvailabilityTest` (4), `BranchRoomConstraintsTest` (4), `SeatLayoutConstraintsTest` (4), `ScreeningTechnologyTest` (3), `ShowtimeCancellationTest` (3), `MovieVisibilityJsonTest` (2), `ShowtimeDeleteTest` (2), `MovieMetadataTest` (1), `ShowtimeBranchScheduleTest` (1) | 1 H2 `@DataJpaTest` + 12 Mockito |
| **Reporting, Persistence & Smoke** *(4 classes · 25 methods)* | `BookingQueriesDatabaseTest` (8), `PaymentPersistenceIntegrationTest` (6), `ReadEndpointsSmokeTest` (6), `ReportQueryScopingTest` (5) | H2 `@DataJpaTest`, MySQL Opt-in, Full `@SpringBootTest` |
| **Schema Integrity & Seeding** *(5 classes · 10 methods)* | `DataIntegrityRulesTest` (5), `DemoSeedConfigurationTest` (2), `DataSeederPrimaryKeyTest` (1), `PrimaryKeyMappingTest` (1), `RepositoryQueryValidationTest` (1) | Mockito / `AppContextRunner` / Offline Hibernate |

### 10.3 Các Hàm Thể trạng Kiến trúc (Architectural Fitness Functions)

- **`RepositoryQueryValidationTest`**: khởi tạo Hibernate `SessionFactory` ngoại tuyến (`allow_jdbc_metadata_access=false`, `MySQLDialect`) và biên dịch xác thực 100% chuỗi JPQL `@Query` trên tất cả Repository.
- **`RoleCheckPlacementTest`**: quét `com.ltweb.backend.service` xác nhận 0 annotation `@PreAuthorize` ở tầng service *(lưu ý: chưa quét `@PostAuthorize` đang nằm ở `UserService.getMyInfo`/`updateMyInfo`)*.
- **`PrimaryKeyMappingTest`**: xác nhận 100% `@Entity` ánh xạ 1 `@Id` duy nhất vào cột vật lý `"id"`.
- **`ReadEndpointsSmokeTest`**: tự động gọi 56 GET endpoints × 5 vai trò trên cấu hình `open-in-view: false` để bắt hồi quy `LazyInitializationException`.

### 10.4 Khoảng trống Kiểm thử (Coverage Gaps) & Kế hoạch Bổ sung

1. **14+ Service/Controller hoàn toàn chưa có Unit Test**: `AuthService.loginWithGoogle`, `OAuth2LoginSuccessHandler`, `OTPService`, `UserService` (CRUD/search/status), `BranchService`, `DirectorService`, `GenreService`, `RoomService`, `PromotionService`, `AuditLogService`, `SystemSettingService`, `EmailService`, `QRCodeReaderService`, `XlsxExportService`, `MovieMediaController`, `BookingTicketEmailListener`, `MembershipUpdateListener`, `MovieService` (rating/delete/manager-scoping), `NotificationService` (producers & `canView`).
2. **Thiếu Flyway & Concurrency thật trong CI**: toàn bộ H2 test tắt Flyway và tạo schema từ Entity; chưa có **Testcontainers (`mysql:8`, `redis:7`)** để chạy migration `V1`–`V7`, khóa `PESSIMISTIC_WRITE` đa luồng thật và kịch bản Lua Redis thật.
3. **Thiếu JaCoCo & API Error-Contract Tests**: chưa cấu hình plugin đo coverage trong `pom.xml`, chưa kiểm thử tự động `GlobalExceptionHandler` trên toàn bộ lỗi 400/401/403/404/409/500.

---

## 11. Nhật ký Quyết định Kiến trúc (ADR-0001 đến ADR-0007)

| ADR | Quyết định | Phương án đã loại bỏ | Hệ quả & Mức độ tuân thủ hiện tại |
| --- | --- | --- | --- |
| [ADR-0001](../08-decisions/0001-refresh-token-redis-single-use.md) | Refresh token lưu Redis & dùng 1 lần (Lua CAS-Delete) | JWT thuần stateless; lưu DB MySQL; Cookie `HttpOnly` | **Tuân thủ cao** trong `JwtService`/`AuthService`. Chưa có chỉ mục session theo user để hỗ trợ "đăng xuất mọi thiết bị" và chưa thu hồi khi đổi mật khẩu (`SEC-01`). |
| [ADR-0002](../08-decisions/0002-seat-hold-redis-and-db-lock.md) | Giữ ghế 2 tầng: MySQL `FOR UPDATE` + Redis TTL | Chỉ DB; Chỉ Redis; Optimistic Lock `@Version` | **Tuân thủ tốt** ở `BookingCheckoutService`/`BookingReleaseService`. Điểm cần gia cố: fallback DB cho `TicketService.getTicketsByShowtimeId` khi Redis lỗi. |
| [ADR-0003](../08-decisions/0003-separate-payment-from-booking.md) | Tách bảng `payments` (1-1), giữ JSON phẳng ở `BookingResponse` | Gộp chung bảng `bookings`; tách 1-N payments | **Tuân thủ 100%** (`BookingMapper` phẳng hóa 14 trường `payment.*`; lịch sử callback nằm ở `payment_events`). |
| [ADR-0004](../08-decisions/0004-disable-open-session-in-view.md) | Tắt Open Session In View (`open-in-view: false`) | Giữ OSIV; giữ OSIV + `@EntityGraph` | **Tuân thủ 100%**, bảo vệ bởi `ReadEndpointsSmokeTest`. Điểm cần chú ý: `ShowtimeRepository.findByBranchAndDate` còn thiếu `@EntityGraph`. |
| [ADR-0005](../08-decisions/0005-flyway-owns-schema.md) | Flyway độc quyền schema (`V1`–`V7`), Hibernate chỉ `validate` | Liquibase; `ddl-auto: update`; SQL chạy tay | **Tuân thủ 100%** ở runtime. Điểm thiếu: CI test trên H2 chưa kiểm thử file SQL Flyway. |
| [ADR-0006](../08-decisions/0006-refund-commit-before-gateway.md) | Hoàn tiền VNPay 2 pha (commit marker trước khi gọi cổng) | Gọi HTTP trong 1 transaction; dùng Message Queue | **Tuân thủ cao** ở `BookingRefundService`. Điểm cần khắc phục khẩn: vòng kẹt vĩnh viễn ở `UNKNOWN` khi `querydr` trả về `type=01` (`REL-01`). |
| [ADR-0007](../08-decisions/0007-room-technology-vs-screening-format.md) | Tách `Room.roomTechnology` và `Showtime.screeningFormat` | 1 enum phòng gộp 2D/3D/IMAX; enum tổ hợp trên suất | **Tuân thủ 100%** trên Entity, Migration `V1`/`V2`, DTO & Service. |

---

## 12. Sổ Đăng ký Rủi ro, Hướng dẫn Khắc phục Cấp Code & Lộ trình Cải tiến

> [!CAUTION]
> Mọi hạng mục trong Sổ đăng ký Rủi ro dưới đây đều được kiểm chứng trực tiếp tại commit `6910d62` kèm kịch bản tái hiện và hướng dẫn sửa ở mức mã nguồn.

### 12.1 Mức P0 — Rủi ro Bảo mật & An toàn Tiền tệ (Blocker cho Production)

| ID | Vấn đề & Dẫn chứng mã nguồn | Kịch bản tái hiện / Tác động | Hướng dẫn khắc phục cấp Code |
| --- | --- | --- | --- |
| **SEC-01** | **Brute-force OTP 6 số, bypass rate-limit hoa/thường & không hủy phiên khi đổi mật khẩu** — [OTPService.java](../../backend/src/main/java/com/ltweb/backend/service/OTPService.java#L20-L44), [PasswordRecoveryService.java](../../backend/src/main/java/com/ltweb/backend/service/PasswordRecoveryService.java#L22-L63) | Gửi liên tục `/auth/reset-password` đoán `000000..999999` trong 5 phút (không đếm sai); thay đổi hoa/thường `A@b.com`/`a@B.com` vượt giới hạn 5 OTP/phút; kẻ trộm refresh token vẫn dùng tiếp tới 30 ngày sau khi nạn nhân đổi mật khẩu. | 1) Chuẩn hóa `email.trim().toLowerCase(Locale.ROOT)` cho mọi Redis key.<br>2) Thêm key `otp:attempts:{email}`: tối đa 5 lần nhập sai → xóa `otp:code:{email}` và khóa tạm.<br>3) Dùng `MessageDigest.isEqual` so sánh OTP; trả 200 chung cho `forgotPassword` chống enumeration.<br>4) Lưu `passwordChangedAt` trên `users` (hoặc `auth:user:revoked_before:{username}` trong Redis) để từ chối token phát hành trước thời điểm đổi mật khẩu. |
| **SEC-02** | **Session HTTP sống sau OAuth2 + tắt CSRF + `allowCredentials=true` + auto-link tài khoản đặc quyền** — [SecurityConfig.java](../../backend/src/main/java/com/ltweb/backend/config/SecurityConfig.java#L68-L145), [OAuth2LoginSuccessHandler.java](../../backend/src/main/java/com/ltweb/backend/config/OAuth2LoginSuccessHandler.java#L32-L52), [AuthService.java](../../backend/src/main/java/com/ltweb/backend/service/AuthService.java#L117-L126) | Đăng nhập Google tạo `JSESSIONID` không bị hủy; vì CSRF tắt và `allowCredentials=true`, trang độc hại có thể gửi request cookie-authenticated tới endpoint không kiểm tra JWT riêng; `Boolean.FALSE.equals(emailVerified)` chấp nhận `null` và tự liên kết luôn tài khoản `ADMIN`/`MANAGER`; refresh token lộ trong URL `#fragment`. | 1) Gọi `request.getSession(false).invalidate()` và xóa `JSESSIONID` trong `OAuth2LoginSuccessHandler` (hoặc dùng `CookieOAuth2AuthorizationRequestRepository` + `SessionCreationPolicy.STATELESS`).<br>2) Yêu cầu `Boolean.TRUE.equals(emailVerified)` và từ chối auto-link Google cho `ADMIN`/`MANAGER`/`STAFF` nếu chưa liên kết tường minh.<br>3) Đổi cơ chế truyền token sang mã đổi một lần (`one-time auth code` lưu Redis TTL 30s) thay vì đặt `refreshToken` trên URL fragment. |
| **SEC-03** | **Lộ stack/class nội bộ ở 500 & 4xx biến thành 500** — [GlobalExceptionHandler.java](../../backend/src/main/java/com/ltweb/backend/exception/GlobalExceptionHandler.java#L47-L157), [MovieMediaController.java](../../backend/src/main/java/com/ltweb/backend/controller/MovieMediaController.java#L40-L86) | Lỗi ảnh 400/404 (`ResponseStatusException`), JSON sai cú pháp (`HttpMessageNotReadableException`), file >5MB (`MaxUploadSizeExceededException`) đều rơi vào catch-all trả HTTP 500 kèm `"Unexpected error occurred: " + ex.toString()`. Lỗi validate cấp class làm `errors.get(0)` văng `IndexOutOfBoundsException`. | 1) Trả thông điệp cố định `ErrorCode.INTERNAL_ERROR.getMessage()` ở catch-all, không ghép `ex.toString()`.<br>2) Thêm handler cho `ResponseStatusException`, `HttpMessageNotReadableException` (400), `MissingServletRequestParameterException` (400), `HttpRequestMethodNotSupportedException` (405), `MaxUploadSizeExceededException` (413).<br>3) Đọc cả `getFieldErrors()` và `getGlobalErrors()` với fallback `ErrorCode.VALIDATION_ERROR.getMessage()`. |
| **SEC-04** | **Lỗi mật mã & chữ ký trong `VnpayUtil` và `VnpayCallbackService`** — [VnpayUtil.java](../../backend/src/main/java/com/ltweb/backend/util/VnpayUtil.java#L19-L73), [VnpayCallbackService.java](../../backend/src/main/java/com/ltweb/backend/service/VnpayCallbackService.java#L78) | `hmacSHA512` nuốt exception trả `""`; `buildReturnHashData` thêm dư `&` nếu key cuối có giá trị rỗng; `encode()` dùng `US_ASCII` hỏng tiếng Việt; callback so sánh bằng `equalsIgnoreCase` (timing leak); `getClientIp` lấy nguyên chuỗi `X-FORWARDED-FOR` đa IP; `randomNumeric` tạo `new Random()` mỗi lần gọi. | 1) Ném `IllegalStateException` khi lỗi HMAC, không trả `""`.<br>2) Dùng `StringJoiner("&")` chỉ nối phần tử không rỗng; đổi sang `StandardCharsets.UTF_8` (theo spec VNPay).<br>3) Dùng `MessageDigest.isEqual` + regex `[0-9a-f]{128}` trong `VnpayCallbackService.verifyCallback`.<br>4) Dùng `SecureRandom` tĩnh và trích IP đầu tiên hợp lệ (hoặc dùng `ForwardHeaderFilter` tin proxy nội bộ). |
| **SEC-05** | **`AccessDeniedException` trong `JwtDecoderConfig` thoát filter thành 500 & race lazy-init** — [JwtDecoderConfig.java](../../backend/src/main/java/com/ltweb/backend/config/JwtDecoderConfig.java#L29-L48), [JwtAuthenticationFilter.java](../../backend/src/main/java/com/ltweb/backend/config/JwtAuthenticationFilter.java#L62) | `JwtDecoderConfig` đổi `ACCESS_DENIED` thành `AccessDeniedException` nhưng `JwtAuthenticationFilter` đứng trước `ExceptionTranslationFilter` chỉ catch `AuthenticationException`; đồng thời `nimbusJwtDecoder` khởi tạo lazy không `volatile`/sync. | Khởi tạo `NimbusJwtDecoder` ngay trong constructor/`@PostConstruct` (bất biến, thread-safe); hoặc catch `AccessDeniedException` trong `JwtAuthenticationFilter` trả 403 chuẩn `ErrorResponse`. |

### 12.2 Mức P1 — Lỗi Đúng đắn Nghiệp vụ, Giao dịch & Đồng thời (High)

| ID | Vấn đề & Dẫn chứng mã nguồn | Kịch bản tái hiện / Tác động | Hướng dẫn khắc phục cấp Code |
| --- | --- | --- | --- |
| **REL-01** | **Hoàn tiền VNPay kẹt vĩnh viễn ở `UNKNOWN` khi rớt mạng lần đầu** — [BookingRefundService.java](../../backend/src/main/java/com/ltweb/backend/service/BookingRefundService.java#L129-L179), [VnpayRefundGateway.java](../../backend/src/main/java/com/ltweb/backend/service/VnpayRefundGateway.java#L181-L199) | Lần gọi `SUBMIT` đầu timeout trước khi tới VNPay → DB lưu `UNKNOWN`. Lần duyệt sau bị ép chạy `QUERY` → VNPay trả giao dịch gốc `vnp_TransactionType="01"` → map tiếp về `UNKNOWN`, không thể gửi lại hay từ chối. | Bổ sung quy trình đối soát/reconcile có kiểm soát cho `ADMIN` (ghi nhận `AuditLog` + `PaymentEvent` đối chiếu mã tra soát VNPay) hoặc phân biệt rõ `connectTimeout` (chưa kết nối TCP) với `readTimeout`, và cho phép đánh dấu `FAILED` sau khi đối soát cổng xác nhận không có giao dịch `type=02`. |
| **REL-02** | **Gửi Email SMTP đồng bộ chặn HTTP thread của VNPay IPN & POS** — [BookingTicketEmailListener.java](../../backend/src/main/java/com/ltweb/backend/service/BookingTicketEmailListener.java#L22-L37) | Không có `@EnableAsync`/`@Async`: Gmail SMTP chậm 10–15s khiến VNPay IPN timeout và gửi retry liên tục, nhân viên quầy phải chờ đơ màn hình khi thu tiền mặt. | Bật `@EnableAsync` với bounded `ThreadPoolTaskExecutor` riêng (`emailExecutor`) và gắn `@Async("emailExecutor")` trên `BookingTicketEmailListener.onBookingPaid`. |
| **REL-03** | **Race condition giữa `MembershipUpdateListener` và hoàn tiền tức thì** — [BookingMembershipService.java](../../backend/src/main/java/com/ltweb/backend/service/BookingMembershipService.java#L24-L63), [BookingRefundService.java](../../backend/src/main/java/com/ltweb/backend/service/BookingRefundService.java#L242-L254) | Hoàn tiền ngay sau khi thanh toán chạy trước khi listener commit: `complete()` thấy `spendingRecorded == null` nên trừ oan `totalSpending` và đặt `false`; listener sau đó thấy `!= null` nên bỏ qua → chi tiêu khách bị hụt vĩnh viễn. | Khóa `bookingRepository.findByIdForUpdate(bookingId)` trong `BookingMembershipService.updateMembershipAfterPayment` (trước khi đọc `spendingRecorded`) và đặt `spendingRecorded = false` ngay lúc khởi tạo đơn mới (chỉ giữ `null` cho bản ghi cũ trước V2). |
| **REL-04** | **`VnpayService.queryDr` giữ khóa `FOR UPDATE` suốt 20s gọi mạng** — [VnpayService.java](../../backend/src/main/java/com/ltweb/backend/service/VnpayService.java#L159-L203) | Endpoint `POST /v1/vnpay/querydr` gắn `@Transactional` và gọi `findByTxnRef` (`FOR UPDATE`) rồi chờ `restTemplate.postForEntity` ra internet, chặn mọi thao tác khác lên đơn. | Bỏ `@Transactional` ở `queryDr`, chỉ đọc snapshot thông tin `booking`/`payment` trong một truy vấn `readOnly` ngắn (không `FOR UPDATE`) rồi mới gọi `RestTemplate`. |
| **REL-05** | **Khóa toàn bảng `promotions` & Deadlock `foods`** — [PromotionRepository.java](../../backend/src/main/java/com/ltweb/backend/repository/PromotionRepository.java#L24-L43), [FoodRepository.java](../../backend/src/main/java/com/ltweb/backend/repository/FoodRepository.java#L22-L23) | `WHERE upper(p.code) = upper(:code)` chặn sử dụng index `uk_promotions_code` trên MySQL `utf8mb4_unicode_ci`, gây InnoDB table-level row lock; `FoodRepository.findByIdIn` khóa bi quan không có `ORDER BY f.id`. | 1) Lưu `promotion.code` chuẩn hóa uppercase lúc tạo/sửa và đổi query thành `WHERE p.code = :code` (tận dụng unique index) + thêm `clearAutomatically = true`.<br>2) Đổi `FoodRepository.findByIdIn` thành `@Query("... WHERE f.id IN :ids ORDER BY f.id") findByIdInForUpdate(...)`. |
| **REL-06** | **Sai lệch nghiệp vụ Hoàn vé, Hủy suất & `User.bookings` Cascade** — [RefundPolicy.java](../../backend/src/main/java/com/ltweb/backend/service/RefundPolicy.java#L29-L44), [ShowtimeRepository.java](../../backend/src/main/java/com/ltweb/backend/repository/ShowtimeRepository.java#L34-L73), [User.java](../../backend/src/main/java/com/ltweb/backend/entity/User.java#L92-L94) | Khách không đi xem vẫn được yêu cầu hoàn 100% **sau khi phim đã chiếu xong** miễn trong 24h thanh toán; suất `CANCELLED` vẫn chặn tạo suất mới trùng giờ; `User.bookings` có `CascadeType.ALL` (gồm `REMOVE`) xung đột với `payment_events` RESTRICT. | 1) Trong `RefundPolicy`, chặn khách tự yêu cầu hoàn khi `now >= showtime.startTime` (hoặc trước giờ chiếu N phút theo setting), ngoại trừ suất `CANCELLED`.<br>2) Thêm `AND s.status <> com.ltweb.backend.enums.ShowtimeStatus.CANCELLED` vào `existsOverlappingShowtime*`.<br>3) Bỏ `CascadeType.ALL` trên `User.bookings` (không cho xóa user đã có booking; dùng `UserStatus.INACTIVE`/`BLOCKED`). |
| **REL-07** | **Thiếu `@Valid`, nhầm `@lombok.NonNull` & ghi đè `null` ở `UserMapper`** — [CreateVnpayRequest.java](../../backend/src/main/java/com/ltweb/backend/dto/request/CreateVnpayRequest.java#L4-L7), [SeatController.java](../../backend/src/main/java/com/ltweb/backend/controller/SeatController.java#L41), [UserMapper.java](../../backend/src/main/java/com/ltweb/backend/mapper/UserMapper.java#L28-L37) | `amount=null` lọt qua `CreateVnpayRequest`; `UpdateSeatRequest`, `AuthController.{login,refresh,changePassword}` không chạy Bean Validation; `PUT /users/{id}` thiếu trường sẽ ghi đè `null`; `POST /promotion/validate` dùng `Map` dễ văng `NumberFormatException`/`NPE` 500. | Thay `@lombok.NonNull` bằng `@jakarta.validation.constraints.NotNull`; thêm `@Valid` + constraints cho mọi Request DTO (kể cả tạo DTO riêng `ValidatePromotionRequest`, `ApplyPromotionRequest`, `RefundBookingRequest`); thêm `nullValuePropertyMappingStrategy = IGNORE` vào `UserMapper.updateUser`. |

### 12.3 Mức P2 & P3 — Hiệu năng, Nhất quán Dữ liệu, API Governance & Bảo trì

| ID | Mức | Hạng mục & Mã nguồn | Khuyến nghị xử lý |
| --- | :---: | --- | --- |
| **PERF-01** | P2 | **Thiếu 7 nhóm Index báo cáo & tìm kiếm** (`V1`–`V7`, `BookingRepository`, `ShowtimeRepository`) | Phát hành migration **`V8__reporting_and_ops_indexes.sql`** (xem đề xuất DDL mục 12.4). |
| **PERF-02** | P2 | **N+1 `ShowtimeService` (2×N COUNT) & Heap scan không giới hạn** ([ShowtimeService.java](../../backend/src/main/java/com/ltweb/backend/service/ShowtimeService.java#L397-L405), [AdminAnalyticsService.java](../../backend/src/main/java/com/ltweb/backend/service/AdminAnalyticsService.java#L113-L128), [DataConsistencyJob.java](../../backend/src/main/java/com/ltweb/backend/job/DataConsistencyJob.java#L73-L75)) | Dùng `ticketRepository.countGroupedByShowtimeIds` + `countAvailableGroupedByShowtimeIds`; thêm `@EntityGraph` vào `ShowtimeRepository.findByBranchAndDate`; chặn max `size <= 100` ở `GET /users` và max khoảng ngày (VD: `<= 366 ngày`) ở báo cáo; đổi `buildRevenueTrend` sang `Map<LocalDate, ...>` (`O(N)`); đẩy đối soát `reconcileSpending` sang SQL pagination thay vì `findAll()` cả bảng `users`. |
| **DATA-01** | P2 | **Đồng hồ `LocalDateTime.now()`, lỗi phạm vi `Notification` & lệch chỉ số báo cáo** ([User.java](../../backend/src/main/java/com/ltweb/backend/entity/User.java#L96-L105), [NotificationService.java](../../backend/src/main/java/com/ltweb/backend/service/NotificationService.java#L153-L180), [BookingSearchRepositoryImpl.java](../../backend/src/main/java/com/ltweb/backend/repository/BookingSearchRepositoryImpl.java#L72-L77)) | Dùng injected `Clock` thay `LocalDateTime.now()` trong `User`/`SystemSetting`; sửa `findVisibleCandidates` thành `(n.recipientRole IS NULL AND n.recipientUserId IS NULL)` và kiểm tra `recipientUserId == null` trong `canView` cho `ADMIN`/`MANAGER`; đồng nhất định nghĩa `paidAmount` & `totalCapacity` giữa các báo cáo; sửa `ShowtimeService.getByBranch` dùng `date.plusDays(1).atStartOfDay()` thay `LocalTime.MAX`. |
| **API-01** | P2 | **Bất đồng nhất REST, 6 rule `permitAll` chết & thiếu fallback Redis khi đọc ghế** ([SecurityConfig.java](../../backend/src/main/java/com/ltweb/backend/config/SecurityConfig.java#L80-L97), [TicketService.java](../../backend/src/main/java/com/ltweb/backend/service/TicketService.java#L96-L123)) | Gỡ/thu hẹp 6 rule `permitAll` đang bị `@PreAuthorize` chặn để anonymous nhận đúng `401` thay `403`; bọc `try/catch` fallback DB cho `redisTemplate.opsForValue().multiGet` ở sơ đồ ghế; đánh dấu `@Deprecated` và lên lịch gỡ `/booking/{id}/refund-process`; chuẩn hóa `BookingStatus.EXPIRED` (xóa hoặc ghi đúng khi hết hạn). |
| **OPS-01** | P2 | **Cắt ngầm 200 dòng XLSX, đảo thứ tự Seeder & `@PostConstruct @Transactional`** ([ReportExportController.java](../../backend/src/main/java/com/ltweb/backend/controller/ReportExportController.java#L58-L94), [DataSeeder.java](../../backend/src/main/java/com/ltweb/backend/config/DataSeeder.java#L29-L126), [SystemSettingService.java](../../backend/src/main/java/com/ltweb/backend/service/SystemSettingService.java#L30-L39)) | Tách truy vấn export XLSX không cắt 200 dòng (streaming hoặc giới hạn rõ kèm cảnh báo) và lọc ký tự điều khiển XML `0x00–0x1F`; gắn `@Order(1)` cho `ApplicationInitConfig` để luôn chạy trước `DataSeeder (@Order(2))`; bỏ `cleanOldData()` vi phạm `fk_payment_events_booking`; chuyển `seedDefaults()` sang `ApplicationReadyEvent` để `@Transactional` hoạt động qua Spring proxy và thêm cache ngắn cho `SystemSettingService.getInt`. |
| **MAINT-01** | P3 | **Nợ kỹ thuật nhỏ**: `CurrentUserProvider` bị bypass ở 8 service (`BranchService` query DB cho `"anonymousUser"`), `RoomService.generateSeats` tràn `'A'+r` khi `rows > 26`, `JwtAuthenticationEntryPoint` tạo `new ObjectMapper()` mỗi 401, `WebConfig.java` rỗng, `DataSeedService` log mật khẩu demo. | Tái sử dụng thống nhất `CurrentUserProvider`, inject shared `ObjectMapper` + `Clock`, sinh tên hàng dạng Excel (`A..Z, AA..`), xóa `WebConfig.java` rỗng và loại bỏ email cá nhân khỏi `DataSeedService`. |

### 12.4 Đề xuất DDL Migration `V8__reporting_and_ops_indexes.sql`

```sql
-- Đề xuất cho Phase 2 (cần kiểm chứng EXPLAIN trên dữ liệu thực trước khi áp dụng)
CREATE INDEX idx_bookings_created_at          ON bookings (created_at, id);
CREATE INDEX idx_showtimes_start_time         ON showtimes (start_time);
CREATE INDEX idx_showtimes_status_end_time    ON showtimes (status, end_time);
CREATE INDEX idx_payments_paid_at             ON payments (paid_at);
CREATE INDEX idx_payments_refunded_at         ON payments (refunded_at);
CREATE INDEX idx_tickets_checked_in_at        ON tickets (checked_in_at);
CREATE INDEX idx_audit_logs_branch_created    ON audit_logs (branch_id, created_at);
CREATE INDEX idx_notifications_user_created   ON notifications (recipient_user_id, created_at);
CREATE INDEX idx_notifications_role_br_cr     ON notifications (recipient_role, branch_id, created_at);
CREATE INDEX idx_movies_public_status         ON movies (is_public, status, release_date);
```

### 12.5 Lộ trình Cải tiến 3 Giai đoạn (Engineering Roadmap)

| Giai đoạn | Thời lượng dự kiến | Trọng tâm hạng mục | Tiêu chí nghiệm thu (Exit Criteria) |
| --- | :---: | --- | --- |
| **Phase 1 — Security & Financial Hardening** | 1–2 tuần | `SEC-01`..`SEC-05`, `REL-01`, `REL-06`, `REL-07` | 100% lỗ hổng P0 đóng; không còn 500 leak stack/4xx; OTP có chống brute-force; OAuth2 stateless/hủy session; `UNKNOWN` refund có lối thoát đối soát an toàn; toàn bộ DTO mutation có `@Valid`. |
| **Phase 2 — Concurrency, Reliability & DB Tuning** | 1–2 tuần | `REL-02`..`REL-05`, `PERF-01`, `PERF-02`, `DATA-01`, `OPS-01` | Email vé chạy `@Async`; `queryDr` không giữ `FOR UPDATE`; `BookingMembershipService` khóa `FOR UPDATE`; `V8` indexes áp dụng & xác nhận bằng `EXPLAIN`; xóa N+1 ở `ShowtimeService`; fallback DB khi Redis down ở sơ đồ ghế. |
| **Phase 3 — Production Scale, Observability & QA** | 2–3 tuần | `API-01`, `MAINT-01`, Actuator/Metrics, ShedLock, Object Storage, Testcontainers + JaCoCo | Có `/actuator/health` & Prometheus metrics; MDC Correlation ID; Testcontainers chạy tự động Flyway `V1`–`V8` & đa luồng MySQL/Redis thật trong CI; độ phủ test service `>= 80%`; sẵn sàng mở rộng đa node với STOMP Relay + ShedLock + S3/MinIO. |
