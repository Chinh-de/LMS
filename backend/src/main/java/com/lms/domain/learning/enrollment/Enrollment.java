package com.lms.domain.learning.enrollment;

import com.lms.kernel.AggregateRoot;
import com.lms.kernel.DomainException;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Aggregate root của việc học một khóa. */
public class Enrollment extends AggregateRoot {

    /** Tỉ lệ video phải xem để bài được tính là hoàn thành. */
    private static final int REQUIRED_WATCH_PERCENT = 80;
    private static final int MAX_DURATION_SECONDS = 24 * 60 * 60;

    private final UUID id;
    private final UUID studentId;
    private final UUID courseId;
    private final Set<UUID> completedLessons;
    private final Map<UUID, LessonWatch> watches = new HashMap<>();
    private final Long version;
    private Instant lastActivityAt;
    private Instant completedAt;
    private Instant withdrawnAt;
    private Instant enrolledAt;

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
        enrollment.enrolledAt = now;
        enrollment.registerEvent(new EnrolledInCourse(now));
        return enrollment;
    }

    public static Enrollment restore(UUID id, UUID studentId, UUID courseId, Set<UUID> completedLessons,
                                     Collection<LessonWatch> watches, Instant lastActivityAt,
                                     Instant completedAt, Instant withdrawnAt, Instant enrolledAt,
                                     Long version) {
        var enrollment = new Enrollment(id, studentId, courseId, completedLessons, lastActivityAt, version);
        watches.forEach(watch -> enrollment.watches.put(watch.lessonId(), watch));
        enrollment.completedAt = completedAt;
        enrollment.withdrawnAt = withdrawnAt;
        enrollment.enrolledAt = enrolledAt;
        return enrollment;
    }

    /** Rời khóa. Khóa đã học xong thì giữ lại để chứng chỉ luôn tải được. */
    public void withdraw(Clock clock) {
        if (completedAt != null) {
            throw new DomainException("course_completed", "Bạn đã học xong khóa này nên không cần hủy đăng ký");
        }
        withdrawnAt = clock.instant();
    }

    /** Đăng ký lại sau khi rời khóa; tiến độ cũ còn nguyên. */
    public void rejoin(Clock clock) {
        withdrawnAt = null;
        lastActivityAt = clock.instant();
    }

    public Instant enrolledAt() {
        return enrolledAt;
    }

    public Optional<Instant> withdrawnAt() {
        return Optional.ofNullable(withdrawnAt);
    }

    /**
     * Lý do bài đang khóa, rỗng nếu học được. Bài đã hoàn thành luôn mở; người đã học xong khóa
     * chỉ còn bị chặn bởi ngày mở. Điều kiện "xem đủ video" nằm trong việc hoàn thành bài trước.
     */
    public Optional<LockReason> lockOf(UUID lessonId, List<LessonStep> path, Instant now) {
        for (int index = 0; index < path.size(); index++) {
            var step = path.get(index);
            if (!step.lessonId().equals(lessonId)) {
                continue;
            }
            if (completedLessons.contains(lessonId)) {
                return Optional.empty();
            }
            if (step.availableFrom() != null && step.availableFrom().isAfter(now)) {
                return Optional.of(LockReason.NOT_YET_OPEN);
            }
            if (completedAt == null && index > 0
                    && !completedLessons.contains(path.get(index - 1).lessonId())) {
                return Optional.of(LockReason.PREVIOUS_NOT_COMPLETED);
            }
            return Optional.empty();
        }
        throw new DomainException("lesson_not_in_course", "Bài học không thuộc khóa này");
    }

    /** Idempotent: hoàn thành lại một bài không đổi trạng thái và không phát event. */
    public void completeLesson(UUID lessonId, Set<UUID> courseLessons, Clock clock) {
        if (!completedLessons.add(lessonId)) {
            return;
        }
        // Đổi root để phiên bản luôn tăng khi tập bài hoàn thành thay đổi
        lastActivityAt = clock.instant();
        var done = completedLessons.containsAll(courseLessons) ? 100 : progressPercent(courseLessons);
        registerEvent(new LessonCompletedInEnrollment(lessonId, done, lastActivityAt));
        refreshCompletion(courseLessons, clock);
    }

    /**
     * Ghi nhận các đoạn vừa xem và hoàn thành bài khi đủ tỉ lệ. Dữ liệu do trình duyệt gửi nên
     * không chống được gian lận tuyệt đối; độ dài chỉ được tăng để báo cáo ngắn hơn không làm đầy tỉ lệ.
     */
    public void recordWatch(UUID lessonId, int durationSeconds, int positionSeconds,
                            List<WatchedSegments.Segment> segments, Set<UUID> courseLessons, Clock clock) {
        if (durationSeconds <= 0 || durationSeconds > MAX_DURATION_SECONDS) {
            throw new DomainException("invalid_duration", "Độ dài video không hợp lệ");
        }
        var previous = watches.get(lessonId);
        int duration = previous == null ? durationSeconds
                : Math.max(durationSeconds, previous.durationSeconds());
        if (positionSeconds < 0 || positionSeconds > duration
                || segments.stream().anyMatch(s -> s.to() > duration)) {
            throw new DomainException("invalid_segment", "Đoạn đã xem vượt quá độ dài video");
        }
        var watched = previous == null ? WatchedSegments.NONE : previous.watched();
        var updated = new LessonWatch(lessonId, watched.plus(segments), duration, positionSeconds);
        watches.put(lessonId, updated);
        lastActivityAt = clock.instant();
        if (updated.watchedPercent() >= REQUIRED_WATCH_PERCENT) {
            completeLesson(lessonId, courseLessons, clock);
        }
    }

    /** Đánh dấu học xong khóa. Trả về true đúng một lần, khi vừa chuyển sang trạng thái đó. */
    public boolean refreshCompletion(Set<UUID> courseLessons, Clock clock) {
        if (completedAt != null || courseLessons.isEmpty() || !completedLessons.containsAll(courseLessons)) {
            return false;
        }
        completedAt = clock.instant();
        registerEvent(new CourseCompletedInEnrollment(completedAt));
        return true;
    }

    /** Chỉ tính bài còn trong khóa. Đã học xong thì giữ 100% dù giảng viên thêm bài. */
    public int progressPercent(Set<UUID> courseLessons) {
        var done = completedLessons.stream().filter(courseLessons::contains).count();
        return progressPercent(completedAt != null, done, courseLessons.size());
    }

    /** Như trên, khi đã đếm sẵn số bài còn trong khóa và số bài trong đó đã học xong. */
    public static int progressPercent(boolean courseCompleted, long doneLessons, long courseLessons) {
        if (courseCompleted) {
            return 100;
        }
        if (courseLessons == 0) {
            return 0;
        }
        return (int) (doneLessons * 100 / courseLessons);
    }

    public boolean belongsTo(UUID userId) {
        return studentId.equals(userId);
    }

    public boolean hasCompleted(UUID lessonId) {
        return completedLessons.contains(lessonId);
    }

    public Optional<LessonWatch> watch(UUID lessonId) {
        return Optional.ofNullable(watches.get(lessonId));
    }

    public List<LessonWatch> watches() {
        return List.copyOf(watches.values());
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

    public Optional<Instant> completedAt() {
        return Optional.ofNullable(completedAt);
    }

    public Long version() {
        return version;
    }
}
