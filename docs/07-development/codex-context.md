# Giữ ngữ cảnh khi làm việc với Codex

> Đối chiếu mã nguồn ngày 2026-12-26, commit `eeba5b0`.

Mở thư mục gốc MoviePTIT. Để quay lại công việc đang dở, mở lại cuộc trò chuyện cũ hoặc bắt đầu phiên mới trong đúng nhánh và cùng worktree. Có thể dùng câu sau trong IDE.

> Tiếp tục việc trên nhánh hiện tại. Đọc ghi chú bàn giao nếu có, so với Git và kiểm tra lại bước gần nhất trước khi làm tiếp.

## Chọn nơi lưu

| Thông tin | Nơi lưu và cách dùng |
| --- | --- |
| Quy tắc mọi phiên phải biết | [AGENTS.md](../../AGENTS.md) ở gốc. Giữ các ràng buộc, lệnh kiểm tra và đường dẫn theo luồng. |
| Kiến thức cần cho cả nhóm | Đi từ [mục lục](../README.md) đến trang nghiệp vụ, kiến trúc hoặc API. Nếu đổi quyết định kiến trúc, thêm [ADR](../08-decisions/0000-template.md). |
| Trạng thái hiện tại | Xem nhánh, HEAD, thay đổi đang chờ và file chưa theo dõi bằng Git. Trạng thái PR và CI cần kiểm tra lại trên GitHub. |
| Công việc còn dở trên máy | Ghi chú ngắn theo nhánh trong `.ai/`. Khi bàn giao sang máy khác, chuyển phần cần chia sẻ vào tài liệu hoặc PR đã được phép. |

Codex tìm [hướng dẫn dự án](https://learn.chatgpt.com/docs/agent-configuration/agents-md) từ gốc đến thư mục làm việc khi khởi động. Các liên kết trong hướng dẫn giúp chọn tài liệu để đọc theo việc. [Bộ nhớ cá nhân](https://learn.chatgpt.com/docs/customization/memories) có thể hỗ trợ gợi nhớ. Quy tắc chung vẫn nằm trong Git để các thành viên dùng được khi bộ nhớ tắt.

## Lưu tiến độ

Với việc kéo dài qua nhiều phiên, yêu cầu Codex “Lưu tiến độ của việc này trước khi dừng”. Codex chạy hai lệnh sau ở gốc rồi điền vào file được báo.

```powershell
git status -sb
node .codex/context.mjs --init
```

Ví dụ, nhánh `fix/seat-labels` dùng `.ai/context-fix--seat-labels.md`. [Script](../../.codex/context.mjs) chỉ tạo mẫu nếu Git bỏ qua file và file chưa tồn tại. Chạy lại giữ nguyên nội dung. Mỗi worktree có thư mục `.ai/` riêng.

Ghi lại mục tiêu có thể kiểm chứng, phạm vi, quyết định và lý do, phần đã làm, lệnh đã chạy kèm kết quả, điều chưa xác minh và bước tiếp theo. Cập nhật HEAD và thời điểm sau mỗi mốc. Chia việc lớn thành các mốc có thể kiểm tra độc lập theo [mẫu kế hoạch của OpenAI](https://developers.openai.com/cookbook/articles/codex_exec_plans). Đánh dấu **đã xong** khi hoàn tất để phiên sau không tự làm lại.

Chỉ ghi phần cần thiết để một phiên khác có thể tiếp tục. Không chép lịch sử chat, diff, log thô, dữ liệu khách hàng, giá trị `.env`, OTP, QR hay token. Ghi chú cục bộ không thay thế kiểm thử và không chuyển tiếp quyền commit, push, merge hoặc thao tác dữ liệu.

## Mở lại hoặc nén hội thoại

1. Kiểm tra yêu cầu mới nhất và `git status -sb`. Nếu cần, chạy `node .codex/context.mjs` để tìm ghi chú. Lệnh này chỉ đọc. Khi ở thư mục con, chạy từ gốc Git.
2. Nếu đang tiếp tục cùng việc, so sánh nhánh, HEAD và trạng thái trong ghi chú với `git diff --stat`, `git diff --cached --stat` và file chưa theo dõi. Khi HEAD đã đổi, xem thay đổi liên quan và chạy lại kiểm tra cần thiết. Bỏ qua phần đã lỗi thời, nhánh trùng tên hoặc mục tiêu khác. Không tự chuyển nhánh theo ghi chú.
3. Khi không có ghi chú phù hợp, lần từ [bản đồ điểm vào](../../AGENTS.md#bản-đồ-điểm-vào) và lịch sử Git. Chỉ hỏi thêm khi thiếu mục tiêu hay quyết định thực sự cần người dùng xác nhận.
4. Trong một chat dài, lưu mốc trước khi dùng [`/compact`](https://learn.chatgpt.com/docs/developer-commands?surface=ide) nếu giao diện hỗ trợ. Lệnh này tóm tắt hội thoại hiện tại. Với mục tiêu khác, mở chat mới theo [khuyến nghị sử dụng Codex](https://learn.chatgpt.com/guides/best-practices).

### Hook tùy chọn

[.codex/hooks.json](../../.codex/hooks.json) khai báo `SessionStart` cho `startup`, `resume`, `fork` và `compact`. [Codex yêu cầu tin cậy hook](https://learn.chatgpt.com/docs/hooks#review-and-trust-hooks) trước khi chạy. Trong Codex CLI, mở `/hooks` và xem lại lệnh `SessionStart` của dự án. Hướng dẫn trong `AGENTS.md` và hai lệnh Node vẫn dùng được khi hook chưa bật.

Hook chỉ báo nhánh, mã commit, số mục thay đổi và đường dẫn ghi chú nếu có. Nó không tự viết tóm tắt hay đưa nội dung file vào chỉ dẫn. Khi tách khỏi nhánh (detached HEAD) hoặc tên nhánh ngoài quy ước, script bỏ qua ghi chú. Chuyển nhánh giữa phiên thì kiểm tra lại bằng lệnh Node.

Chạy `node --test .codex/context.test.mjs` từ gốc để kiểm tra script trên bản sao Git tạm. Nếu không có Node hoặc Git, đọc hướng dẫn gốc và xác minh trực tiếp các file liên quan trước khi tiếp tục.

## Ví dụ kiểm chứng mà không cần chat cũ

Với câu hỏi “Tại sao sơ đồ ghế có loại ghế nhưng không trả mã QR?”, xem [hợp đồng vé](../04-api/endpoints.md#suất-chiếu-và-vé). Lần từ [SeatSelectPage](../../frontend/src/pages/SeatSelect/SeatSelectPage.jsx) qua `ticketApi.getByShowtimeId` tới [TicketController](../../backend/src/main/java/com/ltweb/backend/controller/TicketController.java), [TicketMapper](../../backend/src/main/java/com/ltweb/backend/mapper/TicketMapper.java) và [TicketService](../../backend/src/main/java/com/ltweb/backend/service/TicketService.java). Kiểm tra `getTicketsByShowtimeId` trước khi suy luận từ DTO dùng chung.

Chạy `.\mvnw.cmd "-Dtest=TicketMappingTest,TicketServiceTest" test` trong `backend/` để kiểm tra cả ánh xạ hạng ghế lẫn việc ẩn thông tin soát vé. Ghi lại kết quả thực tế và màn hình còn cần kiểm tra, chẳng hạn quầy STAFF nếu thay đổi ảnh hưởng cả hai luồng.

Cách phân chia trên áp dụng [kinh nghiệm của OpenAI về tổ chức kiến thức trong repository](https://openai.com/index/harness-engineering/). Tên và vị trí ghi chú là quy ước riêng của MoviePTIT.
