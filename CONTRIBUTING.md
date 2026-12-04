# Làm việc cùng nhau

Dành cho người trong nhóm. Agent đọc `AGENTS.md`; hai file nói cùng một quy trình.

## Cài đặt một lần
1. Cài Docker Desktop, Java 21, FFmpeg, Node 24, pnpm 9, `gh` (GitHub CLI), Claude Code.
2. `gh auth login`, rồi clone repo.
3. Bật hook của repo: `git config core.hooksPath .githooks`
4. Tạo `backend/.env` từ `backend/.env.example`, `web/.env` từ `web/.env.example`.
5. Mở Claude Code ở thư mục gốc; skill dự án (`/start-task`, `/lms-review`...) tự có.

## Một ngày
| Giờ | Việc |
| --- | --- |
| 9:00 | Đồng bộ 15 phút: hôm qua merge gì, hôm nay làm issue nào, PR nào đang chờ ai |
| Sáng | Làm issue của mình (vòng bên dưới) |
| 13:00 | Lượt review: duyệt hết PR đang chờ mình |
| Chiều | Làm tiếp |
| 18:00 | Lượt review thứ hai |
| 22:00 | `main` phải xanh; ai làm đỏ thì sửa trước khi làm việc khác |

## Vòng làm một issue
1. Lấy issue trên board (cột Todo, đã giao cho mình), kéo sang In progress.
2. Trong Claude Code: `/start-task <số issue>`. Agent tạo nhánh `<type>/<issue>-<slug>` từ `origin/main`, đọc
   issue và `AGENTS.md` của module, đề xuất cách chia PR.
3. Test trước, rồi code. Đọc và hiểu mọi dòng agent viết: bạn bảo vệ code này khi vấn đáp.
4. `/lms-review`: chạy kiểm tra, review tiêu chuẩn, đặc tả, bảo mật; ghi dấu cho HEAD. Sửa đến khi qua.
5. `git push`, mở PR (agent điền mẫu). Gắn `Closes #<issue>`. Reviewer tự được gán theo CODEOWNERS.
6. Reviewer duyệt → squash merge → xóa nhánh. Issue tự đóng.

## PR
- Tối đa 400 dòng thêm vào mã sản phẩm (`scripts/pr-size.sh` đếm), một mục đích, một module. CI chặn nếu vượt.
- Tính năng lớn: chuỗi PR nối tiếp (domain → persistence → REST → web), PR sau ghi `Depends on #x`.
- Mỗi người tối đa 3 PR đang mở.
- Tiêu đề: `feat(course): sắp xếp lại bài (#12)`. Không có dòng ghi công AI.

## Review
- Reviewer chính theo bảng; trả lời trong 2 giờ (ít nhất ở lượt 13:00 và 18:00). Quá 2 giờ, ai rảnh duyệt thay.
- So sha trong mục "Agent review" của PR với HEAD của PR. Lệch thì yêu cầu chạy lại `/lms-review`.
- Đọc theo thứ tự: test → domain → use case → adapter. Hỏi "vì sao" khi không giải thích được.
- Đổi `contracts/` hoặc `shared/`: mọi bên dùng phải duyệt.

| Người | Module | Review chéo |
| --- | --- | --- |
| Định @Chinh-de | shared, identity, course, media, learning, assessment, engagement, hạ tầng | payment, promotion |
| Phúc @minucedev | payment | promotion |
| Huy @HuyTrieuNg | promotion | payment |
| Phong @LeTrungPhong | flashcard | review |
| Mirinda @NSM177 | review | flashcard |

## Cần thứ của module khác
Không sửa module người khác. Mở issue mẫu **Contract change**, giao cho chủ module, nhắn trong nhóm. Trong lúc chờ,
dùng stub hoặc fake đang có.

## Kẹt quá 1 giờ
Nhắn nhóm kèm link issue và lỗi. Kẹt vì người khác thì nói ngay trong đồng bộ 9:00, không đợi.
