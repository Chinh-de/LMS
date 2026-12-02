package com.lms.assessment.application.port;

import java.util.Collection;
import com.lms.assessment.domain.Assignment;
import com.lms.assessment.domain.Submission;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Bài tập, gia hạn và bài nộp. */
public interface AssignmentRepository {

    Optional<Assignment> findById(UUID id);

    List<Assignment> findByCourse(UUID courseId);

    /** Thêm mới hoặc ghi đè. */
    void save(Assignment assignment);

    /** Đánh dấu đã nhắc và trả về các bài có hạn chung trong khoảng (now, until] chưa được nhắc. */
    List<Assignment> claimDueForReminder(Instant now, Instant until);

    /** Học viên đã nộp hoặc được gia hạn. */
    Set<UUID> settledStudents(UUID assignmentId);

    Optional<Instant> extensionFor(UUID assignmentId, UUID studentId);

    void extend(UUID assignmentId, UUID studentId, Instant dueAt);

    /** Khóa dòng đến hết transaction: nộp lại và chấm cùng lúc phải xếp hàng. */
    Optional<Submission> findSubmissionForUpdate(UUID submissionId);

    Optional<Submission> findSubmissionForUpdate(UUID assignmentId, UUID studentId);

    PageResult<Submission> findSubmissions(UUID assignmentId, PageQuery page);

    List<Submission> findSubmissionsInCourse(UUID courseId);

    /** Bài nộp của nhiều khóa, cũ nhất trước. {@code assignmentId} hay {@code graded} null nghĩa là không lọc. */
    PageResult<Submission> findAcrossCourses(Collection<UUID> courseIds, UUID assignmentId, Boolean graded,
                                             PageQuery page);

    /** Ném ConflictException nếu vừa có bài nộp khác được tạo cùng lúc. */
    void addSubmission(Submission submission);

    void saveSubmission(Submission submission);

    /** File có nằm trong một bài nộp của học viên này không. */
    boolean isInOwnSubmission(UUID studentId, UUID assetId);
}
