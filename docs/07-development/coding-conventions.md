# Quy ước viết code

> Đối chiếu mã nguồn ngày 2026-12-30, nhánh `refactor/standardize-rest-api` (tách từ commit `508bae7`).

## Chung

- Giữ thay đổi trong phạm vi việc đang làm. Không định dạng lại hay đổi tên hàng loạt trong cùng commit với thay đổi nghiệp vụ.
- Backend quyết định quyền, giá, hạn giữ ghế, tồn bắp nước và thời hạn hoàn. Frontend chỉ hiển thị, hoặc ước tính trong lúc chờ dữ liệu từ backend.
- Không đưa giá trị bí mật vào code, test hay tài liệu. Dùng tên biến trong `.env.example`.
- Chú thích bằng tiếng Việt hoặc tiếng Anh đều được, ưu tiên giải thích lý do thay vì mô tả lại code.
- Đổi hành vi nghiệp vụ, API hay schema thì cập nhật file tương ứng trong `docs/` cùng commit. Xem [docs/README.md](../README.md).

## Backend

### Cấu trúc và đặt tên

Package chia theo tầng (`controller`, `service`, `repository`, `entity`, `dto`, `mapper`...), không chia theo tính năng. Trách nhiệm từng tầng ở [backend.md](../03-architecture/backend.md#package).

| Loại | Quy ước | Ví dụ |
| --- | --- | --- |
| Class | PascalCase, hậu tố theo tầng | `ShowtimeController`, `ShowtimeService`, `ShowtimeRepository`, `ShowtimeMapper` |
| DTO request | `Create<Tên>Request`, `Update<Tên>Request`, hoặc theo hành động | `CreateBookingRequest`, `CheckInTicketRequest` |
| DTO response | `<Tên>Response` | `BookingResponse` |
| Enum | PascalCase cho kiểu, `UPPER_SNAKE` cho giá trị | `BookingStatus.REFUND_REQUESTED` |
| Mã lỗi | `ErrorCode.UPPER_SNAKE` | `CHECKIN_TOO_EARLY` |
| Hằng số nghiệp vụ | `static final`, tên nói rõ đơn vị | `STAFF_SALE_GRACE_MINUTES` |
| Bảng, cột | `snake_case`, bảng số nhiều | `booking_foods.unit_price` |

### Đường dẫn REST

- Dùng tiền tố `/v1` trong controller. Context path của Spring là `/api`. Axios đã thêm phiên bản nên wrapper chỉ ghi đường dẫn tài nguyên.
- Đặt tên collection ở số nhiều, dùng kebab-case cho từ ghép, ví dụ `/refund-requests`. Trường JSON và tham số query dùng camelCase.
- Đặt tài nguyên cha trước tài nguyên con, ví dụ `/rooms/{roomId}/seats`. Dùng query để lọc và phân trang từ 1, trả danh sách trong `result.data`.
- Dùng động từ cho thao tác nghiệp vụ như `POST /bookings/{id}/cancel`. API quản trị đặt dưới `/admin`. Phân quyền trong controller và service.
- Xem [quy ước API](../04-api/conventions.md) và [danh sách endpoint](../04-api/endpoints.md).

### Khi nào tạo DTO mới

- Luôn trả DTO, không trả entity. Entity có quan hệ lazy và `open-in-view` đã tắt, trả entity gây lỗi khi serialize.
- Tạo request DTO khi body có từ hai trường trở lên hoặc cần validate. Body một trường có thể nhận `Map<String, String>` như các route hoàn tiền cũ, nhưng nên dùng DTO cho route mới.
- Thêm trường vào response hiện có khi frontend cần thêm dữ liệu của cùng đối tượng. Tạo response mới khi màn hình cần một hình dạng khác hẳn (ví dụ `StaffDashboardResponse`).
- Map bằng MapStruct trong `mapper/`. Trường phẳng hóa từ quan hệ (`BookingResponse.paymentStatus` lấy từ `payment.paymentStatus`) khai báo bằng `@Mapping`.
- Validate bằng Jakarta Validation (`@NotBlank`, `@Valid`) và thêm `@Valid` ở tham số controller.

### Nghiệp vụ

- Inject bằng constructor (`@RequiredArgsConstructor` của Lombok).
- `@PreAuthorize` cho role đặt trên controller, không đặt trên service. Kiểm tra chủ sở hữu và chi nhánh trong service bằng `CurrentUserProvider`, `BookingAccessPolicy`, `RefundPolicy`. Đã đăng nhập nhưng không đủ quyền thì ném `ACCESS_DENIED` (403), không dùng `UNAUTHORIZED` (401) vì frontend gặp 401 sẽ đi refresh token.
- Ném `AppException(ErrorCode.X)`. Mã lỗi mới chọn đúng HTTP status, thông báo cho người dùng viết tiếng Việt.
- Thời gian: `LocalDateTime.now(clock)` với `Clock` được inject. Không gọi `LocalDateTime.now()` trong nghiệp vụ.
- Tác động ngoài (STOMP, Redis, email) chạy sau commit. Xem [backend.md](../03-architecture/backend.md#transaction).
- Đổi giữ ghế, thanh toán, hoàn tiền hoặc tồn kho thì kiểm tra khóa DB, chủ sở hữu khóa Redis, rollback, retry và xử lý sau commit. Tái sử dụng `BookingTransactionEffects` và `BookingReleaseService`.
- Tiền dùng `BigDecimal`, không dùng `double`.

### Định dạng

Spotless dùng Cleanthat để kiểm tra import thừa ở phase `validate` của Maven. `ratchetFrom` giới hạn kiểm tra ở các file Java trong `src/main/java` và `src/test/java` đã thay đổi từ commit `bf27d26c04b17780279ead08e392de319651e475`. Spotless không định dạng lại mã Java.

```powershell
.\mvnw.cmd spotless:apply   # xóa import thừa
.\mvnw.cmd spotless:check   # chỉ kiểm tra
```

Không sửa mã MapStruct sinh trong `target/`.

## Frontend

### Cấu trúc và đặt tên

| Loại | Quy ước | Ví dụ |
| --- | --- | --- |
| Component, trang | PascalCase `.jsx`, một component chính mỗi file | `BookingCard.jsx`, `StaffSeatStep.jsx` |
| Hook | `useTên.js` | `useModalDialog.js`, `useActiveBranches.js` |
| Hàm thuần, hằng | camelCase `.js` | `cinemaTime.js`, `staffBookingUtils.js` |
| CSS trang khách | Cùng tên với trang, import trong trang | `MyBookingsPage.css` |
| CSS khu vận hành | File trong `src/styles/ops/`, nạp qua `@import` ở `components/Ops/ops.css`, không import trong trang | `styles/ops/counter.css` |
| Thư mục trang | `src/pages/<Khu>/`, khu nhỏ tách thư mục con | `pages/Staff/booking/`, `pages/Staff/checkin/` |

Trang lớn giữ state, effect và gọi API ở component cha. Component con chỉ nhận props, hàm thuần tách ra file `*Utils.js` để test được. `StaffBookingPage` và `CheckInPage` là mẫu.

### Gọi API

- Chỉ gọi qua wrapper trong [src/api/index.js](../../frontend/src/api/index.js). Thêm hàm vào nhóm tương ứng thay vì gọi `axiosClient` trong trang.
- Đọc dữ liệu ở `response.data.result`. Tải file dùng `responseType: 'blob'`.
- Request không được gắn token dùng `skipAuth: true`.
- Khi nhiều lần gọi có thể chồng nhau (ô tìm kiếm, tự làm mới), chỉ nhận phản hồi của lần gọi mới nhất.

### Icon

- Chỉ dùng **Lucide** (`lucide-react`) qua export tập trung trong [CinemaIcons.jsx](../../frontend/src/components/Common/CinemaIcons.jsx). Cần icon mới thì thêm export ở đó.
- Không viết `<svg>` hay `<path>` trong trang hoặc component. Ngoại lệ duy nhất là `MoviePTITLogoIcon` trong `CinemaIcons.jsx`.
- Không dùng emoji (🎬, 🍿, ✅...) làm icon cho nút, menu, badge, tiêu đề hay điều khiển.

### Màu và CSS

- Không thêm mã màu hex ngoài `src/styles/tokens.css`. Dùng `var(--...)`, kể cả trong `style={{}}`.
- `npm run lint` chạy `lint:tokens`, lệnh này thất bại khi một file có nhiều mã hex hơn mức trong `design-tokens-baseline.json`. Sau khi thay mã hex bằng token, chạy `npm run lint:tokens -- --update` để hạ mức. Mức chỉ được giảm.
- Khu vận hành theo [ops-design-system.md](../03-architecture/ops-design-system.md), kiểm bằng `npm run lint:ops`.
- Không dùng Tailwind hay PostCSS.

### Component và trải nghiệm

- Màn vận hành dùng `OpsPage`, `DataTable` trong `OpsPanel flush`, `FilterBar`, `Field` và `OpsDialog`. Dùng `OpsDrawer` để xem chi tiết, `OpsConfirm` cho xác nhận và `StateBlock` cho tải, lỗi hoặc rỗng. Trang khách dùng các thành phần trong `components/Common`. Danh sách ở [frontend.md](../03-architecture/frontend.md#thành-phần-dùng-chung).
- Mọi màn hình có trạng thái đang tải, lỗi và rỗng.
- Thao tác được bằng bàn phím, focus nhìn thấy được, nút chỉ có icon có `aria-label`, nhóm nút chọn một dùng `aria-pressed`.
- Thời gian dùng `src/utils/cinemaTime.js`. Không tự tính "hôm nay" bằng `new Date()`.
- Màn hình dùng chung (`BookingManagement`, `NotificationPage`, các trang Admin) phải kiểm tra cả biến thể ADMIN, MANAGER và STAFF.
- Test của `BookingManagement` giả lập `useState` theo thứ tự khai báo, nên thêm state mới ở cuối component.

### Lint

ESLint 9 (`eslint.config.js`): `@eslint/js` recommended, `react-hooks`, `react-refresh` cho Vite. `no-unused-vars` bỏ qua tên bắt đầu bằng chữ hoa hoặc `_`. `CinemaIcons.jsx` có ngoại lệ cho HOC `withLucideDefaults`. Chưa có Prettier, giữ định dạng giống file đang sửa.

```powershell
npm run lint
```

## Tài liệu

- Đầu mỗi file trong `docs/` ghi `> Đối chiếu mã nguồn ngày <YYYY-MM-DD>, commit <hash>.` Cập nhật dòng này khi đối chiếu lại.
- Mỗi chủ đề có một file nguồn. Nơi khác chỉ link tới file đó.
- Sơ đồ viết bằng Mermaid. File `.mmd` trong `docs/03-architecture/diagrams/` để xuất ảnh, xem [diagrams/README.md](../03-architecture/diagrams/README.md).
