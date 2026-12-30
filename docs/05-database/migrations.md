# Migration

> Đối chiếu mã nguồn ngày 2026-12-30, nhánh `refactor/standardize-rest-api` (tách từ commit `508bae7`).

Schema do Flyway quản lý ([ADR-0005](../08-decisions/0005-flyway-owns-schema.md)). Các bước thêm một migration mới nằm trong [add-migration.md](../07-development/how-to/add-migration.md). File này mô tả quy tắc và lịch sử.

## Quy tắc

- Migration nằm trong [backend/src/main/resources/db/migration](../../backend/src/main/resources/db/migration) và chạy tự động khi backend khởi động, trước khi Hibernate kiểm tra entity (`ddl-auto: validate`).
- Tên file: `V{n}__mo_ta_bang_chu_thuong.sql`, `n` tăng dần liên tục, hai dấu gạch dưới. Ví dụ `V8__food_categories.sql`.
- **Không sửa file đã phát hành.** Flyway lưu checksum từng file trong `flyway_schema_history`. Sửa file đã chạy làm backend dừng với `checksum mismatch` trên mọi máy đã chạy file đó. Mọi thay đổi đi vào một file mới.
- Không sửa schema bằng code lúc chạy, không bật `ddl-auto: update`, không sửa bảng bằng tay trên database dùng chung.
- Đặt tên ràng buộc và index giống trong `@Table` của entity: `uk_<bảng>_<cột>`, `idx_<bảng>_<cột>`, `chk_<bảng>_<ý nghĩa>`, `fk_<bảng>_<đích>`.
- Thêm giá trị enum trong Java thì thêm migration cập nhật cột `ENUM` hoặc `CHECK` tương ứng (V3, V7 là ví dụ).
- Kết nối MySQL đặt `time_zone = '+07:00'`, nên `CURRENT_TIMESTAMP` trong migration là giờ rạp.
- Migration phải chạy được trên cả database rỗng lẫn database đã có dữ liệu. Khi siết ràng buộc, kiểm tra dữ liệu trước và dừng bằng `SIGNAL SQLSTATE '45000'` với thông báo rõ ràng, thay vì để lỗi khóa ngoại khó hiểu.

## Các version đã phát hành

| Version | Nội dung |
| --- | --- |
| [V1__baseline_schema](../../backend/src/main/resources/db/migration/V1__baseline_schema.sql) | Toàn bộ schema cho database rỗng: bảng, index, CHECK, khóa ngoại. |
| [V2__legacy_catch_up](../../backend/src/main/resources/db/migration/V2__legacy_catch_up.sql) | Đưa database có từ trước Flyway về đúng V1. Gộp các script chạy tay trước đây: marker lần hoàn VNPay trong `payments`; cờ `promotion_usage_reserved`, `spending_recorded`; `users.role` thành VARCHAR với `chk_users_role`; bảng và cột còn thiếu; index; NOT NULL; CHECK; khóa ngoại `branch_id` của `users`, `foods`, `promotions`. Mỗi bước kiểm tra trước khi đổi, nên trên database tạo từ V1 file này không thay đổi gì. |
| [V3__money_precision_and_enum_checks](../../backend/src/main/resources/db/migration/V3__money_precision_and_enum_checks.sql) | Mọi cột tiền thành `DECIMAL(15,2)`. `refund_gateway_status` thống nhất `VARCHAR(20)`. Thêm CHECK cho `payment_status`, `refund_gateway_status`. |
| [V4__notification_reads](../../backend/src/main/resources/db/migration/V4__notification_reads.sql) | Bảng `notification_reads`. Chép trạng thái đã đọc cũ cho mọi người nhận hợp lệ, rồi bỏ `notifications.read_at`. |
| [V5__payment_events](../../backend/src/main/resources/db/migration/V5__payment_events.sql) | Bảng nhật ký `payment_events`. |
| [V6__room_seat_capacity](../../backend/src/main/resources/db/migration/V6__room_seat_capacity.sql) | Tính lại `seat_capacity` bằng số ghế thật, thêm CHECK không âm. |
| [V7__audit_refund_requested](../../backend/src/main/resources/db/migration/V7__audit_refund_requested.sql) | Thêm `REFUND_REQUESTED` vào ENUM `audit_logs.action`. |

## Database rỗng

Tạo schema `cinema` (utf8mb4) rồi khởi động backend. Flyway chạy V1 tới V7.

## Database có từ trước

Với database đã có bảng nhưng chưa có `flyway_schema_history`, cấu hình `baseline-on-migrate: true` và `baseline-version: 1` làm Flyway ghi mốc V1 mà không chạy V1, rồi chạy V2 trở đi.

Database phải dùng khóa chính `id` và đã tách bảng `payments` trước khi Flyway tiếp quản. Với schema cũ hơn, xem [hướng dẫn cho database rất cũ](#database-rất-cũ).

Trước lần đầu khởi động phiên bản có Flyway, sao lưu database.

V2 kiểm tra dữ liệu trước khi siết ràng buộc và dừng với thông báo cụ thể nếu gặp NULL bắt buộc, tên thể loại hoặc mã QR trùng, chi nhánh mồ côi, giá trị âm hoặc ngoài khoảng. V2 chỉ tự chuẩn hóa các NULL có một nghĩa duy nhất:

| Cột | NULL thành |
| --- | --- |
| `promotions.used_count` | `0` |
| `foods.active`, `promotions.active` | `0` (ứng dụng vốn coi NULL là không hoạt động) |
| `users.status` | `ACTIVE` |
| `users.role` | `USER` |
| `bookings.discount_amount` | `0` |

Marker lần hoàn trong V2 không sửa lịch sử. Đơn `REFUNDED` từ phiên bản cũ có marker null không phải bằng chứng VNPay đã hoàn, cần đối soát riêng, không gửi lại hàng loạt.

Sau V2, xóa chi nhánh còn nhân viên, món hoặc khuyến mãi bị khóa ngoại chặn, và tạo thể loại trùng tên trả lỗi ràng buộc.

## Khi migration dừng giữa chừng

MySQL không rollback DDL, nên một migration lỗi có thể đã chạy một phần. Mọi bước của V2 và V3 kiểm tra trước khi đổi nên chạy lại được.

1. Đọc thông báo lỗi trong log, sửa dữ liệu theo thông báo.
2. Xóa dòng ghi nhận lỗi:

   ```sql
   DELETE FROM flyway_schema_history WHERE success = 0;
   ```

3. Khởi động lại backend.

## Database rất cũ

Nếu database còn dùng khóa chính `branch_id`, `movie_id`, `booking_id` hoặc lưu thông tin thanh toán trực tiếp trong `bookings`, cần nâng cấp schema trước khi khởi động backend có Flyway. Các script thủ công và thứ tự thực hiện được lưu trong lịch sử Git tại commit `508bae7`. Xem hướng dẫn bằng `git show 508bae7:docs/05-database/migrations.md`. Sao lưu database và dừng backend trước khi xử lý.

## Kiểm tra sau khi đổi schema

- `mvn test` gồm `RepositoryQueryValidationTest` (kiểm tra mọi JPQL không cần MySQL) và các test ràng buộc schema.
- Khởi động thử trên database rỗng và trên một bản sao có dữ liệu.
- `PaymentPersistenceIntegrationTest` chạy trên bản sao MySQL, Flyway tự migrate bản sao khi test khởi động. Xem [testing.md](../07-development/testing.md#test-cần-mysql).
