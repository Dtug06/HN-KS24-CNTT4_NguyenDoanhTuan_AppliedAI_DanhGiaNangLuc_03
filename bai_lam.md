# Bài làm Applied AI

Họ tên:NGuyễn Doanh Tuấn    
Mã sinh viên:
Lớp:CNTT4
Repository:
Công cụ AI đã dùng: Codex

## 1. Nhật ký dùng AI (Mục 4.4 – tối thiểu 5 dòng, mỗi dòng đủ 4 cột)

| # | Bạn hỏi / giao việc gì cho AI | AI trả lời / sinh ra gì (tóm tắt) | Bạn giữ, sửa hay bỏ – vì sao | Bạn kiểm chứng bằng cách nào (lệnh, test, kết quả) |
|---|---|---|---|---|
| 1 | Đọc thư mục dự án và PDF đề số 03 để nắm bối cảnh. | Tóm tắt yêu cầu và chỉ ra các API đã có. | Dùng phần đối chiếu để xác định việc cần làm ở mục 4.1 và 4.2. | Đối chiếu bảng API trong PDF với `TicketController.java` và `TicketService.java`. |
| 2 | Sửa ba lỗi ở mục 4.1. | Viết test tái hiện B1–B3 rồi sửa thứ tự, bước chuyển trạng thái và thời điểm ghi `resolvedAt`. | Giữ các sửa đổi trong `TicketService` để tận dụng luồng xử lý sẵn có. | Chạy `./gradlew.bat test --tests "*TicketApiTest"`. Cả 3 test thất bại trước khi sửa và đều đạt sau khi sửa. |
| 3 | Thêm API phân công trong mục 4.2. | Kiểm tra email, chuẩn hóa chữ thường, chuyển `OPEN` sang `IN_PROGRESS` và xử lý lỗi 400, 404, 409. | Dùng lại cấu trúc lỗi chung để phản hồi nhất quán với các API sẵn có. | Hai test phân công trong `TicketFeaturesTest` kiểm tra phân công, đổi người phụ trách và ba mã lỗi. Cả hai đều đạt. |
| 4 | Thêm API danh sách ticket trễ SLA. | Tính giờ mở, áp dụng ngưỡng theo độ ưu tiên và sắp xếp theo số giờ trễ. | Tính từ `createdAt` trong CSDL để xử lý được cả dữ liệu chấm. | Test `listsOnlyBreachesAndSortsByOverdueHoursThenId` đạt. Ticket bằng ngưỡng bị loại, ticket trễ bằng nhau xếp theo ID tăng dần. |
| 5 | Thêm API thống kê và kiểm tra mục 4.2. | Đếm ticket theo trạng thái và độ ưu tiên, điền 0 cho nhóm chưa có ticket. | Giữ đủ các khóa theo đặc tả để nhóm rỗng vẫn xuất hiện trong phản hồi. | Test `countsTicketsAndIncludesZeroCounts` đạt. Lệnh `./gradlew.bat test bootJar --offline --no-daemon` cho kết quả 9/9 test đạt và tạo `helpdesk.jar`. |

## 2. Lỗi đã sửa (Mục 4.1)

| Lỗi | Nguyên nhân (tệp, dòng) | Cách sửa | Test chứng minh |
|---|---|---|---|
| B1 | `TicketService.java:46` từng sắp xếp `createdAt` và `id` tăng dần. | Sắp cả hai trường giảm dần để ticket mới nhất đứng đầu, kể cả khi trùng thời điểm tạo. | `TicketApiTest.listsNewestTicketsFirstAndBreaksTiesByDescendingId` kiểm tra trang đầu và thứ tự khi trùng giờ tạo. |
| B2 | `TicketService.java:26` từng liệt kê `CLOSED` trong các bước chuyển từ `OPEN`. | Chỉ cho phép ticket `OPEN` chuyển sang `IN_PROGRESS`. | `TicketApiTest.rejectsClosingAnOpenTicket` kiểm tra mã `409 INVALID_TRANSITION` và trạng thái vẫn là `OPEN`. |
| B3 | `TicketService.java:73` từng ghi `resolvedAt` khi vào `CLOSED`. | Ghi khi vào `RESOLVED` và xóa khi mở lại sang `IN_PROGRESS`. | `TicketApiTest.recordsResolutionTimeAndClearsItOnReopen` kiểm tra cả lúc giải quyết và lúc mở lại. |

Cả 3 test đều thất bại trên mã ban đầu và đều đạt sau khi sửa. Chạy lại với
`./gradlew.bat test --tests "*TicketApiTest"` trên Windows.

## 3. Tính năng AI POST /api/ai/triage (Mục 4.3)

### Prompt hệ thống bạn dùng (dán nguyên văn)

### Bạn xử lý thế nào khi mô hình trả sai định dạng, bịa dữ liệu, hoặc dịch vụ lỗi

### Một lần AI (trợ lý lập trình) gợi ý sai và bạn phát hiện ra
