# MoviePTIT — Hệ thống đặt vé xem phim

> Đối chiếu mã nguồn ngày 2026-12-30, nhánh `refactor/standardize-rest-api` (tách từ commit `508bae7`).

MoviePTIT là hệ thống đặt vé cho chuỗi rạp nhiều chi nhánh. Khách đặt vé trên website, nhân viên bán vé và soát vé tại quầy, còn quản lý chi nhánh và quản trị viên điều hành suất chiếu, hoàn tiền, khuyến mãi và báo cáo trong khu quản trị. Một ghế có thể được bán ở cả website lẫn quầy, nên hệ thống phải bảo đảm ghế không bị bán hai lần, tiền thu khớp với vé đã xuất và mỗi chi nhánh chỉ thao tác trên dữ liệu của mình.

Đề tài môn Thực tập cơ sở, Nhóm 9, lớp D23CN.

![Lịch chiếu theo rạp trên website khách](docs/09-report/screenshots/public-branch-schedule.png)

## Mục lục

1. [Vai trò và tài khoản demo](#vai-trò-và-tài-khoản-demo)
2. [Chức năng](#chức-năng)
3. [Quy tắc nghiệp vụ](#quy-tắc-nghiệp-vụ)
4. [Kiến trúc](#kiến-trúc)
5. [Công nghệ](#công-nghệ)
6. [Cấu trúc thư mục](#cấu-trúc-thư-mục)
7. [Cơ sở dữ liệu](#cơ-sở-dữ-liệu)
8. [API](#api)
9. [Cài đặt và chạy](#cài-đặt-và-chạy)
10. [Biến môi trường](#biến-môi-trường)
11. [Tích hợp VNPay, Google và Gmail](#tích-hợp-vnpay-google-và-gmail)
12. [Dữ liệu demo](#dữ-liệu-demo)
13. [Kiểm thử](#kiểm-thử)
14. [Lỗi thường gặp](#lỗi-thường-gặp)
15. [Hạn chế và hướng phát triển](#hạn-chế-và-hướng-phát-triển)
16. [Quy trình làm việc](#quy-trình-làm-việc)
17. [Tài liệu](#tài-liệu)

## Vai trò và tài khoản demo

| Vai trò | Khu làm việc | Phạm vi dữ liệu | Tài khoản demo |
| --- | --- | --- | --- |
| Khách hàng (`USER`) | Website | Đơn và tài khoản của chính mình | `user` / `user@123`, `user2` / `user2@123` |
| Nhân viên quầy (`STAFF`) | `/staff` | Chi nhánh được phân công | `staff` / `staff@123`, chi nhánh `CN-HCM-01` |
| Quản lý chi nhánh (`MANAGER`) | `/manager` | Chi nhánh được phân công | `manager` / `manager@123`, chi nhánh `CN-HCM-01` |
| Quản trị viên (`ADMIN`) | `/admin` và `/staff` | Toàn hệ thống | `admin` / `admin@123` |

Các tài khoản trên được tạo khi chạy backend kèm seed (bước 3 ở [Cài đặt và chạy](#cài-đặt-và-chạy)). Script `demo-seed.mjs` tạo thêm `manager2` tới `manager4` cho ba chi nhánh còn lại và `staff2` tới `staff7` rải ở bốn chi nhánh, mật khẩu theo mẫu `<tài khoản>@123`. Mật khẩu demo chỉ dùng cho database demo.

Sau khi đăng nhập, ADMIN vào `/admin`, MANAGER vào `/manager`, STAFF vào `/staff/dashboard`, còn USER quay lại trang đang xem trước đó. Backend kiểm vai trò ở mọi API, kiểm chủ đơn và chi nhánh trong service. Route guard ở frontend chỉ dùng để điều hướng. Ma trận quyền đầy đủ nằm trong [roles-permissions.md](docs/02-domain/roles-permissions.md).

## Chức năng

### Khách hàng

| Màn hình | Đường dẫn | Làm được gì |
| --- | --- | --- |
| Trang chủ | `/` | Banner các phim đang chiếu, danh sách phim đang chiếu và sắp chiếu, lọc nhanh theo tên |
| Danh sách phim | `/movies` | Lọc theo từ khóa, trạng thái, độ tuổi (P, K, T13, T16, T18) và thể loại. Sắp xếp theo điểm đánh giá, ngày khởi chiếu hoặc thời lượng. Backend lọc và phân trang |
| Chi tiết phim | `/movie/:id` | Thông tin phim, trailer, suất chiếu gom theo ngày và rạp, đánh giá từ 1 đến 5 sao kèm bình luận |
| Lịch chiếu theo rạp | `/branches` | Dải 14 ngày theo giờ rạp, xem theo phim hoặc theo giờ, lọc theo buổi và tên phim, nhớ rạp xem gần nhất |
| Chọn ghế | `/showtime/:showtimeId/seats` | Sơ đồ ghế cập nhật theo thời gian thực, chọn ghế và bắp nước. Xem không cần đăng nhập, đặt vé thì cần |
| Thanh toán | `/booking/:bookingId/payment` | Đếm ngược theo hạn giữ ghế, áp hoặc bỏ mã khuyến mãi, chuyển sang VNPay. Trang kết quả chỉ hiện kết quả backend đã xác nhận |
| Vé của tôi | `/my-bookings` | Các tab Sắp tới, Đã xem, Hoàn tiền, Đã hủy, Tất cả. Tìm kiếm, mở vé QR, tải ảnh vé, hủy đơn chờ thanh toán, gửi yêu cầu hoàn tiền |
| Tài khoản | `/profile` | Thang hạng thành viên theo tổng chi tiêu, mã ưu đãi dùng được, sửa hồ sơ, đổi mật khẩu |
| Đăng nhập | `/login`, `/register`, `/forgot-password` | Đăng nhập bằng mật khẩu hoặc Google, đăng ký, đặt lại mật khẩu bằng OTP gửi qua email |

Sau khi thanh toán, khách nhận email vé có mã QR cho từng ghế.

### Nhân viên quầy

| Màn hình | Đường dẫn | Làm được gì |
| --- | --- | --- |
| Tổng quan ca | `/staff/dashboard` | Lịch chiếu hôm nay theo phòng, đơn cần xử lý, giao dịch gần đây, doanh thu, vé đã bán, vé đã soát, đối soát tiền mặt trong két. Tự làm mới mỗi 60 giây |
| Bán vé | `/staff/booking` | Bốn bước: chọn suất, chọn ghế (có nút chọn nhanh cụm ghế liền nhau), thêm bắp nước, thu tiền. Tìm khách theo SĐT hoặc email, khách chưa có tài khoản thì tạo tài khoản vãng lai. Thu tiền mặt kèm tính tiền thừa, hoặc hiện QR VNPay và tự kiểm tra trạng thái đơn mỗi 3 giây. In phiếu |
| Soát vé | `/staff/check-in` | Quét QR bằng camera, tải ảnh QR hoặc nhập mã đơn `BK-...`. Tra cứu đơn đã thanh toán trong ngày, xem lịch sử soát của phiên |
| Đơn đặt vé | `/staff/bookings` | Tìm và lọc đơn của chi nhánh, xem chi tiết, hủy đơn chờ, gửi yêu cầu hoàn thay khách cho đơn bán tại quầy, xuất Excel |
| Thông báo | `/staff/notifications` | Thông báo trong ứng dụng của nhân viên |

### Quản lý chi nhánh

| Màn hình | Đường dẫn | Làm được gì |
| --- | --- | --- |
| Tổng quan | `/manager` | Dashboard doanh thu và vận hành của chi nhánh, mặc định 30 ngày gần nhất |
| Suất chiếu | `/manager/showtimes` | Lịch suất theo phòng và ngày có vạch giờ hiện tại, chế độ danh sách. Tạo, sửa suất với định dạng 2D hoặc 3D và giá vé |
| Chi nhánh | `/manager/branches` | Sửa thông tin chi nhánh, quản lý phòng (STANDARD, IMAX, 4DX, ScreenX, Gold Class) và sơ đồ ghế (thường, VIP, đôi) |
| Nhân viên | `/manager/users` | Tạo, sửa, khóa, xóa tài khoản nhân viên của chi nhánh |
| Đơn đặt vé | `/manager/bookings` | Tìm, lọc, xem chi tiết đơn của chi nhánh, xuất Excel |
| Bắp nước | `/manager/foods` | Món, giá, tồn kho (có thể không giới hạn), ngưỡng cảnh báo sắp hết |
| Khuyến mãi | `/manager/promotions` | Mã giảm giá của chi nhánh. Xem được mã toàn hệ thống nhưng không sửa |
| Hoàn tiền | `/manager/refunds` | Duyệt hoặc từ chối yêu cầu hoàn, kiểm tra kết quả hoàn qua VNPay, xác nhận đã trả tiền mặt |
| Báo cáo | `/manager/revenue`, `/manager/operations` | Doanh thu lọc theo ngày, phim, nhân viên và phương thức thanh toán. Báo cáo vận hành theo ngày. Xuất XLSX |
| Nhật ký, thông báo | `/manager/audit-logs`, `/manager/notifications` | 100 thao tác gần nhất của chi nhánh, thông báo yêu cầu hoàn và món sắp hết |

### Quản trị viên

ADMIN dùng mọi màn của quản lý cho toàn chuỗi và lọc được theo chi nhánh ở danh sách đơn và báo cáo. Ngoài ra:

| Màn hình | Đường dẫn | Làm được gì |
| --- | --- | --- |
| Phim | `/admin/movies` | Thêm, sửa, xóa phim, chọn thể loại và đạo diễn, đặt phim công khai hoặc ẩn, tải poster và banner (JPG, PNG, WebP, tối đa 5 MB) |
| Chi nhánh | `/admin/branches` | Tạo và xóa chi nhánh. Chi nhánh còn dữ liệu thì không xóa được |
| Tài khoản | `/admin/users` | Tài khoản mọi vai trò, gán chi nhánh cho quản lý và nhân viên, khóa hoặc ngừng hoạt động tài khoản |
| Cấu hình | `/admin/settings` | Các tham số ở mục [Quy tắc nghiệp vụ](#quy-tắc-nghiệp-vụ), email và hotline hỗ trợ |
| Khu nhân viên | `/staff/*` | Bán vé và soát vé như nhân viên |

Danh sách chức năng và phạm vi hệ thống nằm trong [overview.md](docs/02-domain/overview.md). Mô tả kỹ từng màn hình nằm trong [frontend.md](docs/03-architecture/frontend.md#màn-hình-chính).

## Quy tắc nghiệp vụ

ADMIN chỉnh các tham số sau ở `/admin/settings` (bảng `system_settings`). Giá trị mới có hiệu lực từ request kế tiếp, không cần khởi động lại:

| Tham số | Mặc định | Ý nghĩa |
| --- | --- | --- |
| `booking.holdMinutes` | 6 phút | Thời gian giữ ghế cho đơn chờ thanh toán |
| `booking.maxTicketsPerTransaction` | 8 | Số vé tối đa trong một đơn |
| `booking.maxPendingPerUser` | 2 | Số đơn chờ thanh toán còn hạn tối đa của một khách |
| `refund.windowHours` | 24 giờ | Thời hạn gửi yêu cầu hoàn, tính từ lúc thanh toán |

Giá trị cố định trong code:

| Quy tắc | Giá trị |
| --- | --- |
| Khoảng đệm giữa hai suất cùng phòng | 15 phút |
| Quầy được bán tiếp sau giờ chiếu | 15 phút |
| Thời gian soát vé | Từ 60 phút trước giờ chiếu tới khi suất kết thúc |
| Số lượng tối đa mỗi món bắp nước | 50 |
| Ngưỡng báo sắp hết hàng mặc định | 10 |

Giá và khuyến mãi:

- Mọi ghế trong một suất có cùng giá vé của suất. Ghế VIP và ghế đôi chưa có giá riêng.
- Tổng tiền bằng tiền vé cộng bắp nước, trừ giảm giá. Mỗi đơn dùng tối đa một mã, tiền làm tròn xuống tới đồng.
- Mã khuyến mãi giảm theo phần trăm trên cả vé và bắp nước. Mã có thể giới hạn mức giảm tối đa, giá trị đơn tối thiểu, hạng thành viên tối thiểu, chi nhánh, thời gian hiệu lực và số lượt. Lượt dùng được giữ ngay khi tạo đơn và được trả lại nếu đơn không được thanh toán.
- Sau khi lấy URL VNPay, đơn không đổi được mã nữa vì số tiền đã được ký.

Hạng thành viên tính theo tổng chi tiêu của các đơn đã thanh toán và chưa hoàn, được tính lại sau mỗi lần thanh toán hoặc hoàn tiền nên có thể lên hoặc xuống:

| Hạng | Tổng chi tiêu tối thiểu |
| --- | --- |
| Đồng | 0 đ |
| Bạc | 500.000 đ |
| Vàng | 2.000.000 đ |
| Bạch Kim | 5.000.000 đ |

### Vòng đời đơn

```mermaid
stateDiagram-v2
    [*] --> PENDING: Tạo đơn online, hoặc đơn quầy chọn VNPay
    [*] --> COMPLETED: Đơn quầy thu tiền mặt
    PENDING --> COMPLETED: VNPay thành công, ghế còn giữ cho đơn
    PENDING --> CANCELLED: Hủy, hết hạn, suất bị hủy, hoặc VNPay báo thất bại
    PENDING --> REFUND_REQUESTED: VNPay thành công nhưng ghế đã mất
    CANCELLED --> REFUND_REQUESTED: VNPay thành công sau khi đơn đã hủy
    COMPLETED --> REFUND_REQUESTED: Gửi yêu cầu hoàn trong thời hạn
    REFUND_REQUESTED --> COMPLETED: Từ chối hoàn
    REFUND_REQUESTED --> REFUNDED: Hoàn tiền được xác nhận
    CANCELLED --> [*]
    REFUNDED --> [*]
```

- Khi tạo đơn, backend khóa các dòng vé trong MySQL theo thứ tự id, giữ ghế bằng khóa Redis có thời hạn, trừ tồn bắp nước và giữ lượt khuyến mãi trong cùng một transaction. Lỗi ở bất kỳ bước nào thì mọi thứ được hoàn lại như cũ.
- Đơn quầy thu tiền mặt hoàn tất ngay. Đơn online và đơn quầy chọn VNPay chờ thanh toán trong thời gian giữ ghế.
- VNPay báo thành công khi đơn đã hủy, ghế đã mất hoặc suất đã bị hủy thì đơn chuyển sang chờ hoàn tiền, không xuất vé.
- Vé `BOOKED` có mã QR dạng `CINEMAHUB|BOOKING=<mã đơn>|TICKET=<id vé>|SEAT=<mã ghế>`. Mã đơn có dạng `BK-YYYYMMDD-XXXXXXXX`.
- Khách gửi yêu cầu hoàn khi đơn đã thanh toán, chưa có vé nào được soát và còn trong thời hạn hoàn. Nhân viên được gửi thay khách cho đơn bán tại quầy. ADMIN hoặc MANAGER của chi nhánh duyệt. Hoàn tiền luôn hoàn toàn bộ đơn: đơn VNPay hoàn qua API của VNPay, đơn tiền mặt do người duyệt xác nhận đã trả.

Chi tiết nằm trong [booking-lifecycle.md](docs/02-domain/booking-lifecycle.md), [payment-refund.md](docs/02-domain/payment-refund.md) và [promotion-membership.md](docs/02-domain/promotion-membership.md).

### Công việc tự động

| Công việc | Chu kỳ | Tác dụng |
| --- | --- | --- |
| Dọn đơn hết hạn | 120 giây | Hủy đơn chờ thanh toán quá hạn, trả ghế, tồn bắp nước và lượt khuyến mãi |
| Đóng suất chiếu | 5 phút | Chuyển suất đang mở đã qua giờ kết thúc sang trạng thái đã đóng |
| Cập nhật trạng thái phim | Mỗi giờ | Phim sắp chiếu chuyển sang đang chiếu khi tới ngày khởi chiếu, chuyển sang ngừng chiếu khi qua ngày kết thúc |
| Đối soát chi tiêu | 03:00 hằng ngày | So tổng chi tiêu của từng khách với các đơn đã cộng, ghi cảnh báo vào log nếu lệch |

## Kiến trúc

```mermaid
flowchart LR
    subgraph Client["Trình duyệt"]
        SPA["SPA React 19<br/>Vite, React Router"]
    end

    subgraph Server["Backend Spring Boot 3.4 (:8081/api)"]
        REST["REST controller"]
        WS["STOMP broker<br/>/ws, /topic"]
        SVC["Service, policy,<br/>transaction"]
        JOB["Scheduled job"]
    end

    DB[("MySQL 8<br/>schema cinema")]
    R[("Redis<br/>JWT, OTP, giữ ghế")]
    VNP["VNPay sandbox"]
    GG["Google OAuth2"]
    SMTP["Gmail SMTP"]

    SPA -- "HTTPS JSON, Bearer JWT" --> REST
    SPA <-- "SockJS + STOMP" --> WS
    REST --> SVC
    JOB --> SVC
    SVC -- "JPA, JDBC" --> DB
    SVC -- "Lua, SET NX" --> R
    SVC -- "Phát trạng thái ghế" --> WS
    SPA -- "Chuyển trang thanh toán" --> VNP
    VNP -- "IPN" --> REST
    VNP -- "Return URL" --> SPA
    SVC -- "querydr, refund" --> VNP
    SPA -- "Đăng nhập Google" --> GG
    GG -- "Callback code" --> REST
    SVC -- "OTP, vé QR" --> SMTP
```

Frontend là một SPA React gọi thẳng backend qua REST, không qua proxy. Backend Spring Boot là nơi duy nhất quyết định quyền, giá, trạng thái ghế và tiền. Frontend chỉ hiển thị giá trị backend trả về.

| Kênh | Giao thức | Điểm vào |
| --- | --- | --- |
| Frontend gọi backend | HTTP JSON, header `Authorization: Bearer <access token>` | `http://localhost:8081/api/v1` |
| Backend đẩy trạng thái ghế | STOMP qua SockJS, chỉ chiều từ server xuống | `/api/ws`, topic `/topic/showtime/{showtimeId}/seats` |
| VNPay báo kết quả | IPN do máy chủ VNPay gọi, return URL khi trình duyệt quay về | `/api/v1/vnpay/ipn`, `/payment/vnpay-return` |
| Đăng nhập Google | OAuth2 authorization code | `/api/login/oauth2/code/google` |

Backend chia theo tầng. `controller` nhận request và kiểm vai trò bằng `@PreAuthorize`. `service` chứa nghiệp vụ, transaction và quy tắc chủ đơn, chi nhánh. `repository` truy vấn bằng Spring Data JPA, khóa dòng bằng `SELECT ... FOR UPDATE`. `mapper` (MapStruct) dựng DTO bên trong transaction vì Open Session in View đã tắt. Phần đặt vé tách thành nhiều service: `BookingCheckoutService` tạo đơn, `BookingCommandService` hủy đơn, áp mã và gửi yêu cầu hoàn, `BookingQueryService` đọc đơn, `BookingRefundService` duyệt hoàn, `BookingPricingService` tính giá, `BookingReleaseService` là nơi duy nhất trả ghế, tồn bắp nước và lượt khuyến mãi. Các thao tác ra ngoài như phát sự kiện ghế, nhả khóa Redis và gửi email đều chạy sau khi transaction commit.

Redis chỉ giữ trạng thái ngắn hạn có TTL, không dùng làm cache:

| Key | Dùng cho | TTL |
| --- | --- | --- |
| `auth:refresh:active:{jti}` | Phiên refresh token còn hiệu lực, mỗi token chỉ dùng được một lần | Tới khi refresh token hết hạn (30 ngày) |
| `auth:access:revoked:{jti}` | Access token đã đăng xuất | Tới khi access token hết hạn (30 phút) |
| `otp:code:{email}`, `otp:limit:{email}` | OTP quên mật khẩu và giới hạn 5 lần gửi | 5 phút, 1 phút |
| `seat_hold:{showtimeId}:{seatId}` | Ghế đang giữ cho một đơn, chỉ đơn sở hữu mới xóa được | Bằng thời gian giữ ghế |

Mọi mốc thời gian nghiệp vụ dùng giờ rạp `Asia/Ho_Chi_Minh`. Backend inject một `Clock` duy nhất, kết nối MySQL đặt `time_zone = '+07:00'`, frontend đọc giờ qua `src/utils/cinemaTime.js` thay vì `new Date(chuỗi)`.

### Quyết định thiết kế

| ADR | Quyết định |
| --- | --- |
| [0001](docs/08-decisions/0001-refresh-token-redis-single-use.md) | Refresh token lưu trong Redis và chỉ dùng được một lần. Đăng xuất thu hồi luôn access token |
| [0002](docs/08-decisions/0002-seat-hold-redis-and-db-lock.md) | Giữ ghế bằng khóa dòng MySQL kết hợp khóa Redis có thời hạn, nên không bán trùng ghế kể cả khi Redis lỗi |
| [0003](docs/08-decisions/0003-separate-payment-from-booking.md) | Tách `Payment` khỏi `Booking` thành quan hệ một-một |
| [0004](docs/08-decisions/0004-disable-open-session-in-view.md) | Tắt Open Session in View, mọi truy cập quan hệ lazy nằm trong transaction của service |
| [0005](docs/08-decisions/0005-flyway-owns-schema.md) | Flyway quản lý schema, Hibernate chỉ kiểm tra entity khớp schema |
| [0006](docs/08-decisions/0006-refund-commit-before-gateway.md) | Hoàn tiền VNPay ghi lần thử vào database trước khi gọi cổng. Timeout thì chỉ truy vấn lại, không gửi lệnh hoàn lần hai |
| [0007](docs/08-decisions/0007-room-technology-vs-screening-format.md) | Tách công nghệ phòng (IMAX, 4DX...) khỏi định dạng chiếu 2D, 3D của từng suất |

Chi tiết kiến trúc nằm trong [overview.md](docs/03-architecture/overview.md), [backend.md](docs/03-architecture/backend.md) và [frontend.md](docs/03-architecture/frontend.md).

## Công nghệ

| Phần | Công nghệ |
| --- | --- |
| Frontend | React 19, Vite 8, React Router 7, Axios, `@stomp/stompjs` và `sockjs-client`, Recharts, Framer Motion, Lucide React, React Toastify, jsQR, `qrcode.react`, `html-to-image`, `write-excel-file`. JavaScript và CSS thuần, không dùng TypeScript hay Tailwind |
| Backend | Java 21, Spring Boot 3.4.0 (Web, Security, OAuth2 Client, OAuth2 Resource Server, Data JPA, Data Redis, WebSocket, Mail, Validation), Nimbus JOSE cho JWT HS512, MapStruct 1.5.5, Lombok, Flyway, ZXing 3.5.3 để tạo mã QR |
| Dữ liệu | MySQL 8.0.16 trở lên (schema `cinema`, InnoDB, `utf8mb4`), Redis 6 trở lên |
| Tích hợp | VNPay sandbox API 2.1.0, Google OAuth2 và OpenID Connect, Gmail SMTP |
| Kiểm thử | JUnit 5, Mockito, AssertJ, MockMvc và H2 chế độ MySQL cho backend, `node:test` cho frontend |
| Chất lượng code, CI | Spotless kiểm tra import thừa trong Java, ESLint 9, script kiểm mã màu và luật giao diện khu vận hành, GitHub Actions |

## Cấu trúc thư mục

```text
TTCS_N9_D23CN/
├── backend/                       API Spring Boot, chạy bằng Maven Wrapper
│   ├── src/main/java/com/ltweb/backend/
│   │   ├── controller/            REST controller, kiểm vai trò bằng @PreAuthorize
│   │   ├── service/               Nghiệp vụ, transaction, quyền chủ đơn và chi nhánh
│   │   ├── repository/            Spring Data JPA, truy vấn khóa dòng, tìm kiếm bằng Criteria
│   │   ├── entity/, enums/        Entity JPA, enum lưu dạng chuỗi
│   │   ├── dto/, mapper/          Hợp đồng JSON với frontend, MapStruct
│   │   ├── config/                Security, JWT, OAuth2, Redis, WebSocket, Clock, seed demo
│   │   ├── job/, event/           Job định kỳ, sự kiện sau thanh toán
│   │   └── exception/, util/      Mã lỗi, xử lý lỗi chung, ký VNPay, mã QR
│   ├── src/main/resources/
│   │   ├── application.yaml       Cấu hình, đọc thêm backend/.env
│   │   └── db/migration/          Migration Flyway V1 tới V7
│   ├── src/test/java/             Test JUnit, không cần MySQL và Redis
│   ├── scripts/demo-seed.mjs      Bổ sung dữ liệu demo qua API và SQL
│   └── seed-data.ps1              Xóa và tạo lại dữ liệu demo
├── frontend/                      SPA React build bằng Vite
│   ├── src/
│   │   ├── api/                   Axios client, gắn token, làm mới token, các nhóm API
│   │   ├── context/               Trạng thái đăng nhập, trang mặc định theo vai trò
│   │   ├── pages/                 Trang khách, Staff/ cho quầy, Admin/ cho quản lý và quản trị
│   │   ├── components/            Common/ dùng chung, Ops/ là design system khu vận hành
│   │   ├── styles/                Design token, CSS khu vận hành
│   │   └── utils/                 Giờ rạp, định dạng tiền và ngày, nhãn trạng thái
│   ├── tests/                     Test node:test
│   └── scripts/                   Kiểm mã màu và luật giao diện khu vận hành
├── docs/                          Tài liệu dự án
├── .github/                       CI frontend, mẫu mô tả pull request
├── .claude/, .codex/, .agents/    Hook, rule và skill cho AI agent
└── AGENTS.md                      Lệnh, quy tắc bắt buộc và bản đồ code cho AI agent
```

Lệnh Maven chạy trong `backend/`, lệnh npm chạy trong `frontend/`.

## Cơ sở dữ liệu

MySQL 8, schema `cinema`, mọi bảng dùng InnoDB và `utf8mb4_unicode_ci`, khóa chính luôn là `id`. Flyway tạo và nâng cấp schema khi backend khởi động, Hibernate chỉ kiểm tra entity khớp schema (`ddl-auto: validate`).

| Nhóm | Bảng |
| --- | --- |
| Rạp | `branches`, `rooms`, `seats` |
| Phim | `movies`, `genres`, `movie_genres`, `directors`, `movie_ratings` |
| Suất chiếu và vé | `showtimes`, `tickets` |
| Đơn và thanh toán | `bookings`, `booking_foods`, `payments`, `payment_events` |
| Bán hàng | `foods`, `promotions` |
| Người dùng và vận hành | `users`, `notifications`, `notification_reads`, `audit_logs`, `system_settings` |

Quan hệ chính:

- Chi nhánh có nhiều phòng. Phòng có nhiều ghế và nhiều suất chiếu.
- Khi tạo suất, backend tạo sẵn một vé cho mỗi ghế của phòng. Một đơn giữ hoặc mua một số vé của cùng một suất.
- Mỗi đơn có đúng một bản ghi `payments`. Mọi callback VNPay và mọi lần gửi hoặc truy vấn hoàn tiền được ghi thêm vào `payment_events`.
- Đơn bán tại quầy lưu người bán ở `bookings.booked_staff`. Vé đã soát lưu người soát ở `tickets.checked_in_by`.
- Nhân viên, món bắp nước và mã khuyến mãi có thể gắn với một chi nhánh.

| Migration | Nội dung |
| --- | --- |
| V1 | Toàn bộ schema cho database rỗng |
| V2 | Đưa database có từ trước Flyway về đúng V1 |
| V3 | Cột tiền thành `DECIMAL(15,2)`, thêm CHECK cho trạng thái thanh toán |
| V4 | Bảng `notification_reads`, trạng thái đã đọc lưu theo từng người |
| V5 | Bảng nhật ký `payment_events` |
| V6 | Tính lại sức chứa phòng theo số ghế thật |
| V7 | Thêm `REFUND_REQUESTED` vào nhật ký thao tác |

Đổi schema bằng một file mới `V{n}__mo_ta.sql`, không sửa migration đã phát hành và không bật `ddl-auto: update`. ERD, từ điển dữ liệu và quy tắc migration nằm trong [erd.md](docs/05-database/erd.md), [data-dictionary.md](docs/05-database/data-dictionary.md) và [migrations.md](docs/05-database/migrations.md).

## API

Base URL là `http://localhost:8081/api/v1`. Dự án chưa có Swagger, danh mục endpoint đầy đủ kèm quyền nằm trong [endpoints.md](docs/04-api/endpoints.md).

Phần lớn endpoint trả về dạng:

```json
{ "code": 200, "message": "Booking cancelled successfully!", "result": {} }
```

Lỗi trả HTTP status tương ứng:

```json
{
  "code": 400,
  "error": "Bad Request",
  "message": "One or more selected tickets are not available",
  "timestamp": "2026-11-21T12:00:00.000+00:00",
  "path": "/api/v1/bookings"
}
```

Access token sống 30 phút, refresh token sống 30 ngày, cả hai ký HS512. Request cần đăng nhập gửi header `Authorization: Bearer <access token>`. Thiếu hoặc sai token trả 401, đủ token nhưng không đủ quyền trả 403. Frontend tự làm mới token khi gặp 401 và gộp nhiều request lỗi cùng lúc vào một lần làm mới.

| Nhóm | Endpoint chính |
| --- | --- |
| Xác thực, tài khoản | `POST /auth/login`, `/auth/refresh`, `/auth/logout`, `/auth/forgot-password`, `/auth/reset-password`, `POST /auth/register`, `GET /api/oauth2/authorization/google`, `/users`, `/users/me` |
| Phim | `/movies`, `GET /movies/catalog`, `/movies/{id}/ratings/me`, `GET /movies/{id}/ratings`, `POST /movies/media`, `/genres`, `/directors` |
| Rạp | `/branches`, `/rooms`, `/seats`, `PUT /rooms/{roomId}/seat-layout` |
| Suất chiếu, vé | `/showtimes`, `GET /branches/{branchId}/schedule?date=`, `GET /showtimes/{showtimeId}/seat-map`, `POST /tickets/check-in`, `POST /tickets/check-in/qr-image` |
| Đặt vé | `POST /bookings`, `POST /staff/bookings`, `GET /bookings`, `GET /users/me/bookings`, `POST /bookings/{id}/cancel`, `PUT/DELETE /bookings/{id}/promotion`, `POST /bookings/{id}/refund-requests`, `POST /bookings/{id}/refund-decision` |
| Bắp nước, khuyến mãi | `/foods`, `/promotions`, `GET /promotions/available`, `POST /promotions/validate` |
| VNPay | `POST /vnpay/payment-url`, `GET /vnpay/return`, `GET /vnpay/ipn`, `POST /vnpay/transaction-query`, `POST /vnpay/refund` |
| Vận hành, báo cáo | `GET /staff/dashboard`, `/admin/analytics/dashboard`, `/admin/reports/operations`, `/admin/reports/revenue`, `/admin/reports/*.xlsx`, `/notifications`, `/admin/audit-logs`, `/admin/settings` |
| WebSocket | SockJS `/api/ws`, topic `/topic/showtime/{showtimeId}/seats` |

Quy ước chung như phân trang, kiểu ngày giờ và bảng mã lỗi nằm trong [conventions.md](docs/04-api/conventions.md). Cách cập nhật ghế realtime nằm trong [realtime.md](docs/04-api/realtime.md).

## Cài đặt và chạy

### Yêu cầu

| Phần mềm | Phiên bản | Ghi chú |
| --- | --- | --- |
| JDK | 21 | `JAVA_HOME` phải trỏ tới JDK 21. Không cần cài Maven vì backend có Maven Wrapper |
| Node.js | 20.19+ hoặc 22.12+ | Vite 8 yêu cầu mức này |
| MySQL | 8.0.16 trở lên | Migration dùng ràng buộc `CHECK` |
| Redis | 6 trở lên, khuyến nghị 7 | Redis không có bản chính thức cho Windows, chạy bằng Docker hoặc WSL |
| Git | Bản bất kỳ | Clone đầy đủ lịch sử, không dùng `--depth 1`. Spotless chạy cả khi khởi động backend bằng Maven và cần commit gốc trong lịch sử |

Nếu chưa cài MySQL và Redis, có thể chạy bằng Docker. Thay `<mat_khau>` và điền cùng giá trị vào `SPRING_DATASOURCE_PASSWORD`:

```powershell
docker run -d --name movieptit-mysql -p 127.0.0.1:3306:3306 `
  -e MYSQL_ROOT_PASSWORD=<mat_khau> -e MYSQL_DATABASE=cinema `
  mysql:8.4 --character-set-server=utf8mb4 --collation-server=utf8mb4_unicode_ci
docker run -d --name movieptit-redis -p 127.0.0.1:6379:6379 redis:7
```

Cách cài từng phần mềm trên Windows và macOS nằm trong [requirements.md](docs/01-getting-started/requirements.md).

### Các bước

1. Ở gốc repo, tạo schema, tạo file `.env` từ mẫu và sinh khóa JWT. Container MySQL ở trên đã tạo sẵn schema `cinema`, khi đó bỏ qua lệnh `mysql`.

   ```powershell
   mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS cinema CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci"
   foreach ($p in 'backend','frontend') { if (-not (Test-Path "$p/.env")) { Copy-Item "$p/.env.example" "$p/.env" } }
   node -e "console.log(require('crypto').randomBytes(64).toString('base64'))"
   ```

2. Trong `backend/.env`, điền mật khẩu MySQL vào `SPRING_DATASOURCE_PASSWORD` và dán chuỗi vừa sinh vào `JWT_SECRET_KEY`. Giá trị mẫu của `JWT_SECRET_KEY` ngắn hơn 64 byte nên không ký được token HS512. Biến của Gmail, VNPay và Google giữ giá trị mẫu nếu chưa thử các luồng đó. Xem [Biến môi trường](#biến-môi-trường).

3. Chạy backend ở cổng 8081 và bật seed dữ liệu demo:

   ```powershell
   cd backend
   $env:SPRING_PROFILES_ACTIVE = "dev"; $env:APP_DEMO_SEED_ENABLED = "true"
   .\mvnw.cmd spring-boot:run
   ```

   Backend sẵn sàng khi log có `Started BackendApplication`. Ở lần chạy đầu, Flyway áp dụng V1 tới V7 để tạo toàn bộ bảng. Seed tạo tài khoản demo, bốn chi nhánh có phòng và ghế, phim, bắp nước, suất chiếu từ hôm nay tới 14 ngày sau và một số đơn mẫu.

4. Mở terminal thứ hai ở gốc repo và chạy frontend ở cổng 5173:

   ```powershell
   cd frontend
   npm ci
   npm run dev
   ```

5. Mở `http://localhost:5173` và đăng nhập bằng một [tài khoản demo](#vai-trò-và-tài-khoản-demo).

Seed chỉ dùng cho database demo. Chạy lại không tạo trùng dữ liệu, nhưng mỗi lần chạy đều xóa các suất chiếu đã kết thúc hơn 30 ngày cùng đơn và vé của chúng. Lần sau không cần seed thì mở terminal mới, hoặc chạy `Remove-Item Env:APP_DEMO_SEED_ENABLED`.

Trên Linux/macOS, tạo `.env` bằng `cp -n backend/.env.example backend/.env` (tương tự với `frontend/`) và chạy backend bằng `SPRING_PROFILES_ACTIVE=dev APP_DEMO_SEED_ENABLED=true sh ./mvnw spring-boot:run`.

### Kiểm tra sau khi chạy

| Kiểm tra | Cách làm | Kết quả đúng |
| --- | --- | --- |
| API công khai | `Invoke-RestMethod http://localhost:8081/api/v1/movies?status=NOW_SHOWING` | JSON có `code: 200` và mảng `result` |
| Đăng nhập | Đăng nhập lần lượt bằng các tài khoản demo | Mỗi vai trò vào đúng khu làm việc |
| Realtime | Mở cùng một màn chọn ghế ở hai tab, đặt ghế ở tab thứ nhất | Tab thứ hai thấy ghế đổi trạng thái mà không cần tải lại |
| Redis | `redis-cli keys "seat_hold:*"` sau khi tạo đơn | Có key giữ ghế với TTL khoảng 6 phút |

### Build

| Mục đích | Lệnh |
| --- | --- |
| Đóng gói backend | `.\mvnw.cmd -DskipTests package` trong `backend/`, tạo `target/backend-0.0.1-SNAPSHOT.jar` |
| Build frontend | `npm run build` trong `frontend/`, tạo `frontend/dist/` |
| Xem thử bản build frontend | `npm run preview` trong `frontend/` |

Các bước đầy đủ nằm trong [run-local.md](docs/01-getting-started/run-local.md).

## Biến môi trường

Backend đọc `backend/.env`, tạo từ `backend/.env.example`. Biến môi trường của hệ điều hành ghi đè giá trị trong file. File `.env` đã nằm trong `.gitignore`, không commit.

| Biến | Bắt buộc | Mặc định | Ý nghĩa |
| --- | --- | --- | --- |
| `SPRING_DATASOURCE_PASSWORD` | Có | | Mật khẩu MySQL |
| `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` | Không | `jdbc:mysql://localhost:3306/cinema`, `root` | Địa chỉ và user MySQL |
| `SPRING_DATA_REDIS_HOST`, `SPRING_DATA_REDIS_PORT` | Không | `localhost`, `6379` | Địa chỉ Redis |
| `JWT_SECRET_KEY` | Có | | Khóa ký JWT HS512, tối thiểu 64 byte. Đổi khóa làm mọi token cũ mất hiệu lực |
| `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD` | Có, giá trị giả cũng được | | Tài khoản Gmail gửi OTP và vé, dùng App Password |
| `VNPAY_TMN_CODE`, `VNPAY_SECRET_KEY` | Có, giá trị giả cũng được | | Mã merchant và khóa ký VNPay sandbox |
| `VNPAY_RETURN_URL` | Không | `http://localhost:5173/payment/vnpay-return` | Trang frontend nhận kết quả thanh toán |
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | Khi dùng đăng nhập Google | | OAuth client của Google |
| `APP_OAUTH2_SUCCESS_URL`, `APP_OAUTH2_FAILURE_URL` | Không | `http://localhost:5173/oauth2/callback`, `http://localhost:5173/login` | Trang frontend nhận kết quả đăng nhập Google |
| `APP_CORS_ALLOWED_ORIGINS` | Không | `localhost` và `127.0.0.1` ở cổng 5173, 5174, 3000 | Origin được gọi API và mở WebSocket, cách nhau bằng dấu phẩy |
| `SERVER_PORT` | Không | `8081` | Cổng backend. Đổi thì sửa cả `VITE_API_BASE_URL` |
| `APP_MOVIE_MEDIA_DIRECTORY` | Không | `uploads/movies` | Thư mục lưu poster và banner tải lên |
| `SPRING_JPA_SHOW_SQL` | Không | `false` | In câu SQL ra log khi debug |
| `SPRING_PROFILES_ACTIVE` | Không | trống | Đặt `dev` khi cần seed hoặc API dọn dữ liệu demo. Profile `prod` chặn cả hai |
| `APP_DEMO_SEED_ENABLED`, `APP_MAINTENANCE_CLEANUP_ENABLED` | Không | `false` | Bật seed lúc khởi động, bật API xóa và tạo lại dữ liệu demo |

Thiếu biến bắt buộc thì backend dừng khi khởi động với lỗi `Could not resolve placeholder`. Biến nào chưa cần thử thì điền giá trị giả, luồng dùng dịch vụ đó sẽ báo lỗi khi được gọi.

Frontend đọc `frontend/.env` khi Vite khởi động. Biến duy nhất là `VITE_API_BASE_URL`, mặc định `http://localhost:8081/api`, phải có hậu tố `/api`. Axios tự thêm `/v1` khi gọi REST. Mọi biến `VITE_*` nằm trong bundle nên không đặt bí mật ở frontend.

Danh sách đầy đủ nằm trong [configuration.md](docs/01-getting-started/configuration.md).

## Tích hợp VNPay, Google và Gmail

| Dịch vụ | Cần làm | Lưu ý khi chạy local |
| --- | --- | --- |
| VNPay sandbox | Đăng ký merchant thử tại `https://sandbox.vnpayment.vn/devreg/`, điền Terminal ID vào `VNPAY_TMN_CODE` và Secret Key vào `VNPAY_SECRET_KEY` | VNPay không gọi IPN tới `localhost` được. Return URL đi qua cùng hàm xử lý với IPN nên đủ cho phần lớn kịch bản. Muốn thử đúng đường IPN thì mở tunnel tới cổng 8081 |
| Google OAuth2 | Tạo OAuth client loại Web application, thêm redirect URI `http://localhost:8081/api/login/oauth2/code/google`, điền `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | Khi ứng dụng Google ở chế độ Testing, thêm tài khoản thử vào Test users |
| Gmail SMTP | Bật xác minh 2 bước, tạo App Password, điền `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD` | Muốn xem nội dung mail mà không gửi thật thì dùng Mailpit |

Thẻ test của VNPay sandbox, ngân hàng NCB:

| Trường | Giá trị |
| --- | --- |
| Số thẻ | `9704198526191432198` |
| Tên chủ thẻ | `NGUYEN VAN A` |
| Ngày phát hành | `07/15` |
| OTP | `123456` |

Bấm "Hủy giao dịch" trên trang VNPay để thử thanh toán thất bại. Trên localhost, return URL chỉ mở được trên chính máy chạy frontend, nên khi thử VNPay ở quầy hãy mở cổng thanh toán trên máy đó thay vì quét QR bằng điện thoại. Tài khoản demo `user` có email cài sẵn trong seed, đổi email này trước khi thử nếu không muốn mail vé tới hộp thư thật.

Chi tiết nằm trong [vnpay.md](docs/06-integrations/vnpay.md), [google-oauth.md](docs/06-integrations/google-oauth.md) và [email.md](docs/06-integrations/email.md).

## Dữ liệu demo

> [!WARNING]
> Mọi cách nạp dữ liệu dưới đây đều ghi hoặc xóa dữ liệu. Chỉ chạy trên database demo riêng đã sao lưu, không chạy trên database có dữ liệu thật.

| Cách | Xóa dữ liệu | Dùng khi | Cách chạy |
| --- | --- | --- | --- |
| Seed khi khởi động | Xóa suất chiếu đã kết thúc hơn 30 ngày cùng đơn và vé của chúng | Cần dữ liệu tối thiểu để đăng nhập và đặt vé | Chạy backend với `SPRING_PROFILES_ACTIVE=dev` và `APP_DEMO_SEED_ENABLED=true` |
| `backend/seed-data.ps1` | Xóa phần lớn bảng rồi tạo lại | Muốn đưa database demo về trạng thái ban đầu | Chạy backend với profile `dev` và `APP_MAINTENANCE_CLEANUP_ENABLED=true`, rồi chạy `powershell -ExecutionPolicy Bypass -File .\seed-data.ps1` trong `backend/` |
| `backend/scripts/demo-seed.mjs` | Không, chỉ bổ sung | Cần nhiều phim, suất, đơn và yêu cầu hoàn để thuyết trình hoặc chụp ảnh báo cáo | Backend đang chạy, có MySQL client, chạy `node scripts/demo-seed.mjs --yes-demo-db` trong `backend/` |

Bốn chi nhánh mẫu là `CN-HCM-01`, `CN-HCM-02`, `CN-HN-01` và `CN-DN-01`. Seed không đổi mật khẩu của tài khoản đã tồn tại. Phạm vi xóa của từng cách nằm trong [demo-data.md](docs/01-getting-started/demo-data.md).

## Kiểm thử

| Việc | Backend (trong `backend/`) | Frontend (trong `frontend/`) |
| --- | --- | --- |
| Chạy toàn bộ test | `.\mvnw.cmd test` (gồm Spotless) | `node --experimental-vm-modules --test tests/*.test.mjs` |
| Chạy một phần | `.\mvnw.cmd "-Dtest=JwtSecurityTest" test` | `node --experimental-vm-modules --test tests/cinemaTime.test.mjs` |
| Lint, định dạng | `.\mvnw.cmd spotless:apply` | `npm run lint` (ESLint, `lint:tokens`, `lint:ops`) |

Test frontend về giờ rạp nên chạy thêm với múi giờ khác, ví dụ `$env:TZ = "UTC"` trên PowerShell hoặc `TZ=UTC` trên bash, để chắc kết quả không phụ thuộc múi giờ của máy.

Phần có test tự động:

- Backend: test dựng service thật và giả lập repository, Redis, cổng VNPay. Các nhóm được kiểm gồm bảo mật và JWT, tạo đơn và giữ ghế, thanh toán và hoàn tiền VNPay, soát vé, danh mục phim và suất chiếu, báo cáo, ràng buộc dữ liệu. `RepositoryQueryValidationTest` kiểm mọi truy vấn JPQL. `ReadEndpointsSmokeTest` khởi động cả ứng dụng trên H2 và gọi mọi API GET với từng vai trò. Test không cần MySQL hay Redis, trừ `PaymentPersistenceIntegrationTest` chỉ chạy khi trỏ tới một bản sao MySQL.
- Frontend: Axios client và làm mới token, giờ rạp, phân loại vé, quản lý đơn, hồ sơ, hạng thành viên, lịch chiếu, danh mục phim, menu và luật giao diện khu vận hành.

Kiểm thử tay theo kịch bản của từng vai trò trong [test-cases](docs/09-report/test-cases/): realtime giữa hai tab, VNPay sandbox, đăng nhập Google, quên mật khẩu, bán vé tại quầy, soát vé, hoàn tiền.

GitHub Actions chạy `npm run lint`, test frontend (thêm một lượt với `TZ=UTC`) và `npm run build` cho mọi pull request có đổi `frontend/`. Backend chưa có CI, nên chạy `.\mvnw.cmd test` ở máy trước khi mở pull request. Chi tiết nằm trong [testing.md](docs/07-development/testing.md).

## Lỗi thường gặp

| Triệu chứng | Cách sửa |
| --- | --- |
| `Could not resolve placeholder 'JWT_SECRET_KEY'` hoặc biến khác | Điền đủ biến bắt buộc trong `backend/.env`, dùng giá trị giả cho dịch vụ chưa cần thử |
| Đăng nhập trả 500 "Failed to sign JWT token" | `JWT_SECRET_KEY` ngắn hơn 64 byte. Sinh khóa mới theo bước 1 rồi khởi động lại backend |
| `Unknown database 'cinema'` | Chạy lệnh `CREATE DATABASE` ở bước 1 |
| `Connection refused: localhost:6379` | Redis chưa chạy. Kiểm tra bằng `redis-cli ping` |
| `invalid target release: 21` | Maven đang dùng JDK cũ. Đặt `JAVA_HOME` về JDK 21 rồi mở terminal mới |
| Maven dừng ở `spotless:check` | Chạy `.\mvnw.cmd spotless:apply`. Nếu báo thiếu commit `ratchetFrom` thì clone lại không dùng `--depth`, hoặc chạy `git fetch --unshallow` |
| `Migration checksum mismatch` | Một migration đã chạy bị sửa. Hoàn lại nội dung file, đưa thay đổi vào migration mới |
| DevTools báo `blocked by CORS policy` | Chạy frontend ở cổng 5173, 5174 hoặc 3000, hoặc thêm origin vào `APP_CORS_ALLOWED_ORIGINS` |
| Mọi API trả 404 | `VITE_API_BASE_URL` thiếu hậu tố `/api`. Sửa rồi khởi động lại Vite |
| Đăng nhập xong bị đẩy về `/login` liên tục | Refresh token không còn hợp lệ, thường sau khi đổi `JWT_SECRET_KEY` hoặc xóa Redis. Xóa `accessToken`, `refreshToken` trong localStorage rồi đăng nhập lại |
| Trang VNPay báo "Sai chữ ký" | Sao chép lại `VNPAY_TMN_CODE`, `VNPAY_SECRET_KEY` từ email sandbox, bỏ khoảng trắng thừa |
| Google báo `redirect_uri_mismatch` | Thêm đúng `http://localhost:8081/api/login/oauth2/code/google` vào Authorized redirect URIs |

Danh sách đầy đủ nằm trong [troubleshooting.md](docs/01-getting-started/troubleshooting.md).

## Hạn chế và hướng phát triển

Hệ thống chưa làm:

- Giá vé theo loại ghế. Ghế VIP và ghế đôi cùng giá với ghế thường của suất.
- Hoàn một phần đơn, đổi vé sang suất khác, hoàn tự động cho phương thức khác VNPay.
- Ca làm việc, bàn giao ca, chấm công, trang quản lý kho và lịch sử nhập xuất kho.
- Thông báo đẩy qua điện thoại hay SMS. Thông báo chỉ hiện trong ứng dụng, vé gửi qua email.

Hạn chế đã biết:

- Sơ đồ ghế ở trang khách và màn quầy chưa phân biệt ghế VIP, ghế đôi.
- Trang chọn ghế không tải lại sơ đồ khi WebSocket kết nối lại, nên sự kiện phát ra lúc mất kết nối bị bỏ lỡ.
- Danh sách bắp nước ở trang khách chưa lọc theo chi nhánh của suất. Chọn món của chi nhánh khác sẽ bị từ chối khi đặt.
- MANAGER được soát vé ở backend nhưng giao diện chưa có trang soát vé cho vai trò này.
- Đăng xuất chỉ kết thúc phiên hiện tại, chưa có chức năng đăng xuất mọi thiết bị. Token nằm trong localStorage.
- Broker STOMP chạy trong bộ nhớ của backend, nên chạy nhiều bản backend cần chuyển sang broker ngoài.

Hướng phát triển: giá vé theo loại ghế, đồng bộ lại sơ đồ ghế khi kết nối lại, lọc bắp nước theo chi nhánh ở trang khách, CI chạy test backend, đăng xuất mọi thiết bị, broker STOMP ngoài. Nguồn: [overview.md](docs/02-domain/overview.md#phạm-vi), [booking-lifecycle.md](docs/02-domain/booking-lifecycle.md#hạn-chế-đã-biết), [bao-cao.md](docs/09-report/bao-cao.md#chương-6-kết-luận).

## Quy trình làm việc

| Nhánh | Tách từ | Merge về | Dùng cho |
| --- | --- | --- | --- |
| `main` | | | Bản ổn định, có tag phiên bản |
| `dev` | `main` | | Nhánh tích hợp các thay đổi đang phát triển |
| `feature/<tên>` hoặc `feat/<tên>` | `dev` | `dev` | Tính năng mới |
| `bugfix/<tên>` hoặc `fix/<tên>` | `dev` | `dev` | Sửa lỗi trong lúc phát triển |
| `docs/`, `chore/`, `ci/`, `refactor/`, `test/`... | `dev` | `dev` | Việc khác, đặt theo type commit |
| `release/<x.y.z>` | `dev` | `main` và `dev` | Chuẩn bị phát hành |
| `hotfix/<tên>` | `main` | `main` và `dev` | Sửa lỗi khẩn trên bản đã phát hành |

- Tên nhánh viết tiếng Anh, chữ thường, kebab-case. Commit theo Conventional Commits với các type `feat`, `fix`, `refactor`, `perf`, `test`, `docs`, `build`, `ci`, `chore`, ví dụ `fix(auth): end the refresh session on logout`.
- Không commit hay push thẳng vào `main` và `dev`. Mọi thay đổi đi qua pull request vào `dev`, mô tả theo mẫu trong [.github/pull_request_template.md](.github/pull_request_template.md).
- Pull request chỉ được merge khi CI xanh và có ít nhất một thành viên khác duyệt. Trước khi mở, chạy test backend, `npm run lint`, `npm run build` và test frontend. Đổi setup, schema, API hay nghiệp vụ thì cập nhật file tương ứng trong `docs/` cùng commit.
- Không commit `.env`, bí mật, `target/`, `dist/`, `node_modules/`, `uploads/`.

Quy trình đầy đủ và cách phát hành nằm trong [git-workflow.md](docs/07-development/git-workflow.md). Quy ước viết code nằm trong [coding-conventions.md](docs/07-development/coding-conventions.md). Màn Staff, Manager, Admin theo design system "Bảng suất chiếu" trong [ops-design-system.md](docs/03-architecture/ops-design-system.md), kiểm bằng `npm run lint:ops`.

## Tài liệu

Mục lục và lộ trình đọc cho thành viên mới, người làm frontend, người làm backend và giảng viên chấm nằm trong [docs/README.md](docs/README.md).

| Cần gì | Đọc |
| --- | --- |
| Cài đặt, biến môi trường, dữ liệu demo, xử lý lỗi khi chạy | [01-getting-started](docs/01-getting-started/) |
| Nghiệp vụ, vai trò, vòng đời đơn, thanh toán, hoàn tiền, khuyến mãi | [02-domain](docs/02-domain/) |
| Kiến trúc backend, frontend, design system khu vận hành, sơ đồ | [03-architecture](docs/03-architecture/) |
| Quy ước API, danh sách endpoint, cập nhật ghế realtime | [04-api](docs/04-api/) |
| ERD, từ điển dữ liệu, migration | [05-database](docs/05-database/) |
| VNPay, đăng nhập Google, gửi email | [06-integrations](docs/06-integrations/) |
| Quy ước code, Git, kiểm thử, cách thêm endpoint, trang và migration | [07-development](docs/07-development/) |
| Lý do chọn giải pháp (ADR) | [08-decisions](docs/08-decisions/) |
| Báo cáo môn TTCS, ca kiểm thử, slide, ảnh màn hình | [09-report](docs/09-report/bao-cao.md) |
