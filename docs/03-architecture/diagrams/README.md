# Nguồn sơ đồ

> Đối chiếu mã nguồn ngày 2026-11-27, nhánh `docs/update-readme` (tách từ commit `926cd81`).

Thư mục chứa sơ đồ [Mermaid](https://mermaid.js.org/) và draw.io. Mỗi file `.mmd` ở đây là bản sao của một khối ` ```mermaid ` trong tài liệu, tách ra để xuất ảnh cho báo cáo và slide. GitHub và VS Code (với extension Mermaid) hiển thị trực tiếp các khối trong file `.md`.

| File nguồn | Hiển thị trong | Ảnh xuất |
| --- | --- | --- |
| `system-context.mmd` | [03-architecture/overview.md](../overview.md#sơ-đồ-khối), [README gốc](../../../README.md#kiến-trúc) | `system-context.png` |
| `use-case.mmd` | [02-domain/overview.md](../../02-domain/overview.md#người-dùng) | `use-case.png` |
| `booking-state.mmd` | [booking-lifecycle.md](../../02-domain/booking-lifecycle.md#booking), [README gốc](../../../README.md#vòng-đời-đơn) | `booking-state.png` |
| `ticket-state.mmd` | [booking-lifecycle.md](../../02-domain/booking-lifecycle.md#ticket) | `ticket-state.png` |
| `payment-state.mmd` | [booking-lifecycle.md](../../02-domain/booking-lifecycle.md#payment) | `payment-state.png` |
| `booking-online-sequence.mmd` | [booking-lifecycle.md](../../02-domain/booking-lifecycle.md#đặt-vé-online) | `booking-online-sequence.png` |
| `refund-sequence.mmd` | [payment-refund.md](../../02-domain/payment-refund.md#hoàn-qua-vnpay) | `refund-sequence.png` |
| `erd.mmd` | [05-database/erd.md](../../05-database/erd.md) | `erd.png` |

## Bộ sơ đồ C4

> Đối chiếu mã nguồn ngày 2026-12-31, nhánh `dev`, commit `7101640`.

Mở [c4-architecture.drawio](c4-architecture.drawio) trong diagrams.net hoặc extension draw.io. File có bốn trang, chọn bằng tab bên dưới canvas. Các ảnh PNG được xuất trực tiếp từ draw.io ở độ phân giải 2×.

| Trang | Phạm vi | Ảnh xuất |
| --- | --- | --- |
| L1 — System Context | Khách hàng, STAFF, MANAGER, ADMIN và các hệ thống Google, VNPay, Gmail SMTP. | [c4-architecture.png](c4-architecture.png) |
| L2 — Container | Frontend SPA, backend Spring Boot, MySQL, Redis, kho ảnh cục bộ và giao thức kết nối. | [c4-architecture-l2-container.png](c4-architecture-l2-container.png) |
| L3 — Backend Component | Các nhóm service, trách nhiệm, tầng dữ liệu, bảo mật, realtime, sự kiện và tích hợp. | [c4-architecture-l3-component.png](c4-architecture-l3-component.png) |
| L4 — Code — Online Checkout | Class, interface, method và quan hệ trong luồng `POST /api/v1/bookings`. | [c4-architecture-l4-code.png](c4-architecture-l4-code.png) |

Level 4 tập trung vào luồng tạo đơn online; không phải sơ đồ class của toàn bộ backend. Tên class, interface và method được đối chiếu với `BookingController`, `BookingService`, `BookingCheckoutService` cùng các dependency liên quan. Các nhóm logic ở Level 3 cùng thuộc một ứng dụng Spring Boot và dùng chung database.

## Sửa sơ đồ

Sửa khối Mermaid trong file `.md` trước, rồi chép đúng nội dung khối đó sang file `.mmd` tương ứng trong cùng commit. Hai bản phải giống nhau từng dòng. Kiểm tra nhanh với ERD:

```bash
diff <(awk '/^```mermaid$/{f=1;next} /^```$/{if(f){exit}} f' docs/05-database/erd.md) docs/03-architecture/diagrams/erd.mmd
```

## Xuất ảnh PNG

Dùng Mermaid CLI. Lần đầu chạy, `npx` tải Chromium nên mất vài phút.

```powershell
cd docs/03-architecture/diagrams
npx -y @mermaid-js/mermaid-cli -i erd.mmd -o erd.png -w 2400 -b white
```

Xuất tất cả:

```powershell
Get-ChildItem *.mmd | ForEach-Object { npx -y @mermaid-js/mermaid-cli -i $_.Name -o ($_.BaseName + ".png") -w 2400 -b white }
```

Cách không cần cài đặt: dán nội dung `.mmd` vào [mermaid.live](https://mermaid.live), tải PNG hoặc SVG.

Ảnh `.png` đặt cùng thư mục, cùng tên với file nguồn, và commit cùng lúc với nguồn. Báo cáo và slide dùng ảnh ở đây, không chụp màn hình sơ đồ.

Sơ đồ vẽ bằng draw.io thì lưu file `.drawio` cùng thư mục và xuất `.png` cùng tên.
