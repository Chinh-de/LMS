---
name: contract-change
description: Quy trình xin hoặc làm thay đổi contract giữa các module LMS (application/api, application/event, application/shared, kernel) trong lúc contract đóng băng. Dùng khi một việc cần thứ module khác chưa cung cấp, hoặc diff chạm thư mục contracts.
---

# /contract-change

Contract đã có chỉ được **thêm**. Không đổi tên, xóa, hay đổi kiểu.

## Khi mình là bên cần
1. Kiểm tra lại: `docs/contracts/README.md` và `application/api/<nghiệp vụ>/`, `application/event/<nghiệp vụ>/` của bên kia có sẵn thứ cần chưa (đọc cả bản
   code hiện tại).
2. Chưa có: tạo issue theo mẫu `contract-change`, giao cho chủ module (xem `.github/CODEOWNERS`):
   `gh issue create --template contract-change.yml` hoặc điền body tương đương bằng `--body-file`.
3. Không sửa module của người khác. Trong lúc chờ, viết code mình qua fake trong test và ghi trong PR tiêu chí
   nào đang chờ.

## Khi mình là chủ module
1. Thêm vào `application/api/<nghiệp vụ>/` hoặc `application/event/<nghiệp vụ>/` (phương thức mới, event mới, trường mới có giá trị mặc định hợp lý).
2. Cập nhật stub của contract trong `infrastructure/stub/<nghiệp vụ>/` để app vẫn chạy, và fake trong test nếu có.
3. Cập nhật `docs/contracts/README.md` (và `docs/contracts/events.md` nếu là event).
4. PR riêng, chỉ chứa thay đổi contract; CODEOWNERS sẽ gán mọi bên dùng. Ghi `Closes #<issue contract-change>`.
5. Đổi hay xóa (không phải thêm): dừng lại, cần ADR ngắn trong `docs/adr/` và mọi bên dùng đồng ý trước.
