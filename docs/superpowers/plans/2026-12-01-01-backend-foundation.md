# Backend Foundation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Dựng bộ khung backend có kiểm tra kiến trúc tự động và một luồng chạy xuyên 4 module qua event tin cậy.

**Architecture:** Modular Monolith, mỗi module theo Clean Architecture. Module giao tiếp qua `contracts`; event đi qua Spring Modulith Event Publication Registry. Một JAR, hai profile `api` và `worker`.

**Tech Stack:** Java 21, Spring Boot 4.1.3, Maven 3.9, Spring Modulith, Spring Data JPA, Flyway, PostgreSQL, Redis, Spring Security, JUnit 5, Testcontainers, ArchUnit, Docker Compose.

**Spec:** `Đặc tả đề tài Nền tảng học trực tuyến.md`; quy ước: `docs/superpowers/plans/2026-12-01-00-roadmap.md` (mục 2, 3, 5).

## Global Constraints

- Java 21; Spring Boot **4.1.3** (không dùng 4.2.x: Initializr chưa cho phép JobRunr starter). Phiên bản Modulith do BOM của Initializr chọn.
- Boot 4 dùng Jackson 3, Testcontainers 2 và đổi package nhiều lớp test: lấy artifact và import theo project được sinh ra và tài liệu đúng phiên bản, không theo ví dụ Boot 3.
- Package gốc `com.lms`; module: `identity`, `course`, `media`, `learning`, `assessment`, `engagement`, `shared`.
- Mỗi module một schema cùng tên; migration ở `src/main/resources/db/migration/`, tên `V<yyyyMMddHHmm>__<module>_<mota>.sql`; `ddl-auto=validate`.
- `domain`, `application` không import Spring, JPA, Jackson.
- API: tiền tố `/api/v1`; lỗi theo `ProblemDetail` có thuộc tính `code`.
- Test tích hợp dùng PostgreSQL thật qua Testcontainers, không H2.
- Độ phủ `domain` + `application` ≥ 70%.
- Bí mật lấy từ biến môi trường; chỉ commit `.env.example`.

## Review Focus

1. Hai request hoàn thành bài cùng lúc: không mất dữ liệu, không 500; thử lại hoặc trả 409 (Task 9).
2. Event được giao hai lần: số liệu không tăng gấp đôi (Task 5, 10).
3. Gọi lại "hoàn thành bài" đã hoàn thành: 200, không phát thêm event (Task 9).
4. Listener ném lỗi: dữ liệu bên phát vẫn commit, publication còn lại để gửi lại (Task 5).
5. Học viên A thao tác trên enrollment của B: 403 (Task 9).

---

### Task 1: Khung dự án và môi trường

**Files:** Create: `.gitignore`, `.env.example`, `infra/docker-compose.yml`, `backend/` (sinh từ Initializr), `backend/src/test/java/com/lms/TestcontainersConfiguration.java`, `backend/src/test/java/com/lms/LmsApplicationTests.java`

**Interfaces:** Produces: `TestcontainersConfiguration` (bean PostgreSQL, Redis với `@ServiceConnection`) cho mọi test tích hợp.

- [ ] `git init` (thư mục hiện chưa là repo); `.gitignore` loại `target/`, `node_modules/`, `.env`.
- [ ] Sinh project: `curl -s https://start.spring.io/starter.zip -d type=maven-project -d bootVersion=4.1.3 -d javaVersion=21 -d groupId=com.lms -d artifactId=backend -d packageName=com.lms -d name=Lms -d dependencies=web,validation,data-jpa,flyway,postgresql,data-redis,security,oauth2-resource-server,actuator,modulith,testcontainers -o backend.zip`, giải nén vào `backend/`.
- [ ] Thêm ArchUnit (`com.tngtech.archunit:archunit-junit5:1.5.1`, test) và JaCoCo.
- [ ] Viết `LmsApplicationTests.contextLoads()` với `@SpringBootTest @Import(TestcontainersConfiguration.class)`.
- [ ] Viết compose: `postgres`, `redis` (ghim tag, có healthcheck).
- [ ] Run: `cd backend && ./mvnw verify` → `BUILD SUCCESS`.
- [ ] Commit `chore: scaffold backend and local infrastructure`.

### Task 2: Module và luật kiến trúc

**Files:** Create: `com/lms/<module>/package-info.java`, `<module>/contracts/package-info.java` (6 module nghiệp vụ), `shared/package-info.java`; Test: `com/lms/architecture/ModularityTest.java`, `CleanArchitectureTest.java`

**Interfaces:** Produces: ranh giới mà mọi task sau phải tuân theo.

- [ ] Viết test:

```java
class ModularityTest {
    @Test void modulesRespectBoundaries() {
        ApplicationModules.of(LmsApplication.class).verify();
    }
}

@AnalyzeClasses(packages = "com.lms", importOptions = ImportOption.DoNotIncludeTests.class)
class CleanArchitectureTest {
    @ArchTest static final ArchRule coreIsFrameworkFree = noClasses()
        .that().resideInAnyPackage("..domain..", "..application..")
        .should().dependOnClassesThat().resideInAnyPackage(
            "org.springframework..", "jakarta.persistence..", "tools.jackson..", "com.fasterxml..")
        .allowEmptyShould(true);
}
```

Thêm ba rule: `domainDependsOnNothingOuter`, `applicationDoesNotDependOnAdapters`, `presentationDoesNotDependOnInfrastructure` (đúng bảng SRS 3.5; `application` được dùng `contracts`), và `contractsAreIsolated` (`..contracts..` không phụ thuộc `domain|application|infrastructure|presentation`). Ngoại lệ duy nhất: `shared.infrastructure` được dùng Spring/JPA.
- [ ] Khai báo `allowedDependencies`, đúng theo bảng (`x` nghĩa là `x::contracts`; module nào cũng được dùng `shared`):

| Module | Được phụ thuộc |
| --- | --- |
| identity, shared | — (`shared` kiểu `OPEN`) |
| media | identity |
| course | media, identity |
| assessment | course, identity |
| learning | course, media, assessment, identity |
| engagement | identity, media, course, assessment, learning |

- [ ] Chứng minh luật hoạt động: tạm thêm class trong `course.domain` import `org.springframework.stereotype.Component`; run `./mvnw test -Dtest='*ArchitectureTest,ModularityTest'` → FAIL. Xóa class → PASS.
- [ ] Commit `test: enforce module and layer boundaries`.

### Task 3: Shared kernel

**Files:** Create: `shared/kernel/{DomainException,NotFoundException,ForbiddenException,ConflictException,AggregateRoot,DomainEvent,IntegrationEvent}.java`, `shared/application/{UnitOfWork,EventPublisher}.java`; Test: `shared/kernel/AggregateRootTest.java`

**Interfaces (Produces):**
- `abstract class DomainException extends RuntimeException { String code(); }`; ba lớp con nhận `(String code, String message)`.
- `interface DomainEvent {}`; `abstract class AggregateRoot { protected void registerEvent(DomainEvent e); public List<DomainEvent> pullEvents(); }`
- `interface IntegrationEvent { UUID eventId(); Instant occurredAt(); }`
- `interface UnitOfWork { <T> T execute(Supplier<T> work); }`
- `interface EventPublisher { void publish(Collection<? extends IntegrationEvent> events); }`

Aggregate chỉ phát domain event (nằm trong `domain`). Use case chuyển domain event cần công bố thành integration event (record trong `contracts`), nên `domain` không phụ thuộc `contracts`.

- [ ] Viết test `pullEventsReturnsOnceThenEmpty`: đăng ký 1 event; lần `pullEvents()` đầu `hasSize(1)`, lần sau `isEmpty()`.
- [ ] Run test → FAIL; cài đặt; run → PASS.
- [ ] Commit `feat: add shared kernel`.

### Task 4: UnitOfWork và phát event

**Files:** Create: `shared/infrastructure/{SpringUnitOfWork,SpringEventPublisher}.java`; Test: `shared/infrastructure/SpringUnitOfWorkIT.java`

**Interfaces:** Consumes: Task 3. Produces: hai bean; `publish` ngoài transaction ném `IllegalStateException`.

- [ ] Test (bảng tạm tạo trong test): `rollsBackWhenWorkThrows` (insert rồi ném lỗi → count = 0); `commitsResult` (trả giá trị, count = 1); `publishOutsideTransactionFails`.
- [ ] Run → FAIL. Cài bằng `TransactionTemplate`, `ApplicationEventPublisher`. Run `./mvnw verify` → PASS.
- [ ] Commit `feat: add unit of work and event publisher`.

### Task 5: Độ tin cậy của event

**Files:** Create: `shared/infrastructure/events/{IdempotentConsumer,IncompletePublicationResubmitter}.java`, migration cho bảng publication của Modulith và `shared.processed_events(event_id uuid, consumer varchar(100), processed_at timestamptz, primary key(event_id, consumer))`; Test: `EventReliabilityIT.java`

**Interfaces (Produces):**
- `shared/application/IdempotentConsumer`: `void runOnce(UUID eventId, String consumer, Runnable action)` (interface); cài đặt `JdbcIdempotentConsumer` trong `shared/infrastructure/events/`. Bắt buộc đang trong transaction.
- `IncompletePublicationResubmitter`: chỉ bật ở profile `worker`, chu kỳ 30 giây, gửi lại publication cũ hơn 1 phút.

- [ ] Test: `sameEventRunsActionOnce` (gọi 2 lần → counter = 1); `failedActionLeavesNoMarker` (action ném lỗi, gọi lại → action chạy); `failingListenerKeepsPublicationIncomplete` (producer commit, publication chưa hoàn tất); `resubmittedPublicationCompletes` (listener lỗi lần đầu, gửi lại → hoàn tất, hiệu ứng đúng 1 lần). Dùng Awaitility cho phần async.
- [ ] Run → FAIL.
- [ ] Cài đặt. Marker ghi bằng `insert … on conflict do nothing`, 0 dòng thì bỏ qua. DDL publication và API gửi lại lấy từ tài liệu đúng phiên bản Modulith trong `pom.xml`.
- [ ] Run `./mvnw verify` → PASS. Commit `feat: add idempotent consumers and event resubmission`.

### Task 6: Lỗi API

**Files:** Create: `shared/infrastructure/web/ApiExceptionHandler.java`; Test: `ApiExceptionHandlerTest.java`

**Interfaces:** Produces: ánh xạ `NotFound`→404, `Forbidden`→403, `Conflict` và `OptimisticLockingFailureException`→409 (`code=concurrent_update` cho loại sau), `DomainException` khác→422, lỗi validation→400 (`code=validation_failed`, `errors[{field,message}]`).

- [ ] Test MockMvc một controller giả cho từng dòng ánh xạ; thêm test lỗi bất ngờ → 500 không chứa stack trace.
- [ ] FAIL → cài đặt → PASS. Commit `feat: map errors to problem details`.

### Task 7: Module Identity (mẫu tổ chức module)

**Files:** Create trong `identity/`: `domain/user/{User,Email,SystemRole}.java`; `application/port/{UserRepository,PasswordHasher,TokenIssuer}.java`; `application/usecase/{LoginUseCase,ChangeUserStatusUseCase,AssignRoleUseCase}.java`; `infrastructure/{persistence,security}/…`; `presentation/rest/{AuthController,AdminUserController}.java`; `contracts/CurrentUser.java`, `contracts/CurrentUserProvider.java`; `IdentityConfig.java`; migration; `shared/infrastructure/web/SecurityConfig.java`

**Interfaces (Produces):**
- `record CurrentUser(UUID id, boolean admin)`; `CurrentUserProvider.require(): CurrentUser`
- `POST /api/v1/auth/login {email,password}` → `200 {accessToken, expiresAt}`
- `GET /api/v1/auth/me` → `{id,email,displayName,role}`
- `PATCH /api/v1/admin/users/{id}` `{status?, role?}`
- `SystemRole { ADMIN, USER }`

- [ ] Unit test use case với fake repository: `loginReturnsTokenForValidCredentials`; `unknownEmailAndWrongPasswordGiveSameError` (cùng `code=invalid_credentials`); `lockedUserCannotLogin` (`code=user_locked`).
- [ ] Integration test: `/me` không token → 401; user thường gọi API admin → 403; user bị khóa dùng token cũ → 401.
- [ ] FAIL → cài đặt: JWT HS256 qua Nimbus, hạn 30 phút, khóa từ `JWT_SECRET` (từ chối khởi động nếu < 32 byte); Argon2; kiểm tra trạng thái user mỗi request. Seed admin, giảng viên, trợ giảng, học viên chỉ ở profile `dev`.
- [ ] `./mvnw verify` → PASS. Commit `feat(identity): add authentication and user administration`.

Tự đăng ký tài khoản chưa có trong SRS nên không thuộc task này.

### Task 8: Course tối thiểu và contract

**Files:** Create trong `course/`: `domain/{Course,CourseMember,CourseRole}.java`, use case `CreateCourseUseCase`, `AddLessonUseCase`, `PublishCourseUseCase`, persistence, REST, `contracts/{CourseOutlineQuery,CourseMembershipQuery}.java`, migration

**Interfaces (Produces):**
- `CourseOutlineQuery.findPublished(UUID courseId): Optional<CourseOutline>`; `record CourseOutline(UUID courseId, List<LessonRef> lessons)`; `record LessonRef(UUID lessonId, int position, String title)`
- `CourseMembershipQuery.roleOf(UUID userId, UUID courseId): Optional<CourseRole>`; `CourseRole {INSTRUCTOR, ASSISTANT}` nằm trong `contracts`. Tư cách học viên thuộc `learning`.
- `POST /api/v1/courses`, `POST /api/v1/courses/{id}/lessons`, `POST /api/v1/courses/{id}/publish`

Bản tối thiểu: danh sách bài phẳng. Composite và Factory Method thuộc plan 03.

- [ ] Test: `creatorBecomesInstructor`; `publishWithoutLessonFails` (`code=course_empty`); `nonInstructorCannotAddLesson` (403); `findPublishedHidesDraft`.
- [ ] FAIL → cài đặt → PASS. Commit `feat(course): add minimal course authoring`.

### Task 9: Use case mẫu `CompleteLesson`

**Files:** Create trong `learning/`: `domain/enrollment/Enrollment.java`, `application/usecase/{EnrollUseCase,CompleteLessonUseCase}.java`, `application/port/EnrollmentRepository.java`, `domain/enrollment/LessonCompletedInEnrollment.java` (implements `DomainEvent`), persistence, REST, `contracts/{StudentEnrolled,LessonCompleted}.java`, migration; Test: `EnrollmentTest`, `CompleteLessonUseCaseTest`, `CompleteLessonIT`

**Interfaces:**
- Consumes: `CourseOutlineQuery`, `CurrentUserProvider`, `UnitOfWork`, `EventPublisher`.
- Produces:
  - `record LessonCompleted(UUID eventId, Instant occurredAt, UUID enrollmentId, UUID studentId, UUID courseId, UUID lessonId, int progressPercent) implements IntegrationEvent`
  - `record StudentEnrolled(UUID eventId, Instant occurredAt, UUID studentId, UUID courseId) implements IntegrationEvent`
  - `Enrollment.completeLesson(UUID lessonId, int totalLessons, Clock clock)`
  - `POST /api/v1/courses/{courseId}/enrollments`; `POST /api/v1/enrollments/{id}/lessons/{lessonId}/completion` → `{progressPercent}`

State và Chain of Responsibility thuộc plan 05.

- [ ] Domain test:

```java
@Test void completingTwiceKeepsProgressAndEmitsOneEvent() {
    var e = Enrollment.enroll(studentId, courseId, clock);
    e.pullEvents();
    e.completeLesson(lessonId, 4, clock);
    e.completeLesson(lessonId, 4, clock);
    assertThat(e.progressPercent(4)).isEqualTo(25);
    assertThat(e.pullEvents()).hasSize(1);
}
```

- [ ] Use case test (fake, không Spring): `rejectsOtherStudentsEnrollment` → `ForbiddenException`; `rejectsLessonOutsideCourse` → `code=lesson_not_in_course`; `duplicateEnrollmentIsConflict`.
- [ ] IT: `concurrentCompletionsKeepBothLessons` (2 thread, 2 bài, chốt bằng `CyclicBarrier`; kết quả đủ 2 bài); `eventPublicationRolledBackWithData`.
- [ ] FAIL → cài đặt. Thứ tự trong `execute`: trong `UnitOfWork`: load → kiểm tra chủ sở hữu → kiểm tra bài thuộc outline → domain → `save` → chuyển `pullEvents()` thành integration event → `publish`. `@Version` được mang trong domain; save entity với version đã đọc. Hoàn thành bài mới phải tăng version của root. Retry tối đa 3 lần đặt **bên ngoài** `UnitOfWork`, qua decorator của use case trong `infrastructure`.
- [ ] `./mvnw verify` → PASS. Commit `feat(learning): add enrollment and lesson completion`.

### Task 10: Engagement projection và test xuyên module

**Files:** Create trong `engagement/`: `application/usecase/{ProjectEnrollmentUseCase,ProjectLessonCompletionUseCase,GetCourseStatsUseCase}.java`, `presentation/event/LearningEventsListener.java`, persistence, REST, migration; Test: `WalkingSkeletonIT.java`

**Interfaces:** Consumes: event Task 9, `IdempotentConsumer`, `CourseMembershipQuery`. Produces: `GET /api/v1/courses/{courseId}/stats` → `{studentCount, completedLessonCount}`.

- [ ] `WalkingSkeletonIT`: giảng viên tạo, thêm bài, xuất bản → học viên đăng ký, hoàn thành → chờ stats = `{1, 1}`. Gửi lại cùng `LessonCompleted` → vẫn `{1,1}`. Học viên gọi stats → 403.
- [ ] FAIL → cài đặt, cộng số bằng câu lệnh cập nhật nguyên tử → PASS. Commit `feat(engagement): project course statistics`.

### Task 11: Profile, đóng gói, CI, quy tắc repo

**Files:** Create: `application-api.yml`, `application-worker.yml`, `backend/Dockerfile`, `.github/workflows/ci.yml`, `CLAUDE.md`, `docs/adr/0001…0006.md`, `docs/architecture/{context,container}.puml`; Modify: `infra/docker-compose.yml`

**Interfaces:** Produces: `docker compose --profile app up` chạy `api`, `worker`.

- [ ] `worker`: `spring.main.web-application-type=none`, giới hạn `cpus: "2"`, giữ tiến trình sống bằng `spring.main.keep-alive=true`.
- [ ] JaCoCo `check`: LINE ≥ 0.70 cho `**/domain/**`, `**/application/**`.
- [ ] CI chạy `./mvnw -B verify` với JDK 21.
- [ ] ADR: 0001 Modular Monolith; 0002 Clean Architecture; 0003 Spring Boot 4.1.x; 0004 contract, event và đảo phụ thuộc; 0005 schema theo module; 0006 event registry và idempotency. Mỗi ADR: bối cảnh, quyết định, phương án khác, hệ quả.
- [ ] `CLAUDE.md`: chép roadmap mục 2 và 5, trỏ tới mục 3.
- [ ] Run: `docker compose -f infra/docker-compose.yml --profile app up -d --build`, `curl -f localhost:8080/actuator/health` → `UP`; log worker không lỗi; tắt worker, bật lại vẫn chạy.
- [ ] Commit `ci: add containers, pipeline and architecture records`.

### Task 12: Thử nghiệm HLS và link có hạn (bỏ đi sau khi học xong)

**Files:** Create: `infra/spikes/hls/{docker-compose.yml,nginx.conf,run.sh,README.md}`

**Interfaces:** Produces: cấu hình `secure_link` và công thức ký đã kiểm chứng cho plan 04.

- [ ] `run.sh`: tạo clip thử 60 giây bằng FFmpeg `testsrc` + `sine`, chuyển HLS 720p (`-hls_time 6 -hls_playlist_type vod`).
- [ ] Cấu hình Nginx cho `/hls/{token}/{expires}/{assetId}/{file}`; token tính trên `expires`, `assetId` và secret.
- [ ] Xác nhận: link đúng → playlist và segment `200`; token sai → `403`; hết hạn → `410`; đổi `assetId` → `403`.
- [ ] Ghi vào README: thời gian chuyển mã đo được, CPU, cấu hình máy.
- [ ] Commit `spike: validate signed HLS delivery`.
