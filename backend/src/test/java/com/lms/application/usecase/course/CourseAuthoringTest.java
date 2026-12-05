package com.lms.application.usecase.course;

import com.lms.application.usecase.course.publication.HasLessonsCheck;
import com.lms.application.port.course.CourseRepository;
import com.lms.application.query.course.CourseQueries;
import com.lms.application.event.course.CourseOutlineChanged;
import com.lms.application.event.course.LessonAdded;
import com.lms.application.api.course.CourseRole;
import com.lms.application.api.course.LessonRef;
import com.lms.domain.course.Attachment;
import com.lms.domain.course.Course;
import com.lms.domain.course.content.LessonTypes;
import com.lms.application.api.media.MediaAssetQuery;
import com.lms.application.shared.UnitOfWork;
import com.lms.kernel.DomainException;
import com.lms.kernel.ForbiddenException;
import com.lms.kernel.IntegrationEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CourseAuthoringTest {

    private static final class InMemoryCourses implements CourseRepository {
        private final Map<UUID, Course> byId = new HashMap<>();

        public Optional<Course> findById(UUID id) {
            return Optional.ofNullable(byId.get(id));
        }

        public void save(Course course) {
            byId.put(course.id(), course);
        }
    }

    private static final Map<String, String> ARTICLE = Map.of("markdown", "# Nội dung");

    private final CourseRepository courses = new InMemoryCourses();
    private final UnitOfWork unitOfWork = new UnitOfWork() {
        public <T> T execute(Supplier<T> work) {
            return work.get();
        }
    };
    private final CreateCourseUseCase create = new CreateCourseUseCase(courses, unitOfWork, (userId, permission) -> true);
    private final List<IntegrationEvent> published = new ArrayList<>();
    private final OutlineChanges changes = new OutlineChanges(published::addAll, Clock.systemUTC());
    private final Map<UUID, MediaAssetQuery.AssetInfo> assets = new HashMap<>();
    private final Map<UUID, UUID> quizOwners = new HashMap<>();
    /** Video còn đang chuyển mã. */
    private final java.util.Set<UUID> processing = new java.util.HashSet<>();
    private final CourseContentUseCases content = new CourseContentUseCases(courses, unitOfWork,
            LessonTypes.standard(), changes, new LessonAssets(courses, id -> Optional.ofNullable(assets.get(id)),
                    id -> Optional.ofNullable(quizOwners.get(id)), LessonTypes.standard(),
                    id -> !processing.contains(id)));
    private final CourseVisibilityUseCases visibility =
            new CourseVisibilityUseCases(courses, unitOfWork, changes, new HasLessonsCheck());
    private final CourseQueries queries = new CourseQueries(courses);

    private final UUID teacher = UUID.randomUUID();

    private UUID newCourse() {
        return create.execute(new CreateCourse.Command(teacher, "Kiến trúc phần mềm"));
    }

    private UUID section(UUID courseId, String title) {
        return content.addSection(teacher, courseId, title);
    }

    private UUID article(UUID courseId, UUID sectionId, String title) {
        return content.addLesson(teacher, courseId, sectionId, title, "ARTICLE", ARTICLE);
    }

    private void publish(UUID courseId) {
        visibility.publish(teacher, courseId);
    }

    private List<UUID> outlineIds(UUID courseId) {
        return queries.findPublished(courseId).orElseThrow().lessons().stream()
                .map(LessonRef::lessonId).toList();
    }

    private static void assertCode(Runnable action, String code) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(DomainException.class,
                e -> assertThat(e.code()).isEqualTo(code));
    }

    @Test
    void creatorBecomesInstructor() {
        var courseId = newCourse();

        assertThat(queries.roleOf(teacher, courseId)).contains(CourseRole.INSTRUCTOR);
        assertThat(queries.roleOf(UUID.randomUUID(), courseId)).isEmpty();
    }

    @Test
    void publishWithoutLessonFails() {
        var courseId = newCourse();
        section(courseId, "Chương 1");

        assertCode(() -> publish(courseId), "course_empty");
    }

    @Test
    void nonInstructorCannotChangeContent() {
        var courseId = newCourse();

        assertThatThrownBy(() -> content.addSection(UUID.randomUUID(), courseId, "Chương"))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void outlineFollowsSectionThenLessonOrder() {
        var courseId = newCourse();
        var one = section(courseId, "Chương 1");
        var two = section(courseId, "Chương 2");
        var later = article(courseId, two, "Bài 2.1");
        var first = article(courseId, one, "Bài 1.1");
        assertThat(queries.findPublished(courseId)).isEmpty();

        publish(courseId);

        var lessons = queries.findPublished(courseId).orElseThrow().lessons();
        assertThat(lessons).extracting("lessonId").containsExactly(first, later);
        assertThat(lessons).extracting("position").containsExactly(1, 2);
        assertThat(lessons).extracting("sectionTitle").containsExactly("Chương 1", "Chương 2");
        assertThat(lessons).extracting("type").containsOnly("ARTICLE");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "VIDEO    | source  | YOUTUBE",
            "VIDEO    | source  | VIMEO",
            "ARTICLE  | markdown| ' '",
            "DOCUMENT | assetId | not-a-uuid",
            "QUIZ     | other   | x",
            "UNKNOWN  | a       | b"})
    void invalidContentIsRejected(String type, String key, String value) {
        var courseId = newCourse();
        var sectionId = section(courseId, "Chương 1");

        assertCode(() -> content.addLesson(teacher, courseId, sectionId, "Bài", type, Map.of(key, value)),
                type.equals("UNKNOWN") ? "unknown_lesson_type" : "invalid_lesson_content");
    }

    @Test
    void validContentOfEachTypeIsAccepted() {
        var courseId = newCourse();
        var sectionId = section(courseId, "Chương 1");
        var videoId = asset(courseId, true);
        var documentId = asset(courseId, false);

        content.addLesson(teacher, courseId, sectionId, "Video", "VIDEO",
                Map.of("source", "YOUTUBE", "youtubeId", "dQw4w9WgXcQ"));
        content.addLesson(teacher, courseId, sectionId, "Video tải lên", "VIDEO",
                Map.of("source", "UPLOAD", "assetId", videoId.toString()));
        content.addLesson(teacher, courseId, sectionId, "Tài liệu", "DOCUMENT", Map.of("assetId", documentId.toString()));
        var foreignQuiz = UUID.randomUUID();
        quizOwners.put(foreignQuiz, UUID.randomUUID());
        assertThatThrownBy(() -> content.addLesson(teacher, courseId, sectionId, "Của người khác", "QUIZ",
                Map.of("quizId", foreignQuiz.toString())))
                .hasMessageContaining("bài kiểm tra");
        var quiz = UUID.randomUUID();
        quizOwners.put(quiz, courseId);
        content.addLesson(teacher, courseId, sectionId, "Kiểm tra", "QUIZ", Map.of("quizId", quiz.toString()));
        publish(courseId);

        assertThat(queries.findPublished(courseId).orElseThrow().lessons()).hasSize(4);
    }

    @Test
    void editingKeepsTheLessonIdAndRemovedContentLeavesTheOutline() {
        var courseId = newCourse();
        var one = section(courseId, "Chương 1");
        var two = section(courseId, "Chương 2");
        var kept = article(courseId, one, "Cũ");
        var removed = article(courseId, one, "Sẽ xóa");
        article(courseId, two, "Xóa theo chương");
        publish(courseId);

        content.updateLesson(teacher, courseId, kept, "Mới", ARTICLE);
        content.removeLesson(teacher, courseId, removed);
        content.removeSection(teacher, courseId, two);

        assertThat(queries.findPublished(courseId).orElseThrow().lessons())
                .singleElement().satisfies(lesson -> {
                    assertThat(lesson.lessonId()).isEqualTo(kept);
                    assertThat(lesson.title()).isEqualTo("Mới");
                });
    }

    @Test
    void publishedCourseCannotLoseItsLastLesson() {
        var courseId = newCourse();
        var sectionId = section(courseId, "Chương 1");
        var only = article(courseId, sectionId, "Bài");
        publish(courseId);

        assertCode(() -> content.removeLesson(teacher, courseId, only), "course_empty");
        assertCode(() -> content.removeSection(teacher, courseId, sectionId), "course_empty");
    }

    @Test
    void sectionsAndLessonsCanBeReordered() {
        var courseId = newCourse();
        var one = section(courseId, "Chương 1");
        var two = section(courseId, "Chương 2");
        var a = article(courseId, one, "A");
        var b = article(courseId, one, "B");
        var c = article(courseId, two, "C");
        publish(courseId);

        content.reorderLessons(teacher, courseId, one, List.of(b, a));
        content.reorderSections(teacher, courseId, List.of(two, one));
        var d = article(courseId, one, "D");

        assertThat(outlineIds(courseId)).containsExactly(c, b, a, d);
    }

    @Test
    void reorderMustListExactlyTheCurrentItems() {
        var courseId = newCourse();
        var one = section(courseId, "Chương 1");
        var a = article(courseId, one, "A");
        var b = article(courseId, one, "B");

        assertCode(() -> content.reorderLessons(teacher, courseId, one, List.of(a)), "invalid_order");
        assertCode(() -> content.reorderLessons(teacher, courseId, one, List.of(a, a)), "invalid_order");
        assertCode(() -> content.reorderLessons(teacher, courseId, one, List.of(a, b, UUID.randomUUID())),
                "invalid_order");
        assertCode(() -> content.reorderSections(teacher, courseId, List.of()), "invalid_order");
    }

    @Test
    void hiddenCourseHasNoPublicOutline() {
        var courseId = newCourse();
        article(courseId, section(courseId, "Chương 1"), "A");
        publish(courseId);

        visibility.unpublish(teacher, courseId);

        assertThat(queries.findPublished(courseId)).isEmpty();
        assertThatThrownBy(() -> visibility.unpublish(UUID.randomUUID(), courseId))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void lessonSettingsAppearInTheOutline() {
        var courseId = newCourse();
        var lessonId = article(courseId, section(courseId, "Chương 1"), "A");
        var opensAt = Instant.parse("2027-01-01T00:00:00Z");

        content.configureLesson(teacher, courseId, lessonId, opensAt,
                List.of(new EditCourseContent.AttachmentInput(asset(courseId, false), "Slide.pdf")));
        publish(courseId);

        assertThat(queries.findPublished(courseId).orElseThrow().lessons().getFirst().availableFrom())
                .isEqualTo(opensAt);
    }

    @Test
    void attachmentsNeedANameAndAreLimited() {
        var courseId = newCourse();
        var lessonId = article(courseId, section(courseId, "Chương 1"), "A");
        var tooMany = Collections.nCopies(11, new EditCourseContent.AttachmentInput(asset(courseId, false), "a"));

        assertCode(() -> content.configureLesson(teacher, courseId, lessonId, null, tooMany),
                "too_many_attachments");
        assertCode(() -> new Attachment(UUID.randomUUID(), " "), "invalid_attachment");
    }

    @Test
    void outlineChangesAreAnnouncedOnlyWhenLearnersCanSeeThem() {
        var courseId = newCourse();
        var one = section(courseId, "Chương 1");
        article(courseId, one, "A");
        assertThat(published).isEmpty();

        publish(courseId);
        article(courseId, one, "B");
        visibility.unpublish(teacher, courseId);
        article(courseId, one, "C");

        assertThat(published).filteredOn(CourseOutlineChanged.class::isInstance).hasSize(3)
                .allSatisfy(event -> assertThat(((CourseOutlineChanged) event).courseId()).isEqualTo(courseId));
        // Chỉ bài thêm lúc khóa đang xuất bản mới được báo là bài mới
        assertThat(published).filteredOn(LessonAdded.class::isInstance).singleElement()
                .satisfies(event -> assertThat(((LessonAdded) event).title()).isEqualTo("B"));
    }

    private UUID asset(UUID owningCourse, boolean video) {
        var id = UUID.randomUUID();
        assets.put(id, new MediaAssetQuery.AssetInfo(owningCourse, video, false, true, UUID.randomUUID()));
        return id;
    }

    private UUID videoLesson(UUID courseId, UUID sectionId, UUID assetId) {
        return content.addLesson(teacher, courseId, sectionId, "Video", "VIDEO",
                Map.of("source", "UPLOAD", "assetId", assetId.toString()));
    }

    @Test
    void anotherTeachersFileCannotBeAttachedToGainAccess() {
        var courseId = newCourse();
        var sectionId = section(courseId, "Chương 1");
        var lessonId = article(courseId, sectionId, "A");
        var otherTeacher = UUID.randomUUID();
        var otherCourse = create.execute(new CreateCourse.Command(otherTeacher, "Khóa người khác"));
        var foreignVideo = asset(otherCourse, true);
        var foreignFile = asset(otherCourse, false);

        assertCode(() -> videoLesson(courseId, sectionId, foreignVideo), "asset_not_usable");
        assertCode(() -> content.configureLesson(teacher, courseId, lessonId, null,
                List.of(new EditCourseContent.AttachmentInput(foreignFile, "x"))), "asset_not_usable");
    }

    @Test
    void filesFromAnotherOwnCourseCanBeReused() {
        var first = newCourse();
        var second = newCourse();
        var video = asset(first, true);

        videoLesson(second, section(second, "Chương 1"), video);
    }

    @Test
    void aPublishedCourseOnlyAcceptsVideosThatFinishedProcessing() {
        var courseId = newCourse();
        var sectionId = section(courseId, "Chương 1");
        var pending = asset(courseId, true);
        processing.add(pending);
        // Khóa nháp chưa ai học, nên vẫn gắn được video đang chuyển mã để soạn tiếp
        videoLesson(courseId, sectionId, pending);
        visibility.unpublish(teacher, courseId);
        processing.clear();
        visibility.publish(teacher, courseId);
        var another = asset(courseId, true);
        processing.add(another);

        assertCode(() -> videoLesson(courseId, sectionId, another), "video_not_ready");
    }

    @Test
    void missingOrWrongKindOfFileIsRejected() {
        var courseId = newCourse();
        var sectionId = section(courseId, "Chương 1");
        var document = asset(courseId, false);
        var unusable = UUID.randomUUID();
        assets.put(unusable, new MediaAssetQuery.AssetInfo(courseId, true, false, false, UUID.randomUUID()));

        assertCode(() -> videoLesson(courseId, sectionId, UUID.randomUUID()), "asset_not_usable");
        assertCode(() -> videoLesson(courseId, sectionId, document), "asset_not_usable");
        assertCode(() -> videoLesson(courseId, sectionId, unusable), "asset_not_usable");
        assertCode(() -> content.addLesson(teacher, courseId, sectionId, "Tài liệu", "DOCUMENT",
                Map.of("assetId", asset(courseId, true).toString())), "asset_not_usable");
    }
}
