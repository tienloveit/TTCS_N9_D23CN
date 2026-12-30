# Hướng dẫn cho AI — MoviePTIT

> Đối chiếu mã nguồn ngày 2026-12-30, nhánh `refactor/standardize-rest-api` (tách từ commit `508bae7`).

MoviePTIT phục vụ khách đặt vé, nhân viên bán và soát vé, quản lý chi nhánh và quản trị chuỗi rạp. File này áp dụng từ gốc cho cả [Backend](#backend) và [Frontend](#frontend). Xem [mục lục tài liệu](docs/README.md) hoặc [kiến trúc tổng thể](docs/03-architecture/overview.md) khi cần.

## Bắt đầu và tiếp tục công việc

- Xác định yêu cầu mới nhất, phạm vi và cách kiểm chứng. Chọn một luồng trong [bản đồ](#bản-đồ-điểm-vào) rồi đọc phần tài liệu, mã và test liên quan. Kiểm tra hành vi hiện tại trong mã và test nếu tài liệu thuộc commit cũ.
- Khi người dùng muốn tiếp tục, sau khi nén chat hoặc khi đổi nhánh giữa chừng, kiểm tra `git status -sb` và `node .codex/context.mjs` từ gốc. Chỉ đọc ghi chú của đúng việc và nhánh. Đối chiếu HEAD, diff, file chưa theo dõi và các bước đã kiểm thử trước khi làm tiếp. Ghi chú không cấp quyền thực hiện thao tác.
- Với việc dài qua nhiều phiên hoặc khi được yêu cầu lưu tiến độ, làm theo [cách bàn giao](docs/07-development/codex-context.md). Khởi tạo bằng `node .codex/context.mjs --init`, điền ghi chú cục bộ và cập nhật sau mỗi mốc, trước khi dừng hoặc nén thủ công. Ghi rõ việc còn lại. Câu hỏi đơn lẻ không cần tạo file.

## Lệnh

| Việc | Chạy trong `backend/` | Chạy trong `frontend/` |
| --- | --- | --- |
| Chạy | `.\mvnw.cmd spring-boot:run` (MySQL và Redis) | `npm ci` rồi `npm run dev` |
| Test | `.\mvnw.cmd test` (gồm Spotless) | `node --experimental-vm-modules --test tests/*.test.mjs` |
| Định dạng, lint | `.\mvnw.cmd spotless:apply` | `npm run lint` (ESLint, token màu và luật vận hành) |
| Build | `.\mvnw.cmd -DskipTests package` | `npm run build` |

Linux/macOS dùng `sh ./mvnw`. Xem [chạy cục bộ](docs/01-getting-started/run-local.md) và [kiểm thử](docs/07-development/testing.md) để chạy một test, tách output IDE hoặc dùng `PAYMENT_TEST_*`. Chạy kiểm tra liên quan và báo rõ lỗi, phần bỏ qua hoặc chưa chạy.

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

## Quy tắc bắt buộc

- Giữ thay đổi trong phạm vi yêu cầu. Khi đổi setup, schema, API hoặc nghiệp vụ, cập nhật đúng file trong `docs/` cùng commit và sửa dòng “Đối chiếu mã nguồn”. Mỗi chủ đề có một nguồn chính, nơi khác chỉ liên kết. Xem [quy ước](docs/07-development/coding-conventions.md).
- Chỉ ghi tên biến môi trường vào tài liệu. Giữ bí mật trong `.env` cục bộ. Chỉ seed, cleanup và reset trên database demo khi người dùng cho phép. Xem [dữ liệu demo](docs/01-getting-started/demo-data.md).
- Backend quyết định quyền, giá, hạn giữ ghế, tồn bắp nước, điều kiện và hạn hoàn tiền. Frontend hiển thị kết quả, không tự tính lại. Dùng giờ rạp `Asia/Ho_Chi_Minh` qua `Clock` được inject (`Clock.fixed` khi test) và [cinemaTime.js](frontend/src/utils/cinemaTime.js).
- Giữ `data.result` và các trường thanh toán phẳng trong `BookingResponse`. Khi đổi API, đối chiếu controller, DTO, mapper, service, client Axios và tất cả màn hình dùng dữ liệu. Theo [hướng dẫn thêm endpoint](docs/07-development/how-to/add-endpoint.md) và cập nhật [danh sách API](docs/04-api/endpoints.md).

## Backend

Java 21, Spring Boot 3.4.0, Maven Wrapper. Bắt đầu ở [mã Java](backend/src/main/java/com/ltweb/backend/), [application.yaml](backend/src/main/resources/application.yaml) và [kiến trúc backend](docs/03-architecture/backend.md). Sửa `backend/src/`, giữ baseline Spotless trong [pom.xml](backend/pom.xml), không sửa mã sinh trong `target/`.

- Kiểm tra role ở `SecurityConfig` và `@PreAuthorize` trên controller. Kiểm tra tài khoản, chủ sở hữu và chi nhánh trong service qua `CurrentUserProvider`, `BookingAccessPolicy` và `RefundPolicy`. MANAGER không mặc nhiên được hủy đơn.
- Khi sửa giữ ghế, thanh toán, hoàn hoặc tồn kho, kiểm tra khóa DB, chủ sở hữu khóa Redis, rollback, retry và tác động sau commit qua `BookingTransactionEffects`. Chỉ `BookingReleaseService` trả tài nguyên đơn.
- Không giữ transaction DB khi gọi VNPay. Hoàn tiền qua `BookingRefundService`. Giữ callback idempotent (payment đã `PAID` trả `02`).
- `open-in-view` đã tắt. Map DTO trong service `@Transactional`, không trả entity. Không dùng `findFirst`/`Pageable` cùng `@EntityGraph` chứa collection. Thêm endpoint đọc mới vào `ReadEndpointsSmokeTest.paths()`.
- Chỉ đổi schema bằng một file `V{n}__mo_ta.sql` mới trong [Flyway](backend/src/main/resources/db/migration). Không sửa migration cũ, thay schema lúc chạy hoặc bật `ddl-auto: update`. Đối chiếu entity, `@Table`, index, `ENUM`/`CHECK` và [lịch sử migration](docs/05-database/migrations.md). Theo [hướng dẫn migration](docs/07-development/how-to/add-migration.md), kiểm tra trên DB rỗng và bản sao có dữ liệu. Chỉ chạy migration ghi dữ liệu khi được phép.

## Frontend

React 19, Vite 8, React Router 7, JavaScript và CSS thuần. Sửa `frontend/src/`, không sửa `dist/`. Xem [kiến trúc frontend](docs/03-architecture/frontend.md) và [thêm trang](docs/07-development/how-to/add-page.md).

- Dùng [API wrapper](frontend/src/api/index.js) và [Axios client](frontend/src/api/axiosClient.js). Giữ `skipAuth`, refresh và tải blob. Dùng `expiresAt`, `refundDeadline` từ server. Chỉ báo hoàn thành công khi API trả `REFUNDED`.
- Route guard chỉ điều hướng. Với trang dùng chung, kiểm tra ADMIN, MANAGER, STAFF và phạm vi chi nhánh. Với test dùng `componentHarness.mjs`, thêm state mới ở cuối thứ tự `useState`. Test giờ rạp nên chạy thêm với `TZ=UTC`.
- Chỉ dùng Lucide (`lucide-react`) qua [CinemaIcons.jsx](frontend/src/components/Common/CinemaIcons.jsx), đăng ký icon mới tại đó. Không dùng emoji làm icon hoặc viết `<svg>`/`<path>` trong component, trừ `MoviePTITLogoIcon` trong file này.
- Màu dùng `var(--...)` kể cả inline. Không thêm hex ngoài `frontend/src/styles/tokens.css`. Trang khách dùng `Button`, `Badge`, `ConfirmDialog`. Giữ thao tác bàn phím, focus, nhãn truy cập và trạng thái tải, lỗi, rỗng. [frontend/.agents/skills/](frontend/.agents/skills/) chỉ giữ `ui-ux-pro-max` và `design-system`, chỉ dùng cho trang khách.
- Khi sửa `/staff`, `/manager`, `/admin`, ưu tiên [design system vận hành](docs/03-architecture/ops-design-system.md) và skill `ops-ui` trên mọi skill thiết kế chung. Luôn đọc quy tắc và chạy `npm run lint:ops` sau khi sửa. Không nới luật để qua lint.

## Bản đồ điểm vào

Lần theo [route](frontend/src/AnimatedRoutes.jsx) → trang → [hàm API](frontend/src/api/index.js) → [controller](backend/src/main/java/com/ltweb/backend/controller/) → [service](backend/src/main/java/com/ltweb/backend/service/). Tìm test cùng chủ đề ở [backend](backend/src/test/java/com/ltweb/backend/service/) và [frontend](frontend/tests/).

| Việc | Điểm vào và tài liệu |
| --- | --- |
| Tài khoản, JWT, OTP | [AuthContext](frontend/src/context/AuthContext.jsx), `AuthService`, `JwtService`, `PasswordRecoveryService` · [quyền](docs/02-domain/roles-permissions.md), [Google](docs/06-integrations/google-oauth.md), [OTP](docs/06-integrations/email.md#otp) |
| Phim, lịch chiếu, sơ đồ ghế | `MovieService`, `ShowtimeService`, `TicketService`, `WebSocketConfig`, [SeatSelectPage](frontend/src/pages/SeatSelect/SeatSelectPage.jsx) · [realtime](docs/04-api/realtime.md) |
| Đặt vé, quầy, check-in | `BookingService`, `BookingCheckoutService`, `StaffBookingPage`, `CheckInPage` · [vòng đời đơn](docs/02-domain/booking-lifecycle.md) |
| Vé của tôi, hủy, hoàn, VNPay | `/my-bookings` → `bookingApi.getMyBookings` → `BookingQueryService`, `BookingCommandService`, `VnpayCallbackService` · [thanh toán và hoàn](docs/02-domain/payment-refund.md), [VNPay](docs/06-integrations/vnpay.md) |
| Khuyến mãi và hạng | `BookingPricingService`, `BookingMembershipService` · [chính sách](docs/02-domain/promotion-membership.md) |
| Vận hành và báo cáo | [Ops](frontend/src/components/Ops/), [Staff](frontend/src/pages/Staff/), [Admin](frontend/src/pages/Admin/), [truy vấn báo cáo](docs/03-architecture/backend.md#truy-vấn-báo-cáo) |
| Dữ liệu và quyết định | [Migration](docs/05-database/migrations.md), [từ điển](docs/05-database/data-dictionary.md), [ADR](docs/08-decisions/) |
