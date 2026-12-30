# Danh sách endpoint

> Đối chiếu mã nguồn ngày 2026-12-30, nhánh `refactor/standardize-rest-api` (tách từ commit `508bae7`).

Đường dẫn tính từ `http://localhost:8081/api/v1`. OAuth2 và SockJS dùng đường dẫn đầy đủ ghi riêng bên dưới. Quy ước phản hồi, lỗi và phân trang ở [conventions.md](conventions.md). Dự án chưa có Swagger/OpenAPI, nên file này là danh mục chính.

Cột **Quyền** gộp cả ba lớp: `SecurityConfig`, `@PreAuthorize` và quy tắc trong service. Ký hiệu:

- **Công khai**: không cần token.
- **Đăng nhập**: mọi role.
- **(CN)**: STAFF/MANAGER chỉ thao tác dữ liệu thuộc chi nhánh được phân công.

Cột **Client** là hàm trong [frontend/src/api/index.js](../../frontend/src/api/index.js).

## Xác thực và tài khoản

`POST /auth/register`, `POST /users` dùng chung [CreateUserRequest](../../backend/src/main/java/com/ltweb/backend/dto/request/CreateUserRequest.java). `username` và `password` không được trống, mật khẩu dài tối thiểu 6 ký tự. DTO kiểm tra định dạng `email` bằng `@Email`. Nếu truyền `gender` khác `null` thì dùng `MALE`, `FEMALE` hoặc `OTHER`.

| Method | Path | Quyền | Mô tả | Client |
| --- | --- | --- | --- | --- |
| POST | `/auth/login` | Công khai | `{username, password}` → `{accessToken, refreshToken}` | `authApi.login` |
| POST | `/auth/refresh` | Công khai | `{refreshToken}` → cặp token mới. Token cũ hết hiệu lực. | `authApi.refresh` |
| POST | `/auth/logout` | Công khai | `{accessToken, refreshToken}`. Luôn trả 200. | `authApi.logout` |
| POST | `/auth/change-password` | Đăng nhập | `{currentPassword, newPassword}` | `authApi.changePassword` |
| POST | `/auth/forgot-password` | Công khai | `{email}`. Gửi OTP 6 chữ số, hiệu lực 5 phút. | `authApi.forgotPassword` |
| POST | `/auth/reset-password` | Công khai | `{email, otp, newPassword}` (nhận cả `OTP`). Mã bị hủy sau 5 lần nhập sai. Xem [giới hạn OTP](../06-integrations/email.md#otp). | `authApi.resetPassword` |
| GET | `/api/oauth2/authorization/google` | Công khai | Trình duyệt mở để bắt đầu đăng nhập Google | `authApi.getGoogleLoginUrl` |
| GET | `/api/login/oauth2/code/google` | Công khai | Google gọi lại, backend chuyển về frontend kèm token | — |
| POST | `/auth/register` | Công khai | Đăng ký tài khoản USER | `userApi.register` |
| POST | `/users` | ADMIN, MANAGER | Tạo tài khoản. MANAGER chỉ tạo STAFF của chi nhánh mình. | `userApi.create` |
| GET | `/users` | ADMIN, MANAGER | Tìm theo `username`, `email`, `phone`, phân trang từ 1. MANAGER chỉ thấy STAFF (CN). | `userApi.getAll` |
| GET, PUT, DELETE | `/users/{id}` | ADMIN, MANAGER | MANAGER chỉ với STAFF (CN) | `userApi.getById`, `update`, `delete` |
| PATCH | `/users/{id}/status` | ADMIN, MANAGER | Body `{"status":"ACTIVE"}`. Giá trị hợp lệ gồm `ACTIVE`, `INACTIVE`, `BLOCKED` | `userApi.updateStatus` |
| GET | `/users/me` | Đăng nhập | Hồ sơ của chính mình | `userApi.getMyInfo` |
| PATCH | `/users/me` | Đăng nhập | Chỉ `fullName`, `dob`, `phoneNumber`, `gender`, `email`. Không đổi role, chi nhánh, trạng thái. Bỏ trường hoặc gửi `null` để giữ giá trị hiện tại. Gửi chuỗi rỗng để xóa họ tên, email hoặc số điện thoại. Email và số điện thoại đã xóa trả về `null`. | `userApi.updateMyInfo` |

## Phim

Ảnh đã lưu trước khi đổi API vẫn đọc được tại `GET /api/movie/media/{filename}`.

| Method | Path | Quyền | Mô tả | Client |
| --- | --- | --- | --- | --- |
| GET | `/movies?movieName=` | Công khai | Toàn bộ phim, không phân trang, dùng cho danh sách chọn ở khu vận hành. Phim ẩn chỉ ADMIN thấy. Khi bỏ `status` hoặc lọc `ENDED`, MANAGER chỉ thấy phim có suất ở chi nhánh mình. | `movieApi.getAll` |
| GET | `/movies/catalog` | Công khai | Danh mục phim cho trang khách và ô tìm kiếm, lọc, sắp xếp, phân trang ở DB. Tham số ở [conventions.md](conventions.md#phân-trang-và-sắp-xếp). Phim ẩn chỉ ADMIN thấy. | `movieApi.getCatalog` |
| GET | `/movies?status=NOW_SHOWING`, `/movies?status=UPCOMING` | Công khai | Phim công khai theo trạng thái, kể cả phim chưa có suất tại chi nhánh của MANAGER. ADMIN thấy cả phim ẩn. Có thể kết hợp `movieName`. | `movieApi.getNowShowing`, `getUpcoming` |
| GET | `/movies/{id}` | Công khai | Chi tiết phim | `movieApi.getById` |
| POST, PUT, DELETE | `/movies`, `/movies/{id}` | ADMIN | Tạo, sửa, xóa phim | `movieApi.create`, `update`, `delete` |
| PUT | `/movies/{id}/ratings/me` | Đăng nhập | `{score 1–5, comment}`. Gọi lại là cập nhật. | `movieApi.rate` |
| GET | `/movies/{id}/ratings/me` | Đăng nhập | Đánh giá của mình, kèm điểm trung bình | `movieApi.getMyRating` |
| GET | `/movies/{id}/ratings?page=&size=` | Công khai | Đánh giá mới nhất trước, phân trang (`PageResponse`) | `movieApi.getRatings` |
| POST | `/movies/media` | ADMIN | Multipart field `file`, JPG/PNG/WebP tối đa 5 MB. Trả `/v1/movies/media/{filename}` để ghép với `VITE_API_BASE_URL`. | `movieApi.uploadMedia` |
| GET | `/movies/media/{filename}` | Công khai | Trả byte ảnh | — |
| GET | `/genres`, `/genres/{id}` | Công khai | Thể loại | `genreApi.getAll` |
| POST, PUT, DELETE | `/genres`, `/genres/{id}` | ADMIN | | `genreApi.create`, `update`, `delete` |
| GET | `/directors`, `/directors/{id}` | Công khai | Đạo diễn | `directorApi.getAll`, `getById` |
| POST, PUT, DELETE | `/directors`, `/directors/{id}` | ADMIN | | `directorApi.create`, `update`, `delete` |

## Rạp, phòng, ghế

| Method | Path | Quyền | Mô tả | Client |
| --- | --- | --- | --- | --- |
| GET | `/branches` | Công khai | Mọi chi nhánh. MANAGER đăng nhập chỉ thấy chi nhánh mình. | `branchApi.getAll` |
| GET | `/branches/{id}` | ADMIN, MANAGER (CN) | | `branchApi.getById` |
| PUT | `/branches/{id}` | ADMIN, MANAGER (CN) | | `branchApi.update` |
| POST, DELETE | `/branches`, `/branches/{id}` | ADMIN | Xóa chi nhánh còn dữ liệu trả `RESOURCE_IN_USE` | `branchApi.create`, `delete` |
| GET | `/rooms?branchId=&status=` | ADMIN, MANAGER (CN) | | `roomApi.getAll` |
| GET, PUT, DELETE | `/rooms/{id}` | ADMIN, MANAGER (CN) | | `roomApi.getById`, `update`, `delete` |
| POST | `/rooms` | ADMIN, MANAGER (CN) | | `roomApi.create` |
| GET | `/rooms/{roomId}/seats`, `/seats/{id}` | Đăng nhập | Ghế của phòng | `seatApi.getByRoom` |
| PUT | `/rooms/{roomId}/seat-layout` | ADMIN, MANAGER (CN) | Ghi cả sơ đồ: `{seats: [{seatId, rowLabel, seatNumber, seatType}]}` | `seatApi.updateLayout` |
| POST, PUT, DELETE | `/seats`, `/seats/{id}` | ADMIN, MANAGER (CN) | Sửa từng ghế | — |

## Suất chiếu và vé

| Method | Path | Quyền | Mô tả | Client |
| --- | --- | --- | --- | --- |
| GET | `/showtimes` | Công khai | Mọi suất kèm số ghế trống. STAFF/MANAGER đăng nhập chỉ thấy (CN). | `showtimeApi.getAll` |
| GET | `/showtimes/today` | ADMIN, STAFF | Suất hôm nay | `showtimeApi.getToday` |
| GET | `/showtimes/{id}` | Công khai | | `showtimeApi.getById` |
| GET | `/movies/{movieId}/showtimes` | Công khai | Suất của một phim | `showtimeApi.getByMovie` |
| GET | `/branches/{branchId}/schedule?date=` | Công khai | Lịch chiếu của chi nhánh trong ngày, gom theo phim | `showtimeApi.getByBranch` |
| GET | `/rooms/{roomId}/showtimes` | ADMIN, MANAGER | | `showtimeApi.getByRoom` |
| POST | `/showtimes` | ADMIN, MANAGER (CN) | `{roomId, movieId, startTime, endTime, status, screeningFormat, ticketPrice}`. Tạo sẵn vé cho mọi ghế. | `showtimeApi.create` |
| PUT | `/showtimes/{id}` | ADMIN, MANAGER (CN) | Đổi giá chỉ khi chưa có vé giữ hoặc đã bán | `showtimeApi.update` |
| DELETE | `/showtimes/{id}` | ADMIN | Chỉ khi chưa có đơn | `showtimeApi.delete` |
| GET | `/showtimes/{showtimeId}/seat-map` | Công khai. STAFF/MANAGER (CN) | [Sơ đồ ghế](../../backend/src/main/java/com/ltweb/backend/service/TicketService.java) có `seatType` (`STANDARD`, `VIP`, `COUPLE`) và `displayStatus` gộp từ DB và Redis. Riêng luồng này đặt `qrCode`, `checkedInAt`, `checkedInBy` và `checkedInByName` về `null`. | `ticketApi.getByShowtimeId` |
| GET | `/tickets/{id}` | Chủ vé, STAFF/MANAGER (CN), ADMIN | | `ticketApi.getById` |
| GET | `/tickets` | ADMIN | Mọi vé | `ticketApi.getAll` |
| PUT, DELETE | `/tickets/{id}` | ADMIN | | `ticketApi.update` |
| POST | `/tickets/check-in` | ADMIN, STAFF (CN), MANAGER (CN) | `{code}`: chuỗi QR hoặc mã đơn | `ticketApi.checkIn` |
| POST | `/tickets/check-in/qr-image` | ADMIN, STAFF (CN), MANAGER (CN) | Multipart field `qrImage` | `ticketApi.checkInByQRImage` |

## Đặt vé

| Method | Path | Quyền | Mô tả | Client |
| --- | --- | --- | --- | --- |
| POST | `/bookings` | Đăng nhập | `{showtimeId, seatIds, foods: [{foodId, quantity}], promotionCode}`. Tạo đơn `PENDING`. | `bookingApi.create` |
| POST | `/staff/bookings` | ADMIN, STAFF (CN) | Thêm `customerName`, `customerEmail`, `customerPhone`, `confirmedCustomerId`, `paymentMethod` (mặc định `CASH`) | `bookingApi.staffCreate` |
| GET | `/bookings` | ADMIN, STAFF (CN), MANAGER (CN) | Lọc và phân trang. Tham số ở [conventions.md](conventions.md#phân-trang-và-sắp-xếp). | `bookingApi.search` |
| GET | `/bookings/{id}` | Chủ đơn, STAFF/MANAGER (CN), ADMIN | Có `refundDeadline` | `bookingApi.getById` |
| GET | `/users/me/bookings` | Đăng nhập | Mọi đơn của mình | `bookingApi.getMyBookings` |
| GET | `/users/me/bookings/{id}` | Chủ đơn | | `bookingApi.getMyBookingById` |
| POST | `/bookings/{id}/cancel` | Chủ đơn, STAFF (CN), ADMIN | Hủy đơn `PENDING` | `bookingApi.cancel` |
| PUT | `/bookings/{id}/promotion` | Chủ đơn | `{promotionCode}` bắt buộc và không được để trống. | `bookingApi.applyPromotion` |
| DELETE | `/bookings/{id}/promotion` | Chủ đơn | Bỏ mã, trả lại đơn đã cập nhật giá. | `bookingApi.removePromotion` |
| POST | `/bookings/{id}/refund-requests` | Chủ đơn. Đơn tại quầy: STAFF/MANAGER (CN), ADMIN | `{reason}`. Bắt buộc lý do khi gửi thay khách. | `bookingApi.requestRefund` |
| GET | `/refund-requests` | ADMIN, MANAGER (CN) | Danh sách `RefundRequestResponse` cho đơn `REFUND_REQUESTED` và `REFUNDED`, không kèm chi tiết vé và món | `bookingApi.getRefunds` |
| POST | `/bookings/{id}/refund-decision` | ADMIN, MANAGER (CN) | `{approved, note}`. Bắt buộc `approved`, ghi chú tối đa 1.000 ký tự. | `bookingApi.processRefund` |
| GET | `/staff/customers/lookup?phone=&email=` | ADMIN, STAFF | Tìm khách trước khi bán, thông tin đã che bớt | `staffApi.lookupCustomer` |

## Bắp nước và khuyến mãi

| Method | Path | Quyền | Mô tả | Client |
| --- | --- | --- | --- | --- |
| GET | `/foods` | Công khai | Món đang bán. STAFF/MANAGER đăng nhập chỉ thấy món (CN) và món dùng chung. | `foodApi.getAll` |
| GET | `/admin/foods` | ADMIN, MANAGER (CN) | Gồm món đã tắt | `foodApi.getAllAdmin` |
| GET | `/foods/{id}` | Công khai | | `foodApi.getById` |
| POST, PUT | `/foods`, `/foods/{id}` | ADMIN, MANAGER (CN) | Ghi nhật ký `FOOD_CREATED`, `FOOD_UPDATED` | `foodApi.create`, `update` |
| DELETE | `/foods/{id}` | ADMIN, MANAGER (CN) | Tắt món (`active = false`), ghi `FOOD_DISABLED` | `foodApi.delete` |
| GET | `/promotions` | ADMIN, MANAGER | MANAGER thấy mã (CN) và mã toàn hệ thống | `promotionApi.getAll` |
| GET | `/promotions/available` | Đăng nhập | Mã người gọi dùng được | `promotionApi.getAvailable` |
| POST | `/promotions/validate` | Đăng nhập | `{code, orderAmount, branchId}` → số tiền giảm. Không giữ lượt. | `promotionApi.validate` |
| POST, PUT | `/promotions`, `/promotions/{id}` | ADMIN, MANAGER (CN) | | `promotionApi.create`, `update` |
| DELETE | `/promotions/{id}` | ADMIN, MANAGER (CN) | Tắt mã (`active = false`) | `promotionApi.delete` |

## VNPay

| Method | Path | Quyền | Mô tả | Client |
| --- | --- | --- | --- | --- |
| POST | `/vnpay/payment-url` | Chủ đơn, người bán, ADMIN | `{bookingId, bankCode?, language?}` → `{paymentUrl, txnRef}` | `vnpayApi.createPaymentUrl` |
| GET | `/vnpay/return` | Công khai | Frontend gửi nguyên query string VNPay trả về | `vnpayApi.handleReturn` |
| GET | `/vnpay/ipn` | Công khai | VNPay gọi. Trả `{RspCode, Message}`. | — |
| POST | `/vnpay/transaction-query` | ADMIN, MANAGER (CN) | `{orderId, transactionDate}`. `result` là chuỗi JSON thô của VNPay. | `vnpayApi.queryTransaction` |
| POST | `/vnpay/refund` | ADMIN, MANAGER (CN) | `{orderId, amount, transactionType: "02", transactionDate, user}`. `result` là trạng thái booking sau xử lý. | `vnpayApi.refund` |

## Vận hành và báo cáo

| Method | Path | Quyền | Mô tả | Client |
| --- | --- | --- | --- | --- |
| GET | `/staff/dashboard` | ADMIN, STAFF | Số liệu quầy trong ngày, đối soát két | `staffApi.getDashboard` |
| GET | `/admin/analytics/dashboard?from=&to=` | ADMIN, MANAGER (CN) | Mặc định 30 ngày | `analyticsApi.getDashboard` |
| GET | `/admin/reports/operations?date=&branchId=` | ADMIN, MANAGER (CN) | Báo cáo vận hành một ngày | `operationsApi.getDailyReport` |
| GET | `/admin/reports/revenue?from=&to=&branchId=&movieId=&staffId=&paymentMethod=` | ADMIN, MANAGER (CN) | Theo ngày thanh toán. Chi tiết tối đa 200 dòng. | `reportsApi.getRevenue` |
| GET | `/admin/reports/revenue.xlsx` | ADMIN, MANAGER (CN) | Cùng tham số với báo cáo doanh thu | `reportsApi.exportRevenue` |
| GET | `/admin/reports/operations.xlsx?date=&branchId=` | ADMIN, MANAGER (CN) | Chỉ số tổng hợp | `reportsApi.exportOperations` |
| GET | `/notifications` | Đăng nhập | 100 thông báo mới nhất người gọi được xem | `notificationApi.getAll` |
| GET | `/notifications/unread-count` | Đăng nhập | | `notificationApi.getUnreadCount` |
| POST | `/notifications/{id}/read` | Đăng nhập | Đánh dấu đã đọc cho người gọi | `notificationApi.markRead` |
| GET | `/admin/audit-logs` | ADMIN, MANAGER (CN) | 100 bản ghi mới nhất | `auditLogApi.getRecent` |
| GET | `/admin/settings` | ADMIN | Tham số nghiệp vụ | `systemSettingsApi.getAll` |
| PUT | `/admin/settings/{settingKey}` | ADMIN | `{settingValue, description?}`. Ghi `SYSTEM_SETTING_UPDATED`. | `systemSettingsApi.update` |
| POST | `/admin/demo-data/reset` | ADMIN, chỉ khi bật cleanup ở profile `dev` | Xóa và tạo lại dữ liệu demo. Xem [demo-data.md](../01-getting-started/demo-data.md). | — |

## WebSocket

SockJS endpoint `/api/ws` (công khai) và topic `/topic/showtime/{showtimeId}/seats`. Xem [realtime.md](realtime.md).

## Khi thêm endpoint

Làm theo [add-endpoint.md](../07-development/how-to/add-endpoint.md), rồi thêm một dòng vào bảng tương ứng ở file này. Endpoint đọc mới cũng phải được thêm vào `paths()` của `ReadEndpointsSmokeTest`.
