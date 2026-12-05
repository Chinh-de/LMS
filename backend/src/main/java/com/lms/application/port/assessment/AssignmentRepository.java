package com.lms.application.port.assessment;

import com.lms.domain.assessment.Assignment;
import com.lms.domain.assessment.Submission;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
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

    /** Hạn riêng đã gia hạn của bài tập, theo học viên. */
    Map<UUID, Instant> extensionsOf(UUID assignmentId);

    boolean hasSubmissions(UUID assignmentId);

    /** Xóa bài tập cùng các lần gia hạn của nó. */
    void delete(UUID assignmentId);

    /** Khóa dòng đến hết transaction: nộp lại và chấm cùng lúc phải xếp hàng. */
    Optional<Submission> findSubmissionForUpdate(UUID submissionId);

    Optional<Submission> findSubmissionForUpdate(UUID assignmentId, UUID studentId);

    PageResult<Submission> findSubmissions(UUID assignmentId, PageQuery page);

    List<Submission> findSubmissionsInCourse(UUID courseId);

    /** Ném ConflictException nếu vừa có bài nộp khác được tạo cùng lúc. */
    void addSubmission(Submission submission);

    void saveSubmission(Submission submission);

    /** File có nằm trong một bài nộp của học viên này không. */
    boolean isInOwnSubmission(UUID studentId, UUID assetId);

    /** Điểm hiện tại cao nhất trong các bài nộp; rỗng nếu chưa bài nào có điểm. */
    OptionalInt highestScore(UUID assignmentId);
}
