# Đặc tả module flashcard
**Chủ:** Phong (@LeTrungPhong). **Review chéo:** Mirinda (@NSM177).

## Trách nhiệm
Bộ thẻ gắn với khóa, thẻ hai mặt, ôn ngắt quãng (Leitner), danh sách thẻ đến hạn; tùy chọn: AI soạn thẻ nháp
qua `TextGenerator`, người dùng duyệt rồi mới lưu.

## Contract
Chưa có contract riêng.

## Dùng của module khác
`CourseParticipants.studentIds`, `CourseMembershipQuery`, `CurrentUserProvider`, `shared` `TextGenerator`; phần AI thêm `LessonContentQuery`, `CourseOutlineQuery` (chỉ khóa đã
xuất bản).

## Bất biến
- Chỉ người đang học hoặc dạy khóa mới xem được bộ thẻ của khóa; kiểm tra trong use case.
- Lịch ôn là của riêng từng người.
- Không lấy câu hỏi hay đáp án từ assessment.

## Thứ tự làm
Bộ thẻ và thẻ -> lịch ôn -> persistence -> REST -> web -> AI.

## Luật nghiệp vụ
1. Người quản lý khóa (`CourseMembershipQuery`) tạo, sửa, xóa bộ thẻ và thẻ của khóa.
2. Thẻ: mặt trước 1-500 ký tự, mặt sau 1-2000; bộ thẻ tối đa 200 thẻ.
3. Người đang học hoặc là thành viên khóa mới xem được bộ thẻ.
4. Leitner 5 hộp, khoảng cách 1, 2, 4, 8, 16 ngày. Nhớ: lên một hộp; quên: về hộp 1. Thẻ chưa ôn là đến hạn.
5. Chỉ ghi kết quả cho thẻ đang đến hạn. Trạng thái ôn là của riêng từng người.

## API
| Method, đường dẫn | Ai | Vào | Ra |
| --- | --- | --- | --- |
| `GET /courses/{courseId}/decks` | người học, thành viên | | `[{id, title, cardCount, dueCount}]` |
| `POST /courses/{courseId}/decks` | quản lý khóa | `{title}` | `deck` |
| `PUT`, `DELETE /decks/{deckId}` | quản lý khóa | `{title}` | `deck` hoặc 204 |
| `GET /decks/{deckId}/cards` | người học, thành viên | | `[{id, front, back}]` |
| `POST /decks/{deckId}/cards` | quản lý khóa | `{front, back}` | `card` |
| `PUT`, `DELETE /cards/{cardId}` | quản lý khóa | `{front, back}` | `card` hoặc 204 |
| `GET /decks/{deckId}/due` | người học, thành viên | | `[{id, front, back, box}]` |
| `POST /decks/{deckId}/drafts` (tùy chọn) | quản lý khóa | `{lessonId}` | `[{front, back}]`, chưa lưu |
| `POST /cards/{cardId}/review` | người học, thành viên | `{remembered}` | `{box, dueAt}` |

## Dữ liệu
- `decks(id pk, course_id, title, created_at)`
- `cards(id pk, deck_id fk, front, back, position)`
- `review_states(user_id, card_id fk, box, due_at, version, primary key (user_id, card_id))`

## Web
`FlashcardManager` (`/teach/:courseId/flashcards`), `FlashcardStudy` (`/learn/:courseId/flashcards`),
`FlashcardEntry` (lối vào ở trang học), `FlashcardManageLink` (lối vào ở tab Cài đặt).

## Tiêu chí chấp nhận
- [ ] Mỗi luật 1-5 có test, dùng `Clock` cố định.
- [ ] Người ngoài khóa không đọc được thẻ.

## Tùy chọn (làm sau cùng)
AI soạn thẻ nháp từ bài đọc qua `TextGenerator`; người soạn duyệt rồi mới lưu.

## Quy ước chung
- Mỗi use case có input interface; không presenter (ADR-0014).
- API có tiền tố `/api/v1`, JSON camelCase; lỗi theo `ApiExceptionHandler`. Phân trang dùng `PageQuery`, `PageResult`.
- Code đặt theo tầng (ADR-0015): `domain/flashcard/`, `application/{usecase,query,port}/flashcard/`, `infrastructure/<loại>/flashcard/`, `presentation/rest/flashcard/`, bean trong `config/FlashcardConfig.java`. Interface, DTO nghiệp vụ khác dùng ở `application/api/flashcard/`, event ở `application/event/flashcard/`.
- Bảng nằm trong schema `public`, migration `V<yyyyMMddHHmm>__flashcard_<việc>.sql`, không `create schema`. Được dùng FK tới bảng của nghiệp vụ khác.
- Quyền kiểm tra trong use case. Không có quyền thì `ForbiddenException`, không thấy thì `NotFoundException`.
- Web: code ở `web/src/features/flashcard/`, kiểu dữ liệu trong `features/flashcard/types.ts`, gọi API qua `shared/api/http.ts`.
