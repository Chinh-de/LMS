---
name: lms-review
description: Review tùy chọn trước khi push trong dự án LMS. Kiểm tra nhánh, kích thước PR, chạy build/test, review tiêu chuẩn + đặc tả + bảo mật + contract bằng subagent. Chỉ dùng khi người dùng gõ /lms-review hoặc yêu cầu review.
---

# /lms-review

Mục tiêu: một PR nhỏ, đúng luật, đúng issue, an toàn, trước khi rời máy.
Không sửa code trong lúc review; báo cáo xong mới hỏi người dùng có muốn sửa không.

## 1. Điều kiện nhánh (dừng nếu sai)
- `git fetch origin`. Nhánh hiện tại không phải `main`; tên khớp `^(feat|fix|refactor|chore|docs|test)/[0-9]+-[a-z0-9-]+$`.
- Không còn thay đổi chưa commit (`git status --porcelain` rỗng). Có thì hỏi người dùng commit trước.
- Nhánh chứa `origin/main` mới nhất (`git merge-base --is-ancestor origin/main HEAD`). Nếu không: đề nghị
  `git rebase origin/main` và dừng. Ngoại lệ: PR nối tiếp có base là nhánh PR trước; khi đó dùng nhánh đó làm BASE.
- Số issue lấy từ tên nhánh. `gh issue view <n> --json title,body,labels` để có tiêu chí chấp nhận.

## 2. Kích thước và phạm vi
- `scripts/pr-size.sh <BASE>`. Vượt 400 dòng là lỗi chặn (trừ khi người dùng xác nhận sẽ gắn `size-exception`).
- `git diff --name-only <BASE>...HEAD`: liệt kê module bị chạm. Chạm hơn một module backend là lỗi chặn, trừ
  `docs/`, test kiến trúc, hoặc issue ghi rõ.

## 3. Kiểm tra máy
- Có file trong `backend/` thay đổi: `cd backend && ./mvnw -q verify` (cần Docker). Không chạy được thì ghi rõ lý do
  vào báo cáo, không coi là qua.
- Có file trong `web/` thay đổi: `cd web && pnpm check`.

## 4. Review song song (gửi các Agent trong MỘT lượt)
Đưa mỗi agent: diff (`git diff <BASE>...HEAD`), danh sách file, và đường dẫn tài liệu cần đọc. Không đưa kết luận
của mình. Mỗi agent trả danh sách phát hiện: file:dòng, mô tả, mức (`blocking` | `should` | `nit`), lý do.

1. **Tiêu chuẩn**: đọc `AGENTS.md` gốc, `docs/modules/<module>.md` của module bị chạm (nếu có), `web/AGENTS.md` nếu có web. Kiểm 9 luật
   kiến trúc, nhất là các luật "(review)": controller mỏng, listener idempotent, quyền trong use case, không join
   chéo schema, không interface thừa, pattern có lý do. Test viết cho mọi tiêu chí chấp nhận.
2. **Đặc tả**: so diff với tiêu chí chấp nhận của issue và mục liên quan trong đặc tả. Tiêu chí nào chưa có test
   hoặc chưa làm. Thứ gì làm thêm ngoài issue.
3. **Bảo mật**: chỉ đọc mã, không tạo file báo cáo, không chạy code của dự án. Tập trung: phân quyền theo khóa, lộ đáp án, link media, JWT, injection, file upload.
4. **Contract** (chỉ khi diff chạm `application/api/**`, `application/event/**`, `application/shared/**` hoặc `kernel/**`): thay đổi có phải chỉ thêm
   không; liệt kê bên dùng theo `docs/contracts/README.md` và `.github/CODEOWNERS`; có issue `contract-change` chưa.

## 5. Xác minh chéo
Gửi các phát hiện `blocking` và `should` cho một agent KHÁC (không phải agent đã tìm ra) để xác minh trên mã thật.
Mỗi phát hiện nhận một kết luận: `confirmed` | `needs_validation` | `rejected`. Bỏ phát hiện `rejected`.

## 6. Kết luận
Báo cáo theo mẫu dưới. Có phát hiện `blocking` + `confirmed`, hoặc bước 1–3 hỏng thì hỏi người dùng muốn sửa mục nào.

Mẫu báo cáo:

    Reviewed sha: <sha đầy đủ>
    Size: <n>/400 dòng mã sản phẩm | Module: <module>
    Checks: mvnw verify <xanh|đỏ|không chạy: lý do> | pnpm check <...>
    Issue #<n>: <k>/<m> tiêu chí có test
    Findings:
    - [should][confirmed] path/File.java:42 — mô tả
    - [nit] ...
    Security: <không phát hiện | danh sách>
    Contract: <không đổi | thêm X, cần duyệt: @...>
