package com.lms.learning.infrastructure.persistence;

import com.lms.learning.domain.enrollment.Enrollment;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "enrollments", schema = "learning")
class EnrollmentJpaEntity {

    @Id
    private UUID id;
    @Column(name = "student_id")
    private UUID studentId;
    @Column(name = "course_id")
    private UUID courseId;
    @Column(name = "last_activity_at")
    private Instant lastActivityAt;
    @Version
    private Long version;
    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "enrolled_at")
    private Instant enrolledAt;
    @Column(name = "withdrawn_at")
    private Instant withdrawnAt;

    @ElementCollection
    @CollectionTable(name = "watch_progress", schema = "learning",
            joinColumns = @JoinColumn(name = "enrollment_id"))
    private Set<WatchEmbeddable> watches = new HashSet<>();

    @ElementCollection
    @CollectionTable(name = "completed_lessons", schema = "learning",
            joinColumns = @JoinColumn(name = "enrollment_id"))
    @Column(name = "lesson_id")
    private Set<UUID> completedLessons = new HashSet<>();

    protected EnrollmentJpaEntity() {
    }

    static EnrollmentJpaEntity from(Enrollment enrollment) {
        var entity = new EnrollmentJpaEntity();
        entity.id = enrollment.id();
        entity.studentId = enrollment.studentId();
        entity.courseId = enrollment.courseId();
        entity.lastActivityAt = enrollment.lastActivityAt();
        entity.version = enrollment.version();
        entity.completedLessons.addAll(enrollment.completedLessons());
        entity.completedAt = enrollment.completedAt().orElse(null);
        entity.withdrawnAt = enrollment.withdrawnAt().orElse(null);
        entity.enrolledAt = enrollment.enrolledAt();
        enrollment.watches().forEach(watch -> entity.watches.add(WatchEmbeddable.from(watch)));
        return entity;
    }

    boolean active() {
        return withdrawnAt == null;
    }

    Enrollment toDomain() {
        return Enrollment.restore(id, studentId, courseId, completedLessons,
                watches.stream().map(WatchEmbeddable::toDomain).toList(),
                lastActivityAt, completedAt, withdrawnAt, enrolledAt, version);
    }
}
