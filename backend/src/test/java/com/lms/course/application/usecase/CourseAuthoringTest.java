package com.lms.course.application.usecase;

import com.lms.course.application.port.CourseRepository;
import com.lms.course.application.query.CourseQueries;
import com.lms.course.contracts.CourseRole;
import com.lms.course.domain.Course;
import com.lms.course.domain.content.LessonTypes;
import com.lms.shared.application.UnitOfWork;
import com.lms.shared.kernel.DomainException;
import com.lms.shared.kernel.ForbiddenException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.HashMap;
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
    private final CreateCourseUseCase create = new CreateCourseUseCase(courses, unitOfWork);
    private final CourseContentUseCases content =
            new CourseContentUseCases(courses, unitOfWork, LessonTypes.standard());
    private final PublishCourseUseCase publish = new PublishCourseUseCase(courses, unitOfWork);
    private final CourseQueries queries = new CourseQueries(courses);

    private final UUID teacher = UUID.randomUUID();

    private UUID newCourse() {
        return create.execute(new CreateCourseUseCase.Command(teacher, "Kiến trúc phần mềm"));
    }

    private UUID section(UUID courseId, String title) {
        return content.addSection(teacher, courseId, title);
    }

    private UUID article(UUID courseId, UUID sectionId, String title) {
        return content.addLesson(teacher, courseId, sectionId, title, "ARTICLE", ARTICLE);
    }

    private void publish(UUID courseId) {
        publish.execute(new PublishCourseUseCase.Command(teacher, courseId));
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
        var id = UUID.randomUUID().toString();

        content.addLesson(teacher, courseId, sectionId, "Video", "VIDEO",
                Map.of("source", "YOUTUBE", "youtubeId", "dQw4w9WgXcQ"));
        content.addLesson(teacher, courseId, sectionId, "Video tải lên", "VIDEO",
                Map.of("source", "UPLOAD", "assetId", id));
        content.addLesson(teacher, courseId, sectionId, "Tài liệu", "DOCUMENT", Map.of("assetId", id));
        content.addLesson(teacher, courseId, sectionId, "Kiểm tra", "QUIZ", Map.of("quizId", id));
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
}
