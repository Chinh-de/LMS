package com.lms.learning.application.usecase;

import com.lms.learning.application.port.in.EnrollRequestData;

import com.lms.course.contracts.CourseEnrollmentPolicy;
import com.lms.course.contracts.CourseOutline;
import com.lms.course.contracts.CourseOutlineQuery;
import com.lms.course.contracts.LessonRef;
import com.lms.learning.application.port.out.EnrollmentRepository;
import com.lms.learning.contracts.CourseCompleted;
import com.lms.learning.contracts.LessonCompleted;
import com.lms.learning.contracts.StudentEnrolled;
import com.lms.learning.domain.enrollment.Enrollment;
import com.lms.payment.contracts.CoursePurchases;
import com.lms.shared.application.IdempotentConsumer;
import com.lms.shared.application.EventPublisher;
import com.lms.shared.application.UnitOfWork;
import com.lms.shared.kernel.ConflictException;
import com.lms.shared.kernel.DomainException;
import com.lms.shared.kernel.ForbiddenException;
import com.lms.shared.kernel.IntegrationEvent;
import com.lms.shared.kernel.NotFoundException;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LearningUseCaseTest {

    private static final class InMemoryEnrollments implements EnrollmentRepository {
        private final Map<UUID, Enrollment> byId = new HashMap<>();

        public Optional<Enrollment> findWithdrawn(UUID studentId, UUID courseId) {
            return Optional.empty();
        }

        public Optional<Enrollment> findById(UUID id) {
            return Optional.ofNullable(byId.get(id));
        }

        public Optional<Enrollment> findByStudentAndCourse(UUID studentId, UUID courseId) {
            return byId.values().stream()
                    .filter(e -> e.studentId().equals(studentId) && e.courseId().equals(courseId))
                    .findFirst();
        }

        public PageResult<Enrollment> findByStudent(UUID studentId, PageQuery page) {
            throw new UnsupportedOperationException();
        }

        public List<Enrollment> findUnfinished(UUID courseId) {
            throw new UnsupportedOperationException();
        }

        public List<UUID> studentIds(UUID courseId) {
            throw new UnsupportedOperationException();
        }

        public List<Enrollment> findByCourse(UUID courseId) {
            throw new UnsupportedOperationException();
        }

        public boolean exists(UUID studentId, UUID courseId) {
            return byId.values().stream()
                    .anyMatch(e -> e.studentId().equals(studentId) && e.courseId().equals(courseId));
        }

        public void add(Enrollment enrollment) {
            byId.put(enrollment.id(), enrollment);
        }

        public void save(Enrollment enrollment) {
            byId.put(enrollment.id(), enrollment);
        }
    }

    private final UUID courseId = UUID.randomUUID();
    private final UUID lessonId = UUID.randomUUID();
    private final UUID student = UUID.randomUUID();

    private final UUID secondLessonId = UUID.randomUUID();

    private final CourseOutlineQuery outlines = id -> id.equals(courseId)
            ? Optional.of(new CourseOutline(courseId, List.of(
                    lesson(lessonId, 1), lesson(secondLessonId, 2))))
            : Optional.empty();
    private final EnrollmentRepository enrollments = new InMemoryEnrollments();
    private final List<IntegrationEvent> published = new ArrayList<>();
    private final EventPublisher publisher = published::addAll;
    private final UnitOfWork unitOfWork = new UnitOfWork() {
        public <T> T execute(Supplier<T> work) {
            return work.get();
        }
    };
    private final Clock clock = Clock.systemUTC();
    private final CourseEnrollmentPolicy policy = (id, code) -> !"wrong".equals(code);
    private final EnrollInteractor enroll =
            new EnrollInteractor(enrollments, outlines, policy, unitOfWork, publisher, clock,
                    (userId, permission) -> mayEnroll, (userId, courseId) -> Optional.ofNullable(staffRole),
                    purchases());
    private boolean mayEnroll = true;
    private com.lms.course.contracts.CourseRole staffRole;
    private boolean priced;
    private boolean paid;
    private final Set<UUID> handled = new HashSet<>();
    private final IdempotentConsumer consumer = (eventId, name, work) -> {
        if (handled.add(eventId)) {
            work.run();
        }
    };
    private final EnrollPaidStudentUseCase enrollPaid =
            new EnrollPaidStudentUseCase(enrollments, consumer, unitOfWork, publisher, clock);
    private final CompleteLessonUseCase complete =
            new CompleteLessonUseCase(enrollments, outlines, unitOfWork, publisher, clock);

    private CoursePurchases purchases() {
        return new CoursePurchases() {
            public boolean requiresPayment(UUID id) {
                return priced;
            }

            public boolean hasPaid(UUID userId, UUID id) {
                return paid;
            }
        };
    }

    private static LessonRef lesson(UUID id, int position) {
        return new LessonRef(id, position, "Bài " + position, UUID.randomUUID(), "Chương", "ARTICLE", null);
    }

    private UUID enrolled() {
        return enrollWith(student, courseId, null);
    }

    @Test
    void anAccountWithoutTheEnrollPermissionIsRefused() {
        mayEnroll = false;

        assertThatThrownBy(this::enrolled).isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("học viên");
    }

    @Test
    void courseStaffCannotEnrollInTheirOwnCourse() {
        staffRole = com.lms.course.contracts.CourseRole.INSTRUCTOR;

        assertThatThrownBy(this::enrolled).isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("phụ trách");
    }

    @Test
    void enrollingPublishesStudentEnrolled() {
        enrolled();

        assertThat(published).singleElement().isInstanceOfSatisfying(StudentEnrolled.class, event -> {
            assertThat(event.studentId()).isEqualTo(student);
            assertThat(event.courseId()).isEqualTo(courseId);
        });
    }

    @Test
    void duplicateEnrollmentIsConflict() {
        enrolled();

        assertThatThrownBy(this::enrolled).isInstanceOf(ConflictException.class);
    }

    @Test
    void cannotEnrollInAnUnpublishedCourse() {
        assertThatThrownBy(() -> enrollWith(student, UUID.randomUUID(), null))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void rejectedEnrollmentCodeCreatesNothing() {
        assertThatThrownBy(() -> enrollWith(student, courseId, "wrong"))
                .isInstanceOf(ForbiddenException.class);
        assertThat(published).isEmpty();
    }

    @Test
    void completingPublishesLessonCompletedOnce() {
        var enrollmentId = enrolled();
        published.clear();
        var command = new CompleteLesson.Command(student, enrollmentId, lessonId);

        assertThat(complete.execute(command).progressPercent()).isEqualTo(50);
        assertThat(complete.execute(command).progressPercent()).isEqualTo(50);

        assertThat(published).singleElement().isInstanceOfSatisfying(LessonCompleted.class, event -> {
            assertThat(event.lessonId()).isEqualTo(lessonId);
            assertThat(event.progressPercent()).isEqualTo(50);
        });
    }

    @Test
    void rejectsOtherStudentsEnrollment() {
        var enrollmentId = enrolled();

        assertThatThrownBy(() -> complete.execute(
                new CompleteLesson.Command(UUID.randomUUID(), enrollmentId, lessonId)))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void rejectsLessonOutsideCourse() {
        var enrollmentId = enrolled();

        assertThatThrownBy(() -> complete.execute(
                new CompleteLesson.Command(student, enrollmentId, UUID.randomUUID())))
                .isInstanceOfSatisfying(DomainException.class,
                        e -> assertThat(e.code()).isEqualTo("lesson_not_in_course"));
    }

    @Test
    void aLockedLessonCannotBeCompleted() {
        var enrollmentId = enrolled();
        var second = outlines.findPublished(courseId).orElseThrow().lessons().get(1).lessonId();

        assertThatThrownBy(() -> complete.execute(
                new CompleteLesson.Command(student, enrollmentId, second)))
                .isInstanceOfSatisfying(ForbiddenException.class,
                        e -> assertThat(e.code()).isEqualTo("lesson_locked"));
    }

    @Test
    void aVideoLessonCannotBeMarkedCompleteWithoutWatchingIt() {
        CourseOutlineQuery videoCourse = id -> Optional.of(new CourseOutline(courseId, List.of(
                new LessonRef(lessonId, 1, "Video", UUID.randomUUID(), "Chương", "VIDEO", null))));
        var useCase = new CompleteLessonUseCase(enrollments, videoCourse, unitOfWork, publisher, clock);
        var enrollmentId = enrolled();

        assertThatThrownBy(() -> useCase.execute(
                new CompleteLesson.Command(student, enrollmentId, lessonId)))
                .isInstanceOfSatisfying(DomainException.class,
                        e -> assertThat(e.code()).isEqualTo("video_not_watched"));
    }

    @Test
    void finishingTheLastLessonPublishesCourseCompletedOnce() {
        var enrollmentId = enrolled();
        published.clear();

        complete.execute(new CompleteLesson.Command(student, enrollmentId, lessonId));
        assertThat(published).noneMatch(CourseCompleted.class::isInstance);
        complete.execute(new CompleteLesson.Command(student, enrollmentId, secondLessonId));
        complete.execute(new CompleteLesson.Command(student, enrollmentId, secondLessonId));

        assertThat(published).filteredOn(CourseCompleted.class::isInstance).singleElement()
                .isInstanceOfSatisfying(CourseCompleted.class,
                        event -> assertThat(event.studentId()).isEqualTo(student));
    }

    @Test
    void aPricedCourseCannotBeSelfEnrolledWithoutPaying() {
        priced = true;

        assertThatThrownBy(this::enrolled).isInstanceOfSatisfying(ForbiddenException.class,
                e -> assertThat(e.code()).isEqualTo("payment_required"));
        assertThat(published).isEmpty();
    }

    @Test
    void aStudentWhoPaidCanEnroll() {
        priced = true;
        paid = true;

        enrolled();

        assertThat(enrollments.exists(student, courseId)).isTrue();
    }

    @Test
    void aSuccessfulPaymentEnrollsOnceEvenIfDeliveredTwice() {
        var eventId = UUID.randomUUID();

        enrollPaid.execute(eventId, student, courseId);
        enrollPaid.execute(eventId, student, courseId);

        assertThat(enrollments.exists(student, courseId)).isTrue();
        assertThat(published).singleElement().isInstanceOf(StudentEnrolled.class);
    }

    @Test
    void paymentOfAnAlreadyEnrolledStudentChangesNothing() {
        enrolled();
        published.clear();

        enrollPaid.execute(UUID.randomUUID(), student, courseId);

        assertThat(published).isEmpty();
    }

    @Test
    void aStudentWhoPaidIsNotAskedForTheClassCode() {
        priced = true;
        paid = true;

        enrollWith(student, courseId, "wrong");

        assertThat(enrollments.exists(student, courseId)).isTrue();
    }

    private UUID enrollWith(UUID studentId, UUID courseId, String code) {
        var presented = new java.util.concurrent.atomic.AtomicReference<UUID>();
        enroll.execute(new EnrollRequestData(studentId, courseId, code),
                result -> presented.set(result.enrollmentId()));
        return presented.get();
    }
}
