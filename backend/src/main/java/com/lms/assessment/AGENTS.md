# Module assessment

**Chủ:** Phong (@LeTrungPhong). **Review chéo:** Mirinda (@NSM177). Schema: `assessment`.

## Trách nhiệm
Ngân hàng câu hỏi 4 loại; đề theo ma trận (số câu theo chủ đề và độ khó), đảo câu; làm bài có giờ, tự lưu, tự nộp
khi hết giờ; chấm tự động nhiều cách; lịch sử làm bài; bài tập tự luận nộp file, chấm, nhận xét, hoàn tác lần sửa
điểm gần nhất; nhắc hạn; soạn câu hỏi nháp bằng AI.

## Contract (đóng băng)
| Contract | Loại | Bên dùng |
| --- | --- | --- |
| `CourseScores` | query | engagement |
| `CourseStudents` | SPI, learning cài đặt | assessment |
| `QuizAccessPolicy` | SPI, learning cài đặt | assessment |
| `QuizGraded` | event | learning, engagement |
| `AssignmentPublished`, `AssignmentGraded`, `AssignmentDueSoon` | event | engagement |
| cài đặt `QuizCatalog` (của course), `MediaAudience` (của media) | SPI | course, media |

## Bất biến
- Đáp án không bao giờ gửi xuống trình duyệt, kể cả trong lịch sử.
- Một lần làm chỉ nộp thành công một lần (khóa hàng); hết giờ thì server tự nộp.
- Chấm theo `ScoringStrategy` chọn qua cấu hình, không `switch` trong use case.
- Lưu điểm và ghi `QuizGraded` trong cùng transaction.

## Việc chung
Giữ `infra/demo/lms.postman_collection.json` đồng bộ với REST; chạy Postman mỗi tối.

## Thứ tự làm
Ngân hàng câu hỏi → đề + ma trận (Builder) → bắt đầu lần làm + tự lưu → nộp + chấm (Strategy) → tự nộp hết giờ →
lịch sử → bài tập + chấm + hoàn tác (Command) → nhắc hạn → AI.

Tham chiếu: `git ls-tree -r --name-only reference-v1 -- backend/src/main/java/com/lms/assessment`.
