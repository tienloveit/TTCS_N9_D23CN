# Hướng dẫn cho AI — MoviePTIT

> Đối chiếu mã nguồn ngày 2026-12-26, commit `7809a6f`.

MoviePTIT là hệ thống đặt vé cho chuỗi rạp nhiều chi nhánh, gồm website khách hàng, quầy bán vé và khu quản trị. Áp dụng quy tắc chung cho toàn dự án và đọc thêm mục [Backend](#backend) hoặc [Frontend](#frontend) theo thư mục đang sửa.

Nghiệp vụ nằm trong [docs/02-domain](docs/02-domain/), cách làm việc với code nằm trong [docs/07-development](docs/07-development/), mục lục ở [docs/README.md](docs/README.md).

## Lệnh

| Việc | Backend (chạy trong `backend/`) | Frontend (chạy trong `frontend/`) |
| --- | --- | --- |
| Chạy | `.\mvnw.cmd spring-boot:run` (cần MySQL, Redis) | `npm ci`, `npm run dev` |
| Test | `.\mvnw.cmd test` | `node --experimental-vm-modules --test tests/*.test.mjs` |
| Lint, định dạng | `.\mvnw.cmd spotless:apply` (Spotless cũng chạy trong `test`) | `npm run lint` (ESLint, `lint:tokens` và `lint:ops`) |
| Build | `.\mvnw.cmd -DskipTests package` | `npm run build` |

Trên Linux/macOS thay `.\mvnw.cmd` bằng `sh ./mvnw`. Cài đặt và biến môi trường: [docs/01-getting-started](docs/01-getting-started/run-local.md).

## Quy tắc bắt buộc

- Giữ thay đổi trong phạm vi yêu cầu. Quy tắc với working tree và Git ở mục [Quy tắc Git](#quy-tắc-git).
- Quyền luôn được kiểm ở backend: role bằng `SecurityConfig` và `@PreAuthorize` trên controller, chủ sở hữu và chi nhánh trong service. Route guard ở frontend chỉ để điều hướng. Xem [roles-permissions.md](docs/02-domain/roles-permissions.md).
- Backend quyết định giá, hạn giữ ghế, tồn bắp nước, điều kiện và thời hạn hoàn tiền. Frontend hiển thị giá trị backend trả về, không tự tính lại.
- Schema chỉ đổi bằng một file Flyway mới `V{n}__mo_ta.sql`. Không sửa migration đã phát hành, không bật `ddl-auto: update`. Xem [add-migration.md](docs/07-development/how-to/add-migration.md).
- Giữ hợp đồng JSON. Frontend đọc `data.result`, các trường thanh toán vẫn phẳng trong `BookingResponse`. Đổi API thì đối chiếu controller, DTO, mapper, service, client Axios trong [frontend/src/api](frontend/src/api) và mọi màn hình dùng dữ liệu đó. Thêm endpoint theo [add-endpoint.md](docs/07-development/how-to/add-endpoint.md) và cập nhật [endpoints.md](docs/04-api/endpoints.md).
- Thời gian nghiệp vụ dùng giờ rạp `Asia/Ho_Chi_Minh`. Backend dùng `Clock` được inject và `Clock.fixed` trong test thời gian. Frontend dùng [cinemaTime.js](frontend/src/utils/cinemaTime.js).
- Đổi setup, schema, API hay nghiệp vụ thì cập nhật file tương ứng trong `docs/` cùng commit và sửa dòng "Đối chiếu mã nguồn" của file đó. Mỗi chủ đề chỉ có một file nguồn, nơi khác chỉ link tới.
- Giữ bí mật trong `.env` cục bộ, tài liệu chỉ dùng tên biến. Seed, cleanup và script reset chỉ chạy trên database demo, sau khi người dùng cho phép.

## Quy tắc Git

Quy trình đầy đủ ở [git-workflow.md](docs/07-development/git-workflow.md).

- Trước khi chỉnh sửa, kiểm tra nhánh hiện tại và `git status`. Đang ở `main` hoặc `dev` thì báo người dùng và đề xuất tách nhánh, không sửa thẳng.
- Không ghi đè, stash, reset hay xóa thay đổi chưa commit của người dùng, kể cả file chưa được theo dõi.
- Không tự ý commit, push, merge, rebase, đổi tên nhánh, gắn tag hay force-push khi chưa được người dùng cho phép. Mỗi lần cho phép chỉ áp dụng cho đúng việc đó.
- Không commit hoặc push trực tiếp vào `main` và `dev`. Mọi thay đổi vào hai nhánh này đi qua pull request.
- Nhánh mới viết tiếng Anh, chữ thường, kebab-case, tách đúng nhánh nguồn trong git-workflow.md. Tiền tố dùng tên đầy đủ hoặc rút gọn đều được: `feature/` hoặc `feat/`, `bugfix/` hoặc `fix/`, `release/`, `hotfix/`, và `type` commit (`chore/`, `docs/`, `ci/`...) cho việc khác.
- Commit theo Conventional Commits với `feat`, `fix`, `refactor`, `docs`, `test`, `chore`, `ci`, `build`, `perf`.
- Không commit secrets, credentials, `.env` có giá trị thật, `target/`, `dist/`, `node_modules/` hay file build. Kiểm tra `git diff --cached` trước khi commit.
- Trước khi đề xuất mở pull request, chạy lint, build và test liên quan, rồi báo kết quả thật.

## Bản đồ điểm vào

Lần theo một luồng từ route trong [AnimatedRoutes.jsx](frontend/src/AnimatedRoutes.jsx) → component trang → hàm trong [api/index.js](frontend/src/api/index.js) → controller → service. Xem danh sách endpoint và quyền trong [endpoints.md](docs/04-api/endpoints.md).

- Đơn của tôi đi từ `/my-bookings` → `MyBookingsPage` → `bookingApi.getMyBookings()` → `GET /booking/my-bookings/list` → `BookingController` → `BookingService` → `BookingQueryService.getMyBookingsList()`.
- Với ghế realtime, kiểm tra `WebSocketConfig`, `BookingTransactionEffects` và [SeatSelectPage.jsx](frontend/src/pages/SeatSelect/SeatSelectPage.jsx).

## Backend

Áp dụng trong `backend/`. Xem [kiến trúc backend](docs/03-architecture/backend.md). Dự án dùng Java 21, Spring Boot 3.4.0 và Maven Wrapper. API chạy ở `http://localhost:8081/api`. Ứng dụng cần MySQL (schema `cinema`) và Redis. Bộ test mặc định chạy được khi không có hai dịch vụ này.

### Lệnh bổ sung trong `backend/`

```powershell
.\mvnw.cmd -q -DskipTests compile                               # compile nhanh
.\mvnw.cmd "-Dtest=JwtSecurityTest" test                        # chạy một class
.\mvnw.cmd -q -DskipTests package                               # đóng gói, giảm log
.\mvnw.cmd "-Dbackend.build.directory=target/verification" test # tách output khỏi IDE
```

Xem [test cần MySQL](docs/07-development/testing.md#test-cần-mysql) để cấu hình `PAYMENT_TEST_*` và [dữ liệu demo](docs/01-getting-started/demo-data.md) để bật seed hoặc cleanup.

### Quy tắc backend

- Kiểm tra role, trạng thái tài khoản, chủ sở hữu và chi nhánh theo nghiệp vụ. Tái sử dụng `CurrentUserProvider`, `BookingAccessPolicy` và `RefundPolicy`. Quyền MANAGER không tự động bao gồm quyền hủy đơn.
- Khi sửa giữ ghế, thanh toán, hoàn tiền hoặc tồn kho, kiểm tra khóa DB, chủ sở hữu khóa Redis, rollback, retry và xử lý sau commit. Tái sử dụng `BookingTransactionEffects`. Chỉ `BookingReleaseService` được trả tài nguyên của đơn.
- Không giữ transaction DB trong lúc gọi VNPay. Hoàn tiền đi qua `BookingRefundService`. Giữ tính idempotent của callback (payment đã `PAID` trả `02`).
- Vì `open-in-view` đã tắt, map DTO trong method `@Transactional` của service và không trả entity. Không dùng `findFirst`/`Pageable` cùng `@EntityGraph` có collection. Thêm endpoint đọc mới vào `paths()` của `ReadEndpointsSmokeTest`.
- Sửa mã nguồn trong `backend/src/`, không sửa mã MapStruct sinh trong `backend/target/`. Khi sửa Java, chạy Spotless theo baseline trong [pom.xml](backend/pom.xml).
- Đối chiếu entity với [migration Flyway](backend/src/main/resources/db/migration) và [script cũ](backend/migrations) khi sửa persistence. Không sửa schema bằng code lúc chạy. Đặt tên index và ràng buộc giống `@Table` của entity. Thêm giá trị enum thì cập nhật `ENUM`/`CHECK`. Kiểm tra trên database rỗng và bản sao có dữ liệu. Chỉ chạy migration ghi dữ liệu trong phạm vi người dùng cho phép.

### Điểm vào backend

Các class dưới đây nằm trong [backend/src/main/java/com/ltweb/backend/](backend/src/main/java/com/ltweb/backend/).

| Chủ đề | Điểm vào |
| --- | --- |
| Khởi động | [BackendApplication.java](backend/src/main/java/com/ltweb/backend/BackendApplication.java), [application.yaml](backend/src/main/resources/application.yaml) |
| Cấu hình, bảo mật | `config/SecurityConfig`, `JwtAuthenticationFilter`, `JwtDecoderConfig`, `JwtAuthenticationEntryPoint`, `OAuth2LoginSuccessHandler`, `TimeConfig`, `WebSocketConfig`, `AppConfig` (timeout RestTemplate) |
| Xác thực | `service/AuthService`, `JwtService`, `PasswordRecoveryService`, `OTPService`, `CurrentUserProvider` |
| Đặt vé, hủy, hoàn | `service/BookingService` → `BookingCheckoutService`, `BookingCommandService`, `BookingQueryService`, `BookingRefundService`, `BookingMembershipService` |
| Giá, tài nguyên và quyền đặt vé | `BookingPricingService`, `BookingReleaseService`, `BookingTransactionEffects`, `StaffCustomerService`, `BookingAccessPolicy`, `RefundPolicy` |
| Thanh toán | `service/VnpayService` (tạo URL, truy vấn), `VnpayCallbackService` (return, IPN), `VnpayRefundGateway`, `PaymentEventService`, `util/VnpayUtil` |
| Vé, check-in, suất chiếu | `service/TicketService`, `ShowtimeService`, `SeatService`, `RoomService` |
| Sự kiện sau thanh toán | `event/BookingPaidEvent`, `service/BookingTicketEmailListener`, `MembershipUpdateListener`, `EmailService` |
| Job | `job/BookingCleanupJob`, `job/DataConsistencyJob`, `ShowtimeService.autoCloseExpiredShowtimes` |
| Báo cáo | `service/AdminAnalyticsService`, `RevenueReportService`, `OperationsReportService`, `StaffOperationsService`, `XlsxExportService` |
| Lỗi | `exception/ErrorCode`, `AppException`, `GlobalExceptionHandler` |
| Schema | [db/migration](backend/src/main/resources/db/migration) từ `V1` tới `V7`, `backend/migrations/20261111_*` cho database rất cũ |
| Test | [backend/src/test/java/com/ltweb/backend/service/](backend/src/test/java/com/ltweb/backend/service/), dựng service bằng `BackendServiceFixtures` |

## Frontend

Áp dụng trong `frontend/`. Xem [kiến trúc frontend](docs/03-architecture/frontend.md) và [quy ước code](docs/07-development/coding-conventions.md#frontend). Dự án dùng React 19, Vite 8, React Router 7, JavaScript (không TypeScript) và CSS thuần. Dev server `http://localhost:5173` gọi trực tiếp backend qua `VITE_API_BASE_URL` (mặc định `http://localhost:8081/api`, không có proxy Vite).

### Lệnh bổ sung trong `frontend/`

```powershell
npm run lint:ops                # kiểm tra JSX và CSS khu vận hành
npm run lint:tokens -- --update # hạ baseline sau khi thay mã màu hex bằng token
```

[package.json](frontend/package.json) chưa có script `test`. Chạy lệnh Node trong [bảng lệnh](#lệnh). Với test về giờ rạp, nên chạy thêm với `TZ=UTC`.

### Quy tắc frontend

- Chỉ dùng icon Lucide (`lucide-react`) qua [CinemaIcons.jsx](frontend/src/components/Common/CinemaIcons.jsx). Khi cần icon mới, import và đăng ký export tại đó. Không viết `<svg>`/`<path>` trực tiếp trong trang hay component, trừ logo `MoviePTITLogoIcon` trong `CinemaIcons.jsx`. Không dùng emoji làm icon cho nút, điều hướng, trạng thái, tiêu đề hay thao tác.
- Không thêm mã màu hex ngoài `frontend/src/styles/tokens.css`. Dùng `var(--...)`, kể cả trong `style={{}}`.
- Màn vận hành (`/staff`, `/manager`, `/admin`) tuân theo [ops-design-system.md](docs/03-architecture/ops-design-system.md). Tài liệu này có ưu tiên cao hơn mọi skill thiết kế chung. Sau khi sửa phải chạy `npm run lint:ops`. Không nới luật để qua lint.
- Claude Code tự nạp luật qua `.claude/rules/ops-design-system.md`, skill `ops-ui` và hook `frontend/scripts/ops-guard.mjs`. Công cụ AI khác phải tự đọc tài liệu và chạy `npm run lint:ops`.
- Trang khách tiếp tục dùng `Button`, `Badge`, `ConfirmDialog` và các thành phần dùng chung. Giữ thao tác bằng bàn phím, focus, nhãn truy cập và trạng thái tải, lỗi, rỗng.
- [frontend/.agents/skills/](frontend/.agents/skills/) chỉ giữ hai skill `ui-ux-pro-max` và `design-system`, chỉ dùng cho trang khách.
- Gọi API qua wrapper trong [src/api/index.js](frontend/src/api/index.js) và Axios client dùng chung. Giữ hợp đồng `data.result`, `skipAuth`, logic refresh và tải blob.
- Đối chiếu route guard và phạm vi role, chi nhánh. Sửa màn hình dùng chung thì kiểm tra cả biến thể ADMIN, MANAGER và STAFF.
- Chỉ báo hoàn tiền thành công khi API trả `REFUNDED`. Dùng `expiresAt` và `refundDeadline` của backend, không tự tính.
- Sửa `frontend/src/`, không sửa bundle trong `frontend/dist/`. Thêm state mới ở cuối component có test dùng `componentHarness.mjs` (giả lập `useState` theo thứ tự).

### Điểm vào frontend

Các đường dẫn trong bảng tính từ `frontend/`.

| Chủ đề | File |
| --- | --- |
| Khởi động | `src/main.jsx` (nạp `tokens.css` → `index.css` → `components.css`), `src/App.jsx` |
| Route, guard | [src/AnimatedRoutes.jsx](frontend/src/AnimatedRoutes.jsx), `src/context/roleHomePaths.js` |
| Đăng nhập | [src/context/AuthContext.jsx](frontend/src/context/AuthContext.jsx), `src/context/useAuth.js` |
| API | [src/api/index.js](frontend/src/api/index.js), token và refresh ở [axiosClient.js](frontend/src/api/axiosClient.js) |
| Trang khách | `src/pages/Home`, `MovieList`, `MovieDetail`, `Schedule`, `SeatSelect`, `Payment`, `MyBookings`, `Profile`, `Login` |
| Khu nhân viên | `src/pages/Staff/` (`booking/StaffBookingPage.jsx`, `checkin/CheckInPage.jsx`, `StaffDashboardPage.jsx`) |
| Khu quản trị, quản lý | `src/pages/Admin/` (dùng chung cho `/admin` và `/manager`) |
| Design system khu vận hành | `src/components/Ops/` (`OpsShell.jsx`, `opsNav.js`, `ops.css`), `scripts/ops-rules.mjs` |
| Tiện ích | `src/utils/cinemaTime.js`, `cinemaFormats.js`, `bookingLimits.js` |
| Test | `tests/*.test.mjs`, `tests/componentHarness.mjs` |

## Đọc thêm theo việc

| Việc | Đọc |
| --- | --- |
| Sửa đặt vé, giữ ghế, check-in | [booking-lifecycle.md](docs/02-domain/booking-lifecycle.md) |
| Sửa thanh toán, hoàn tiền | [payment-refund.md](docs/02-domain/payment-refund.md), [vnpay.md](docs/06-integrations/vnpay.md) |
| Sửa khuyến mãi, hạng thành viên | [promotion-membership.md](docs/02-domain/promotion-membership.md) |
| Sửa schema | [migrations.md](docs/05-database/migrations.md), [data-dictionary.md](docs/05-database/data-dictionary.md) |
| Sửa màn Staff, Manager, Admin | [ops-design-system.md](docs/03-architecture/ops-design-system.md) |
| Quy ước code, Git, kiểm thử | [coding-conventions.md](docs/07-development/coding-conventions.md), [git-workflow.md](docs/07-development/git-workflow.md), [testing.md](docs/07-development/testing.md) |
