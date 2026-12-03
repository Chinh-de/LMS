Closes #

## Làm gì
<!-- 1–3 câu: thay đổi hành vi nào, cho ai. -->

## Vì sao làm như vậy
<!-- Lựa chọn thiết kế chính, phương án đã bỏ. Có pattern thì ghi tên và file docs/patterns. -->

## Cách kiểm tra
<!-- Test đã thêm; lệnh đã chạy; bước thử tay nếu có (Postman, web). -->

## Phụ thuộc
<!-- "Depends on #x" nếu là PR nối tiếp; để trống nếu không. -->

## Agent review
<!-- /lms-review dán báo cáo vào đây. Reviewer: sha phải trùng HEAD của PR. -->
Reviewed sha: 

## Checklist
- [ ] Một mục đích, một module, ≤ 400 dòng mã sản phẩm
- [ ] Test viết trước và đã thấy fail
- [ ] `./mvnw verify` / `pnpm check` xanh với phần đã sửa
- [ ] Không đổi `contracts/` (hoặc: có issue contract-change và bên dùng duyệt)
- [ ] Đổi kiến trúc có ADR; có pattern thì có `docs/patterns/`
- [ ] Không có dòng ghi công AI, không có `.env` hay khóa bí mật
