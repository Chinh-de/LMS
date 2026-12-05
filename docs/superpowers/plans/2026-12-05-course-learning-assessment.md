# Course, Learning, Assessment Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Thay các `if` theo loại bài bằng pattern có lý do, sửa lỗi logic đã tìm thấy, bổ sung chức năng còn thiếu và cho AI soạn câu hỏi từ tài liệu của khóa.

**Architecture:** Giữ cấu trúc theo tầng (ADR-0015). Nghiệp vụ gọi nhau qua `application.api` và `application.event`. Pattern mới: Strategy (luật hoàn thành bài, trích chữ từ file), Chain of Responsibility (điều kiện công khai khóa).

**Tech Stack:** Java 21, Spring Boot 4.1, JUnit 5, AssertJ, PDFBox và poi-ooxml (đã có trong `pom.xml`), React, pnpm.

**Spec:** Chưa có file riêng; yêu cầu chốt qua trao đổi ngày 05/12/2026 và ghi đủ trong từng task. Yêu cầu gốc: `docs/DAC-TA.md`.

Đường dẫn Java dưới đây viết tắt từ `backend/src/main/java/com/lms/`, test từ `backend/src/test/java/com/lms/`.

## Global Constraints

- Code sạch, dễ đọc: tên nói đúng ý nghiệp vụ; method ngắn, một việc; trả về sớm thay vì lồng `if`; không toán tử ba ngôi lồng nhau; không lặp đoạn đã có; không tạo lớp, interface hay tham số "để sau này dùng"; không số hay chuỗi ma thuật.
- Chú thích khi cần, viết tiếng Việt, giải thích **vì sao** (luật nghiệp vụ, đánh đổi, bẫy), không kể lại dòng code. Dùng đúng cú pháp của ngôn ngữ: Java `/** */` cho class và API, `//` trong thân; TypeScript tương tự; SQL `--`. Mỗi class của pattern có một dòng Javadoc nêu vai trò và đường dẫn file trong `docs/patterns/`.
- Trước mỗi commit, đọc lại diff theo hai dòng trên; hiểu và giải thích được từng dòng khi vấn đáp.
- `kernel`, `domain`, `application` không import Spring, Jakarta, Hibernate, Jackson.
- Controller chỉ gọi input interface, trả response record riêng.
- Quyền theo khóa kiểm tra trong use case. Transaction qua `UnitOfWork`, event qua `EventPublisher` cùng transaction.
- `application/api`, `application/event`: chỉ thêm, không đổi tên, xóa hay đổi kiểu.
- Giữ nguyên mã lỗi, URL và JSON đang có.
- Migration: `V<yyyyMMddHHmm>__<nghiệp vụ>_<việc>.sql`, schema `public`.
- Không thêm thư viện mới.
- Mỗi PR tối đa 400 dòng mã sản phẩm (`scripts/pr-size.sh`), một mục đích, một nghiệp vụ (cộng API nó cần và màn hình web).
- Nhánh `<type>/<issue>-<slug>` từ `origin/main`; cần số issue trước khi tạo. Commit Conventional Commits, không ghi công AI.
- Endpoint mới được thêm vào `infra/demo/lms.postman_collection.json`.
- Lệnh kiểm tra: `(cd backend && ./mvnw verify)`, `(cd web && pnpm check)`.

## Gộp PR

Gộp để ít PR; tách ra nếu `scripts/pr-size.sh` vượt 400.

| PR | Task | Nội dung |
|---|---|---|
| A | 1, 2 | Pattern: Strategy loại bài và hoàn thành bài |
| B | 3, 4, 5 | Sửa lỗi làm bài và chấm bài |
| C | 6, 7, 8 | Công khai, đổi tên khóa; xóa quiz, bài tập |
| D | 9, 10 | Nguồn tài liệu cho AI |
| E | 11, 12 | Giao diện soạn khóa, upload |
| F | 13, 14, 15 | Giao diện bài kiểm tra, bài tập |
| G | 16, 17, 18, 19 | API đã có và API giao diện còn thiếu |

PR A và B chạm hai nghiệp vụ; nếu reviewer yêu cầu đúng luật thì tách theo task.

## Review Focus

1. Học viên đã đạt quiz **trước khi** quiz được gắn vào bài: bài phải tự hoàn thành (Task 5).
2. Hai request bắt đầu làm bài cùng lúc khi còn đúng một lượt cấp thêm: chỉ một lượt mới (Task 4).
3. Khóa nhân bản dùng file của khóa gốc làm nguồn AI: người không phải giảng viên khóa sở hữu file bị từ chối (Task 10).
4. PDF scan không có chữ, file hỏng, file quá lớn: báo lỗi rõ, không gọi AI (Task 10).
5. Xóa quiz đang được một khóa **nháp** dùng: vẫn bị từ chối (Task 8).

---

### Task 1: Strategy luật hoàn thành bài (learning) và tài liệu Strategy `LessonType`

**Files:**
- Create: `domain/learning/completion/{LessonCompletionRule,SelfMarkedCompletion,WatchedVideoCompletion,PassedQuizCompletion,LessonCompletionRules}.java`
- Modify: `application/usecase/learning/{CompleteLessonUseCase,RecordWatchUseCase,QuizLessons}.java`
- Create: `docs/patterns/lesson-type-strategy.md`, `docs/patterns/lesson-completion-strategy.md`; Modify: `docs/patterns/README.md`
- Test: `domain/learning/completion/LessonCompletionRulesTest.java`

**Interfaces — Produces:**
```java
public interface LessonCompletionRule {
    /** Ném DomainException nếu loại bài này không cho học viên tự đánh dấu. */
    void requireSelfCompletable();
    default boolean tracksWatching() { return false; }
    default boolean completedByQuiz() { return false; }
}
public final class LessonCompletionRules { public static LessonCompletionRule of(String lessonType); }
```

- [ ] **Step 1: Test fail**
```java
@Test void video_va_quiz_khong_tu_danh_dau_duoc() {
    assertThatThrownBy(() -> of("VIDEO").requireSelfCompletable()).hasFieldOrPropertyWithValue("code", "video_not_watched");
    assertThatThrownBy(() -> of("QUIZ").requireSelfCompletable()).hasFieldOrPropertyWithValue("code", "quiz_not_passed");
}
@Test void bai_doc_va_tai_lieu_tu_danh_dau_duoc() {
    assertThatCode(() -> of("ARTICLE").requireSelfCompletable()).doesNotThrowAnyException();
    assertThatCode(() -> of("DOCUMENT").requireSelfCompletable()).doesNotThrowAnyException();
}
@Test void loai_la_bi_tu_choi() {
    assertThatThrownBy(() -> of("X")).hasFieldOrPropertyWithValue("code", "unknown_lesson_type");
}
```
(Chỉnh cách đọc mã lỗi theo `DomainException` trong `kernel`.)
- [ ] **Step 2:** `./mvnw test -Dtest=LessonCompletionRulesTest` → FAIL (chưa có class).
- [ ] **Step 3:** Cài đặt, giữ nguyên câu thông báo lỗi hiện có. `CompleteLessonUseCase` chỉ gọi luật khi bài chưa hoàn thành (giữ tính idempotent). `RecordWatchUseCase` dùng `tracksWatching()`, `QuizLessons` dùng `completedByQuiz()`.
- [ ] **Step 4:** `./mvnw test -Dtest='LessonCompletionRulesTest,LearningUseCaseTest'` → PASS.
- [ ] **Step 5:** Viết hai file pattern theo mẫu `docs/patterns/scoring-strategy.md` (vấn đề, vai trò, trích mã nguyên văn), thêm hai dòng vào bảng.
- [ ] **Step 6:** Commit `refactor(learning): strategy cho luật hoàn thành bài`.

### Task 2: `LessonType` tự khai file và quiz được tham chiếu (course)

**Files:**
- Modify: `domain/course/content/{LessonType,LessonTypes,VideoLessonType,DocumentLessonType,QuizLessonType}.java`, `application/usecase/course/LessonAssets.java`, `config/CourseConfig.java` (nếu cần)
- Test: `domain/course/LessonReferencesTest.java`

**Interfaces — Produces:**
```java
record AssetReference(UUID assetId, boolean video) {}              // domain/course/content
default Optional<AssetReference> asset(Map<String,String> data);    // LessonType
default Optional<UUID> quiz(Map<String,String> data);              // LessonType
Optional<AssetReference> LessonTypes.assetOf(LessonContent content);
Optional<UUID> LessonTypes.quizOf(LessonContent content);
```

- [ ] **Step 1: Test fail:** video `UPLOAD` → `asset` có `video=true`; video `YOUTUBE` → rỗng; tài liệu → `video=false`; quiz → `quiz` đúng id; bài đọc → cả hai rỗng.
- [ ] **Step 2:** `./mvnw test -Dtest=LessonReferencesTest` → FAIL.
- [ ] **Step 3:** Cài đặt; `LessonAssets` không còn `data().get(...)` hay chuỗi `"VIDEO"`; giữ mã `asset_not_usable`, `quiz_not_usable`.
- [ ] **Step 4:** `./mvnw test -Dtest='LessonReferencesTest,CourseAuthoringTest'` → PASS.
- [ ] **Step 5:** Commit `refactor(course): loại bài tự khai nội dung tham chiếu`.

### Task 3: Không hạ thang điểm dưới điểm đã chấm (assessment)

**Files:**
- Modify: `application/port/assessment/AssignmentRepository.java`, `infrastructure/persistence/assessment/JdbcAssignmentRepository.java`, `application/usecase/assessment/AssignmentUseCases.java`
- Test: `it/assessment/AssignmentIT.java`

**Interfaces — Produces:** `OptionalInt AssignmentRepository.highestScore(UUID assignmentId);` (điểm hiện tại, bỏ qua bài đã hoàn tác về chưa chấm).

- [ ] **Step 1: Test fail:** chấm 80/100, sửa `maxScore=50` → 400/422 theo `ApiExceptionHandler`, mã `max_score_below_grade`; sửa `maxScore=80` → thành công; chấm rồi hoàn tác, sửa `maxScore=50` → thành công.
- [ ] **Step 2:** `./mvnw verify -Dit.test=AssignmentIT` → FAIL.
- [ ] **Step 3:** Kiểm tra và lưu trong cùng `unitOfWork`. Thông báo: "Đã có bài được chấm {n} điểm, thang điểm không được thấp hơn".
- [ ] **Step 4:** Chạy lại → PASS.
- [ ] **Step 5:** Commit `fix(assessment): chặn hạ thang điểm dưới điểm đã chấm`.

### Task 4: Cấp thêm lượt làm bài (assessment)

**Files:**
- Create: `backend/src/main/resources/db/migration/V202612050900__assessment_extra_attempts.sql` (bảng `quiz_extra_attempts(quiz_id, student_id, extra, PK(quiz_id, student_id))`, FK tới bảng quiz)
- Modify: `ManageQuizzes.java`, `QuizAuthoringUseCases.java`, `AttemptUseCases.java`, `QuizRepository.java`, `JdbcQuizRepository.java`, `presentation/rest/assessment/QuizController.java`, `config/AssessmentConfig.java`, `web/src/features/bank/QuizBuilder.tsx`
- Test: `it/assessment/QuizAttemptIT.java`

**Interfaces — Produces:**
```java
void ManageQuizzes.grantAttempts(UUID actorId, UUID courseId, UUID quizId, String studentEmail, int extra);
int QuizRepository.extraAttempts(UUID quizId, UUID studentId);          // 0 nếu chưa cấp
void QuizRepository.grantAttempts(UUID quizId, UUID studentId, int extra); // ghi đè
```
REST: `PUT /api/v1/courses/{courseId}/quizzes/{quizId}/extra-attempts` body `{"email": "...", "extra": 1}` → 204.

- [ ] **Step 1: Test fail:** dùng hết lượt → `no_attempts_left`; giảng viên cấp 1 → bắt đầu được đúng một lượt nữa; trợ giảng hoặc người ngoài cấp → 403 `not_instructor`; email không học khóa → `not_a_student`; `extra` 0 hoặc 21 → `invalid_extra_attempts`; hai lệnh bắt đầu đồng thời → số lượt tăng đúng 1.
- [ ] **Step 2:** `./mvnw verify -Dit.test=QuizAttemptIT` → FAIL.
- [ ] **Step 3:** Cài đặt; tìm tài khoản qua `UserDirectory.findActiveByEmail`, kiểm `CourseStudents.isStudent`. `start` so `previous.size() >= quiz.maxAttempts() + extra`. Nếu test đồng thời fail, thêm ràng buộc duy nhất `(quiz_id, student_id, course_id, number)` trong migration (kiểm tra trước xem đã có).
- [ ] **Step 4:** Chạy lại → PASS.
- [ ] **Step 5:** Form email và số lượt trong `QuizBuilder.tsx`; `pnpm check` → PASS.
- [ ] **Step 6:** Commit `feat(assessment): cấp thêm lượt làm bài cho học viên`.

### Task 5: Tính lại bài quiz đã đạt (learning, thêm API ở assessment)

**Files:**
- Create: `application/api/assessment/QuizResults.java`, `application/query/assessment/QuizResultsQuery.java`, `application/event/assessment/QuizRulesChanged.java`, `presentation/event/learning/QuizRulesListener.java`
- Modify: `RefreshCompletionsUseCase.java`, `QuizAuthoringUseCases.java` (thêm `UnitOfWork`, `EventPublisher`, `Clock`), `config/{AssessmentConfig,LearningConfig}.java`, `docs/contracts/`
- Test: `application/usecase/learning/LearningUseCaseTest.java`, `it/learning/`

**Interfaces — Consumes:** `QuizLessons.using(...)`, `LessonCompletionRules` (Task 1). **Produces:**
```java
public interface QuizResults { Set<UUID> passedStudents(UUID courseId, UUID quizId); } // theo gradePolicy và passPercent hiện tại
public record QuizRulesChanged(UUID eventId, Instant occurredAt, UUID courseId, UUID quizId) implements IntegrationEvent {}
```

- [ ] **Step 1: Test fail:** (a) học viên đã đạt quiz Q, giảng viên thêm bài dùng Q → sau `refreshCompletions` bài đó hoàn thành và phát `LessonCompleted` một lần; (b) hạ `passPercent` xuống dưới điểm đã có → bài hoàn thành; (c) nâng `passPercent` → bài đã hoàn thành **không** bị gỡ; (d) chạy lại cùng event → không phát thêm.
- [ ] **Step 2:** `./mvnw test -Dtest=LearningUseCaseTest` → FAIL.
- [ ] **Step 3:** `refresh` gọi `passedStudents` một lần cho mỗi quiz trong outline (không gọi theo từng học viên), hoàn thành bài cho lượt học tương ứng rồi mới `refreshCompletion`. Listener `id = "learning.on-quiz-rules-changed"`, idempotent. Chỉ phát lại cho khóa sở hữu quiz; khóa nhân bản được tính lại khi outline của nó đổi.
- [ ] **Step 4:** `./mvnw verify` → PASS.
- [ ] **Step 5:** Commit `fix(learning): tính lại bài kiểm tra đã đạt khi khóa hoặc luật đổi`.

### Task 6: Chain of Responsibility điều kiện công khai khóa (course)

**Files:**
- Create: `application/usecase/course/publication/{PublicationCheck,HasLessonsCheck,QuizzesReadyCheck}.java`, `docs/patterns/publication-chain.md`
- Modify: `application/api/course/QuizCatalog.java`, `application/query/assessment/QuizCatalogQuery.java`, `CourseVisibilityUseCases.java`, `config/{CourseConfig,AssessmentConfig}.java`, `docs/patterns/README.md`
- Test: `application/usecase/course/PublicationChainTest.java`

**Interfaces — Consumes:** `LessonTypes.quizOf` (Task 2). **Produces:**
```java
public abstract class PublicationCheck {
    public PublicationCheck then(PublicationCheck next);   // nối vào cuối, trả về đầu chuỗi
    public final void check(Course course);                // verify; đạt thì chuyển tiếp, không đạt thì ném và dừng
    protected abstract void verify(Course course);
}
boolean QuizCatalog.canBuildPaper(UUID quizId);            // sinh thử đề từ ngân hàng
```

- [ ] **Step 1: Test fail:** khóa rỗng → `course_empty` và mắt xích sau không được gọi; quiz thiếu câu → `quiz_not_ready`, khóa vẫn `DRAFT`; đủ câu → `PUBLISHED`.
- [ ] **Step 2:** `./mvnw test -Dtest=PublicationChainTest` → FAIL.
- [ ] **Step 3:** Chuỗi `HasLessonsCheck` → `QuizzesReadyCheck`, dựng trong `CourseConfig`. `Course.publish()` vẫn giữ luật có bài học. Thông báo lỗi nêu tên bài.
- [ ] **Step 4:** `./mvnw verify` → PASS.
- [ ] **Step 5:** Commit `feat(course): chuỗi điều kiện trước khi công khai khóa`.

### Task 7: Đổi tên khóa (course)

**Files:** Modify `domain/course/Course.java` (`title` bỏ `final`), `ConfigureCourse.java`, `CourseSettingsUseCases.java`, `CourseSettingsController.java`, `CourseJpaEntity.java` (nếu cột không cập nhật), `config/CourseConfig.java`, `web/src/features/authoring/CourseSettings.tsx`. Test: `domain/course/CourseRenameTest.java`.

**Interfaces — Produces:** `void Course.rename(String newTitle)`; `void ConfigureCourse.rename(UUID actorId, UUID courseId, String title)`; `PUT /api/v1/courses/{courseId}/title` body `{"title": "..."}` → 204.

- [ ] **Step 1: Test fail:** tên được `strip`; rỗng hoặc dài quá giới hạn của lệnh tạo khóa → `invalid_title`; người không phải giảng viên → `not_instructor`.
- [ ] **Step 2:** `./mvnw test -Dtest=CourseRenameTest` → FAIL.
- [ ] **Step 3:** Cài đặt; khóa đã công khai thì gọi `OutlineChanges.announce`.
- [ ] **Step 4:** `./mvnw verify`, `pnpm check` → PASS.
- [ ] **Step 5:** Commit `feat(course): đổi tên khóa`.

### Task 8: Xóa quiz và bài tập (assessment)

**Files:**
- Create: `application/api/course/QuizUsageQuery.java` và bản cài đặt trong `application/query/course/`
- Modify: `ManageQuizzes`, `ManageAssignments`, hai use case, `QuizRepository`, `AttemptRepository`, `AssignmentRepository`, bản JDBC, `QuizController`, `AssignmentController`, config, `QuizBuilder.tsx`, màn bài tập của giảng viên
- Test: `it/assessment/{QuizAttemptIT,AssignmentIT}.java`

**Interfaces — Produces:** `boolean QuizUsageQuery.isUsedByAnyLesson(UUID quizId)` (cả khóa nháp, bỏ bài đã xóa); `ManageQuizzes.delete(actorId, courseId, quizId)`; `ManageAssignments.delete(actorId, assignmentId)`; `DELETE` trên đường dẫn của từng tài nguyên → 204.

Chỉ xóa hẳn khi chưa có dữ liệu học viên; không làm xóa mềm.

- [ ] **Step 1: Test fail:** quiz đang được bài học dùng (kể cả khóa nháp) → `quiz_in_use`; quiz đã có lượt làm → `quiz_has_attempts`; bài tập đã có bài nộp → `assignment_has_submissions`; còn lại xóa được; trợ giảng → `not_instructor`.
- [ ] **Step 2:** `./mvnw verify -Dit.test='QuizAttemptIT,AssignmentIT'` → FAIL.
- [ ] **Step 3:** Cài đặt; xóa cả gia hạn và lượt cấp thêm đi kèm trong cùng transaction. Bài tập đã xóa không còn được nhắc hạn.
- [ ] **Step 4:** `./mvnw verify`, `pnpm check` → PASS.
- [ ] **Step 5:** Commit `feat(assessment): xóa bài kiểm tra và bài tập chưa có dữ liệu`.

### Task 9: AI mức 1, chọn nhiều bài đọc làm nguồn (web)

**Files:** Modify `web/src/features/bank/{AiDrafts,QuestionBank}.tsx`. Test: `web/src/features/bank/AiDrafts.test.tsx`.

- [ ] **Step 1: Test fail:** chọn hai bài → ô nguồn chứa cả hai, mỗi phần mở đầu bằng `## <tên bài>`; bỏ chọn một bài → chỉ còn bài kia; hiện "n / 20.000 ký tự"; vượt 20.000 → nút soạn bị khóa và có thông báo, nội dung không bị cắt.
- [ ] **Step 2:** `pnpm check` → FAIL.
- [ ] **Step 3:** Danh sách ô chọn thay cho `Select`; văn bản người dùng tự dán được giữ.
- [ ] **Step 4:** `pnpm check` → PASS.
- [ ] **Step 5:** Commit `feat(assessment): chọn nhiều bài đọc làm nguồn soạn câu hỏi`.

### Task 10: AI mức 2, lấy chữ từ PDF và DOCX

**Files:**
- Create: `application/port/media/DocumentTextExtractor.java`, `application/api/media/DocumentTextQuery.java`, `application/query/media/DocumentTextReader.java`, `infrastructure/document/media/{PdfTextExtractor,DocxTextExtractor}.java`, `docs/patterns/document-text-strategy.md`
- Modify: `DraftQuestions`, `DraftQuestionsUseCase`, `AssessmentAiController`, `config/{MediaConfig,AssessmentConfig}.java`, `AiDrafts.tsx`, `QuestionBank.tsx`
- Test: `infrastructure/document/DocumentTextExtractorTest.java`, `application/usecase/assessment/DraftSourceTest.java`

**Interfaces — Produces:**
```java
public interface DocumentTextExtractor { boolean supports(byte[] head); String extract(Path file); } // "%PDF" | "PK"
public interface DocumentTextQuery { String textOf(UUID assetId); }
record Command(UUID actorId, UUID courseId, String topic, Difficulty difficulty, int count,
               String sourceText, List<UUID> assetIds) {}
```
`DraftQuestions.Command` là input interface của use case, không thuộc `application/api`, nên được đổi. JSON chỉ **thêm** `assetIds` (tối đa 5); `sourceText` được rỗng khi có `assetIds`.

- [ ] **Step 1: Test fail (extractor):** PDF và DOCX tạo trong test bằng PDFBox, POI có câu "Mẫu Strategy" → trích ra đúng câu đó, giữ dấu tiếng Việt.
- [ ] **Step 2: Test fail (use case, AI giả):**
  - file của khóa mà người gọi không dạy → `asset_not_usable`;
  - video, ảnh, file chưa sẵn sàng → `asset_not_usable`;
  - định dạng khác → `unsupported_document`;
  - không trích được chữ → `document_without_text`; file hỏng → `document_unreadable`;
  - file trên 20 MB → `document_too_large`;
  - tổng chữ trên 20.000 → `source_too_long`, thông báo kèm số ký tự;
  - không có nguồn nào → `source_required`;
  - mọi trường hợp lỗi: AI không được gọi.
- [ ] **Step 3:** `./mvnw test -Dtest='DocumentTextExtractorTest,DraftSourceTest'` → FAIL.
- [ ] **Step 4:** Cài đặt. Kiểm quyền trước khi tải file; tải qua `MediaStorage.download` vào file tạm và xóa trong `finally`; đọc ngoài transaction. Chỉ nhận file có `AssetInfo.courseId` bằng khóa đang soạn, hoặc khóa mà người gọi là `INSTRUCTOR`.
- [ ] **Step 5:** Web: chọn bài tài liệu và file đính kèm của khóa; ghi rõ nội dung file được gửi tới dịch vụ AI ngoài.
- [ ] **Step 6:** `./mvnw verify`, `pnpm check` → PASS. `grep -n "poi-ooxml" -A3 backend/pom.xml` để chắc scope đủ cho XWPF.
- [ ] **Step 7:** Commit `feat(assessment): soạn câu hỏi từ tài liệu PDF, DOCX của khóa`.

### Task 11: Upload có xem trước và tiến trình (web)

**Files:** Create `web/src/shared/ui/file-preview.tsx`; Modify `web/src/shared/api/media.ts`, `web/src/features/authoring/{AssetUpload,CourseIntroForm,LessonForm,LessonRow}.tsx`. Test: `web/src/features/authoring/AssetUpload.test.tsx`.

**Interfaces — Produces:** `uploadFile(courseId, file, onProgress?: (percent: number) => void)`; `<FilePreview file?: File assetId?: string alt: string />`.

- [ ] **Step 1: Test fail:** chọn ảnh → thấy `img` ngay, trước khi tải xong; mở lại trang cài đặt khóa đã có ảnh bìa → thấy ảnh; đang tải → có thanh tiến trình và nút lưu bài bị khóa; chọn video → thấy trình phát từ file cục bộ; PDF → tên và dung lượng; tải lỗi → chọn lại đúng file đó chạy được.
- [ ] **Step 2:** `pnpm check` → FAIL.
- [ ] **Step 3:** Xem trước bằng `URL.createObjectURL` (thu hồi khi đổi file); ảnh đã lưu lấy URL qua `POST /media/{assetId}/download`. Ảnh bìa hiển thị khung 16:9 như `CourseCover`. Tiến trình tính theo phần đã gửi (cần `XMLHttpRequest` cho file một phần). Đặt lại ô chọn file sau mỗi lần tải. Bài video, tài liệu chưa có file thì không lưu được.
- [ ] **Step 4:** `pnpm check` → PASS; chạy thử tải ảnh bìa trên trình duyệt.
- [ ] **Step 5:** Commit `feat(course): xem trước và tiến trình khi tải file`.

### Task 12: Phản hồi khi soạn khóa (web)

**Files:** Modify `web/src/features/authoring/{ContentEditor,LessonRow,LessonForm,CourseIntroForm,CourseSettings,Members}.tsx`. Test: `web/src/features/authoring/ContentEditor.test.tsx`.

- [ ] **Step 1: Test fail:** lưu giới thiệu, môn học, lịch mở → hiện "Đã lưu"; lỗi của một bài hiện ngay tại bài đó; chương có cả "Đưa lên" và "Đưa xuống"; đổi tên chương bằng ô nhập tại chỗ (bỏ `window.prompt`); gỡ thành viên có hỏi xác nhận; bài đọc có nút xem trước Markdown.
- [ ] **Step 2:** `pnpm check` → FAIL.
- [ ] **Step 3:** Lịch mở lưu bằng nút bấm, không lưu ngầm khi rời ô. Dùng component `Markdown` sẵn có.
- [ ] **Step 4:** `pnpm check` → PASS.
- [ ] **Step 5:** Commit `feat(course): phản hồi rõ khi soạn khóa`.

### Task 13: Sửa quiz và bài tập trên giao diện (web)

API `PUT` đã có, giao diện chưa có. Làm sau Task 3, 4, 8.

**Files:** Modify `web/src/features/bank/QuizBuilder.tsx`, `web/src/features/assignments/GradingBoard.tsx`; tách form thành `QuizForm.tsx`, `AssignmentForm.tsx`. Test: `web/src/features/bank/QuizBuilder.test.tsx`, `web/src/features/assignments/GradingBoard.test.tsx`.

- [ ] **Step 1: Test fail:** bấm "Sửa" → form điền sẵn mọi trường (gồm cách chấm, cách tính điểm, hạn nộp) và gửi `PUT`; lỗi `max_score_below_grade` hiện trong form; trợ giảng không thấy nút sửa.
- [ ] **Step 2:** `pnpm check` → FAIL.
- [ ] **Step 3:** Cài đặt; `Quiz` trong `QuizBuilder` thêm `scoringMode`, `gradePolicy`.
- [ ] **Step 4:** `pnpm check` → PASS.
- [ ] **Step 5:** Commit `feat(assessment): sửa bài kiểm tra và bài tập trên giao diện`.

### Task 14: Nộp nhiều file (web)

**Files:** Modify `web/src/features/assignments/StudentAssignments.tsx`. Test: `StudentAssignments.test.tsx`.

- [ ] **Step 1: Test fail:** đã nộp 2 file, chọn thêm 1 → gửi 3; gỡ được từng file; quá 5 → báo lỗi, không tải lên; ảnh có xem trước (`FilePreview`, Task 11); quá hạn → form bị khóa kèm lý do.
- [ ] **Step 2:** `pnpm check` → FAIL.
- [ ] **Step 3:** Cài đặt; file mới **thêm vào**, không thay file đã nộp.
- [ ] **Step 4:** `pnpm check` → PASS.
- [ ] **Step 5:** Commit `fix(assessment): nộp bài giữ được nhiều file`.

### Task 15: Thông tin trước và sau khi làm quiz

**Files:** Create `application/usecase/assessment/` phương thức mới trong `TakeQuiz` và `AttemptUseCases`; Modify `presentation/rest/assessment/QuizController.java`, `web/src/features/quiz/{QuizPanel.tsx,types.ts}`. Test: `it/assessment/QuizAttemptIT.java`, `QuizPanel.test.tsx`.

**Interfaces — Consumes:** `QuizRepository.extraAttempts` (Task 4). **Produces:** `GET /api/v1/courses/{courseId}/quizzes/{quizId}/summary` → `{title, durationMinutes, questionCount, passPercent, attemptsAllowed, attemptsUsed, grade, passed, inProgress}`; `grade` null khi chưa nộp lượt nào.

- [ ] **Step 1: Test fail:** người không được làm bài → `quiz_not_available`; số lượt gồm cả lượt cấp thêm; web hiện thời gian, số câu, điểm đạt, số lượt còn lại trước nút bắt đầu; hết lượt → không có nút; sau khi nộp hiện "Đạt" hoặc "Chưa đạt"; không trả đáp án.
- [ ] **Step 2:** `./mvnw verify -Dit.test=QuizAttemptIT`, `pnpm check` → FAIL.
- [ ] **Step 3:** Cài đặt.
- [ ] **Step 4:** Chạy lại → PASS.
- [ ] **Step 5:** Commit `feat(assessment): hiện thông tin bài kiểm tra trước khi làm`.

### Task 16: Dùng API đã có mà giao diện chưa gọi (web)

`PUT` quiz và bài tập đã thuộc Task 13.

**Files:** Modify `web/src/features/quiz/QuizHistory.tsx`, `web/src/features/authoring/Members.tsx`. Test: `QuizHistory.test.tsx`, `Members.test.tsx`.

**Interfaces — Consumes:** `GET /api/v1/attempts/{attemptId}` (đề và câu đã trả lời, không có đáp án đúng); `GET /api/v1/course-roles` (vai trò và quyền).

- [ ] **Step 1: Test fail:** ở lịch sử, "Xem lại bài làm" hiện từng câu và lựa chọn đã chọn, không sửa được, không hiện đáp án đúng; ở form thêm người giảng dạy, chọn vai trò thì liệt kê quyền của vai trò đó bằng tiếng Việt.
- [ ] **Step 2:** `pnpm check` → FAIL.
- [ ] **Step 3:** Cài đặt; xem lại dùng `QuestionInput` ở chế độ chỉ đọc.
- [ ] **Step 4:** `pnpm check` → PASS.
- [ ] **Step 5:** Commit `feat(assessment): xem lại bài đã làm và quyền của vai trò`.

`GET /api/v1/submissions/{submissionId}` không thêm màn hình: danh sách bài nộp đã trả đủ dữ liệu.

### Task 17: Danh sách học viên để gia hạn và cấp lượt (assessment)

Hiện gia hạn chỉ nằm trong thẻ bài nộp, nên **không gia hạn được cho người chưa nộp**.

**Files:** Modify `application/api/assessment/CourseStudents.java`, `application/query/learning/EnrolledStudents.java`, `ManageAssignments.java`, `AssignmentUseCases.java`, `AssignmentController.java`, `web/src/features/assignments/GradingBoard.tsx`, `web/src/features/bank/QuizBuilder.tsx`. Test: `it/assessment/AssignmentIT.java`.

**Interfaces — Produces:** `List<UUID> CourseStudents.studentIds(UUID courseId)`; `List<StudentStatus> ManageAssignments.students(UUID actorId, UUID assignmentId)` với `record StudentStatus(UUID studentId, String name, String email, Instant dueAt, Instant submittedAt, Integer score)`; `GET /api/v1/assignments/{assignmentId}/students`.

- [ ] **Step 1: Test fail:** trả cả người chưa nộp, kèm hạn riêng nếu đã gia hạn; không gồm người đã hủy đăng ký; trợ giảng xem được, học viên bị `not_course_staff`; lấy tên bằng một lần `findByIds`.
- [ ] **Step 2:** `./mvnw verify -Dit.test=AssignmentIT` → FAIL.
- [ ] **Step 3:** Cài đặt; web hiện bảng có lọc "chưa nộp", gia hạn tại dòng (chỉ giảng viên). Form cấp lượt (Task 4) chọn email từ danh sách học viên thay vì gõ tay khi khóa có bài tập.
- [ ] **Step 4:** `./mvnw verify`, `pnpm check` → PASS.
- [ ] **Step 5:** Commit `feat(assessment): danh sách học viên của bài tập và gia hạn cho người chưa nộp`.

### Task 18: Chủ đề và số câu có sẵn cho ma trận đề (assessment)

Giảng viên đang gõ tay chủ đề, sai một chữ là báo thiếu câu.

**Files:** Modify `ManageQuestionBank.java`, `QuestionBankUseCases.java`, `QuestionRepository.java`, `JdbcQuestionRepository.java`, `QuestionController.java`, `web/src/features/bank/{QuizBuilder,QuestionForm,AiDrafts}.tsx`. Test: `it/assessment/QuizAttemptIT.java`, `QuizBuilder.test.tsx`.

**Interfaces — Produces:** `List<TopicCount> ManageQuestionBank.topics(UUID actorId, UUID courseId)` với `record TopicCount(String topic, Difficulty difficulty, long available)`; `GET /api/v1/courses/{courseId}/questions/topics`.

- [ ] **Step 1: Test fail:** đếm đúng theo chủ đề và độ khó bằng một câu `GROUP BY`; không phải giảng viên → `not_instructor`; web chọn chủ đề từ danh sách, hiện "có n câu", chặn nhập quá n.
- [ ] **Step 2:** `./mvnw verify -Dit.test=QuizAttemptIT`, `pnpm check` → FAIL.
- [ ] **Step 3:** Cài đặt; ô chủ đề của câu hỏi gợi ý chủ đề đã có (`datalist`).
- [ ] **Step 4:** Chạy lại → PASS.
- [ ] **Step 5:** Commit `feat(assessment): gợi ý chủ đề và số câu khi soạn ma trận đề`.

### Task 19: Giảng viên xem kết quả quiz theo học viên (assessment)

Báo cáo hiện chỉ có điểm trung bình, không biết ai hết lượt mà chưa đạt.

**Files:** Modify `ManageQuizzes.java`, `QuizAuthoringUseCases.java`, `AttemptRepository.java`, `QuizController.java`, `config/AssessmentConfig.java`, `web/src/features/bank/QuizBuilder.tsx` (tách `QuizResults.tsx`). Test: `it/assessment/QuizAttemptIT.java`.

**Interfaces — Consumes:** Task 4. **Produces:** `List<StudentResult> ManageQuizzes.results(UUID actorId, UUID courseId, UUID quizId)` với `record StudentResult(UUID studentId, String name, String email, int attemptsUsed, int attemptsAllowed, int grade, boolean passed)`; `GET /api/v1/courses/{courseId}/quizzes/{quizId}/results`.

- [ ] **Step 1: Test fail:** điểm theo `gradePolicy`; `attemptsAllowed` gồm lượt cấp thêm; chỉ người đã làm; trợ giảng xem được, người ngoài bị `not_course_staff`.
- [ ] **Step 2:** `./mvnw verify -Dit.test=QuizAttemptIT` → FAIL.
- [ ] **Step 3:** Cài đặt; web có nút "Cấp thêm lượt" tại dòng học viên hết lượt chưa đạt.
- [ ] **Step 4:** `./mvnw verify`, `pnpm check` → PASS.
- [ ] **Step 5:** Commit `feat(assessment): kết quả bài kiểm tra theo học viên`.

---

## Không nằm trong kế hoạch

Xem PDF ngay trong trang (cần đổi cách media cấp link); phân trang phía server cho danh sách khóa đang dạy; State duyệt khóa; nộp bài muộn; bài tập tính vào điều kiện hoàn thành khóa; chuyển bài sang chương khác; kho tài liệu riêng (AI mức 3) và RAG; khóa nhân bản dùng chung quiz với khóa gốc; kiểm số liệu thống kê khi hủy đăng ký.
