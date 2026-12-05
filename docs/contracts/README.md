# API dùng chung giữa các nghiệp vụ

Nghiệp vụ dùng nhau qua `application/api/<nghiệp vụ>/` (interface, DTO) và `application/event/<nghiệp vụ>/`
(event), ADR-0015. API đã có chỉ được thêm, qua `/contract-change`.
Event: xem `events.md`.

- **Query**: module chủ khai báo và cài đặt; bên khác gọi để lấy câu trả lời ngay.
- **SPI**: bên cần hỏi khai báo trong `application/api/` của mình, bên biết câu trả lời cài đặt. Dùng khi gọi thẳng sẽ
  tạo vòng phụ thuộc.
- Contract chưa có bản thật thì bên cài đặt giữ một **stub** (`infrastructure/stub/<nghiệp vụ>/`) để app chạy được. Viết bản
  thật thì xóa stub; bên dùng không sửa gì.

| Contract | Loại | Khai báo ở | Cài đặt ở | Bên dùng |
| --- | --- | --- | --- | --- |
| `CurrentUserProvider` | query | identity | identity | mọi module |
| `UserDirectory` | query | identity | identity | course, learning, assessment, engagement |
| `UserPermissions` | query | identity | identity | course, learning, engagement, payment, promotion, review |
| `UserStatistics` | query | identity | identity | engagement |
| `CourseOutlineQuery` | query | course | course | learning, flashcard (AI) |
| `CourseMembershipQuery` | query | course | course | learning, assessment, engagement |
| `CourseSummaryQuery` | query | course | course | learning, assessment, engagement |
| `TaughtCourses` | query | course | course | assessment, engagement |
| `LessonContentQuery` | query | course | course | learning, flashcard (AI) |
| `CourseEnrollmentPolicy` | query | course | course | learning |
| `CourseAssetUsageQuery` | query | course | course | learning |
| `CourseStatistics` | query | course | course | engagement |
| `QuizCatalog` | SPI | course | assessment | course |
| `QuizReadiness` | SPI | course | assessment | course |
| `QuizUsageQuery` | SPI | course | assessment | course |
| `MediaAssetQuery` | query | media | media | course, assessment |
| `PublicImageLinks` | query | media | media | course |
| `MediaUploadPolicy` | query | media | media | course |
| `DocumentTextQuery` | query | media | media | assessment |
| `MediaReadiness` | query | media | media | course |
| `MediaAudience` | SPI | media | course, learning, assessment | media |
| `MediaContributorPolicy` | SPI | media | learning | media |
| `CourseParticipants` | query | learning | learning | engagement |
| `EnrollmentStatistics` | query | learning | learning | engagement |
| `CourseScores` | query | assessment | assessment | engagement |
| `QuizResults` | query | assessment | assessment | learning |
| `CourseStudents` | SPI | assessment | learning | assessment |
| `QuizAccessPolicy` | SPI | assessment | learning | assessment |
| `CoursePurchases` | query | payment | payment (đang stub) | learning |
| `DiscountPolicy` | SPI | payment | promotion (đang stub) | payment |

Module mới còn dùng: `CourseParticipants` (review, flashcard), `CourseSummaryQuery` (payment, review),
`CourseMembershipQuery` (payment, flashcard), `UserDirectory` (review), `UserPermissions` (payment, promotion, review),
`LessonContentQuery`, `CourseOutlineQuery` (flashcard, phần AI), `CurrentUserProvider`.

Kiểu dữ liệu đi kèm (`CurrentUser`, `UserSummary`, `CourseOutline`, `LessonRef`, `CourseRole`...) nằm cùng gói
`application/api/<nghiệp vụ>/` và cũng đóng băng.
