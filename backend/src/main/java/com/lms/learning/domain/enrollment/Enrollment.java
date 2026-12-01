package com.lms.learning.domain.enrollment;

import com.lms.shared.kernel.AggregateRoot;

import java.time.Clock;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Aggregate root của việc học một khóa. Vòng đời theo State pattern làm ở plan M3. */
public class Enrollment extends AggregateRoot {

    private final UUID id;
    private final UUID studentId;
    private final UUID courseId;
    private final Set<UUID> completedLessons;
    private final Long version;
    private Instant lastActivityAt;

    private Enrollment(UUID id, UUID studentId, UUID courseId, Set<UUID> completedLessons,
                       Instant lastActivityAt, Long version) {
        this.id = id;
        this.studentId = studentId;
        this.courseId = courseId;
        this.completedLessons = new HashSet<>(completedLessons);
        this.lastActivityAt = lastActivityAt;
        this.version = version;
    }

    public static Enrollment enroll(UUID id, UUID studentId, UUID courseId, Clock clock) {
        var now = clock.instant();
        var enrollment = new Enrollment(id, studentId, courseId, Set.of(), now, null);
        enrollment.registerEvent(new EnrolledInCourse(now));
        return enrollment;
    }

    public static Enrollment restore(UUID id, UUID studentId, UUID courseId, Set<UUID> completedLessons,
                                     Instant lastActivityAt, Long version) {
        return new Enrollment(id, studentId, courseId, completedLessons, lastActivityAt, version);
    }

    /** Idempotent: hoàn thành lại một bài không đổi trạng thái và không phát event. */
    public void completeLesson(UUID lessonId, Set<UUID> courseLessons, Clock clock) {
        if (!completedLessons.add(lessonId)) {
            return;
        }
        // Đổi root để phiên bản luôn tăng khi tập bài hoàn thành thay đổi
        lastActivityAt = clock.instant();
        registerEvent(new LessonCompletedInEnrollment(lessonId, progressPercent(courseLessons), lastActivityAt));
    }

    /** Chỉ tính bài còn trong khóa, để bài đã xóa không làm phồng tiến độ. */
    public int progressPercent(Set<UUID> courseLessons) {
        if (courseLessons.isEmpty()) {
            return 0;
        }
        var done = completedLessons.stream().filter(courseLessons::contains).count();
        return (int) (done * 100 / courseLessons.size());
    }

    public boolean belongsTo(UUID userId) {
        return studentId.equals(userId);
    }

    public UUID id() {
        return id;
    }

    public UUID studentId() {
        return studentId;
    }

    public UUID courseId() {
        return courseId;
    }

    public Set<UUID> completedLessons() {
        return Set.copyOf(completedLessons);
    }

    public Instant lastActivityAt() {
        return lastActivityAt;
    }

    public Long version() {
        return version;
    }
}
