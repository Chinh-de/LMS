package com.lms.course.application.usecase;

import com.lms.course.application.port.CourseRepository;
import com.lms.course.application.query.CourseQueries;
import com.lms.course.contracts.CourseRole;
import com.lms.course.domain.Course;
import com.lms.shared.application.UnitOfWork;
import com.lms.shared.kernel.DomainException;
import com.lms.shared.kernel.ForbiddenException;
import org.junit.jupiter.api.Test;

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

    private final CourseRepository courses = new InMemoryCourses();
    private final UnitOfWork unitOfWork = new UnitOfWork() {
        public <T> T execute(Supplier<T> work) {
            return work.get();
        }
    };
    private final CreateCourseUseCase create = new CreateCourseUseCase(courses, unitOfWork);
    private final AddLessonUseCase addLesson = new AddLessonUseCase(courses, unitOfWork);
    private final PublishCourseUseCase publish = new PublishCourseUseCase(courses, unitOfWork);
    private final CourseQueries queries = new CourseQueries(courses);

    private final UUID teacher = UUID.randomUUID();

    private UUID newCourse() {
        return create.execute(new CreateCourseUseCase.Command(teacher, "Kiến trúc phần mềm"));
    }

    private UUID lesson(UUID courseId, String title) {
        return addLesson.execute(new AddLessonUseCase.Command(teacher, courseId, title));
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

        assertThatThrownBy(() -> publish.execute(new PublishCourseUseCase.Command(teacher, courseId)))
                .isInstanceOfSatisfying(DomainException.class,
                        e -> assertThat(e.code()).isEqualTo("course_empty"));
    }

    @Test
    void nonInstructorCannotAddLessonOrPublish() {
        var courseId = newCourse();
        var stranger = UUID.randomUUID();

        assertThatThrownBy(() -> addLesson.execute(new AddLessonUseCase.Command(stranger, courseId, "Bài 1")))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> publish.execute(new PublishCourseUseCase.Command(stranger, courseId)))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void outlineIsVisibleOnlyAfterPublishingAndKeepsLessonOrder() {
        var courseId = newCourse();
        var first = lesson(courseId, "Bài 1");
        var second = lesson(courseId, "Bài 2");
        assertThat(queries.findPublished(courseId)).isEmpty();

        publish.execute(new PublishCourseUseCase.Command(teacher, courseId));

        assertThat(queries.findPublished(courseId)).hasValueSatisfying(outline ->
                assertThat(outline.lessons()).extracting("lessonId").containsExactly(first, second));
    }
}
