# Đặc tả module review
**Chủ:** Mirinda (@NSM177). **Review chéo:** Phong (@LeTrungPhong).

## Trách nhiệm
Chấm 1-5 sao và nhận xét khóa, điểm trung bình, phân trang; admin ẩn đánh giá vi phạm.

## Contract
Chưa có contract riêng. Điểm sao ở danh mục do web gọi REST của review.

## Dùng của module khác
`CourseParticipants.studentIds` (chỉ người đang học được đánh giá), `CourseSummaryQuery`, `UserDirectory`,
`CurrentUserProvider`, `UserPermissions` (`REVIEW_MODERATE`).

## Bất biến
- Mỗi người một đánh giá cho mỗi khóa; sửa thì ghi đè.
- Đánh giá bị ẩn không tính vào điểm trung bình.

## Thứ tự làm
Domain + use case -> persistence -> REST -> web.

## Luật nghiệp vụ
1. Chỉ người đang học khóa (`CourseParticipants.studentIds`) được đánh giá.
2. Sao 1-5; nhận xét tùy chọn, tối đa 2000 ký tự. Mỗi người một đánh giá mỗi khóa, gửi lại thì ghi đè.
3. Người viết xóa được đánh giá của mình. Người có `REVIEW_MODERATE` ẩn, hiện lại. Đánh giá bị ẩn mà được sửa vẫn ẩn.
4. Điểm trung bình (một chữ số thập phân) và số lượng không tính đánh giá bị ẩn.
5. Khóa chưa xuất bản thì API công khai trả 404.

## API
| Method, đường dẫn | Ai | Vào | Ra |
| --- | --- | --- | --- |
| `GET /courses/{courseId}/reviews` | khách | `page, size` | `{average, count, reviews: trang review}` |
| `GET /courses/{courseId}/reviews/mine` | học viên | | `review` hoặc 404 |
| `PUT /courses/{courseId}/reviews/mine` | người đang học | `{rating, comment?}` | `review` |
| `DELETE /courses/{courseId}/reviews/mine` | người viết | | 204 |
| `GET /reviews` | `REVIEW_MODERATE` | `page, size` | trang `review` kèm `courseTitle, hidden` |
| `PUT /reviews/{id}/hidden` | `REVIEW_MODERATE` | `{hidden}` | `review` |

`review`: `{id, courseId, authorName, rating, comment, updatedAt}`. Không trả email.

## Dữ liệu
- `reviews(id pk, course_id, user_id, rating, comment, hidden, created_at, updated_at, version)`;
  unique `(course_id, user_id)`; check `rating between 1 and 5`.

## Web
`CourseRating` (thẻ khóa ở danh mục, gọi `GET /courses/{courseId}/reviews?size=1` lấy `average`, `count`),
`CourseReviews` (trang giới thiệu khóa: điểm, danh sách, form cho người đang học), `ReviewModeration` (`/admin/reviews`).

## Tiêu chí chấp nhận
- [ ] Mỗi luật 1-5 có test.
- [ ] Khách xem được đánh giá khi chưa đăng nhập.
- [ ] Hai yêu cầu cùng lúc không tạo hai đánh giá.

## Quy ước chung
- Mỗi use case có input interface; không presenter (ADR-0014).
- API có tiền tố `/api/v1`, JSON camelCase; lỗi theo `ApiExceptionHandler`. Phân trang dùng `PageQuery`, `PageResult`.
- Code đặt theo tầng (ADR-0015): `domain/review/`, `application/{usecase,query,port}/review/`, `infrastructure/<loại>/review/`, `presentation/rest/review/`, bean trong `config/ReviewConfig.java`. Interface, DTO nghiệp vụ khác dùng ở `application/api/review/`, event ở `application/event/review/`.
- Bảng nằm trong schema `public`, migration `V<yyyyMMddHHmm>__review_<việc>.sql`, không `create schema`. Được dùng FK tới bảng của nghiệp vụ khác.
- Quyền kiểm tra trong use case. Không có quyền thì `ForbiddenException`, không thấy thì `NotFoundException`.
- Web: code ở `web/src/features/review/`, kiểu dữ liệu trong `features/review/types.ts`, gọi API qua `shared/api/http.ts`.
