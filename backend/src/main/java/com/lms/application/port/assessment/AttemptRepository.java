package com.lms.application.port.assessment;

import com.lms.domain.assessment.Attempt;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AttemptRepository {

    /** Khóa dòng đến hết transaction: lưu, nộp và tự nộp cùng một lượt phải xếp hàng. */
    Optional<Attempt> findForUpdate(UUID id);

    /** Các lượt của một học viên, theo thứ tự lượt. */
    List<Attempt> findByStudent(UUID studentId, UUID quizId, UUID courseId);

    /** Ném ConflictException nếu học viên vừa có một lượt khác được tạo cùng lúc. */
    void add(Attempt attempt);

    void save(Attempt attempt);

    /** Lượt đã nộp của một học viên ở mọi khóa, mới nộp đứng trước. */
    PageResult<Attempt> findSubmittedByStudent(UUID studentId, PageQuery page);

    /** Lượt đã nộp của mọi học viên trong khóa, theo thứ tự lượt. */
    List<Attempt> findSubmittedInCourse(UUID courseId);

    boolean existsForQuiz(UUID quizId);

    /** Lượt chưa nộp có deadline trước {@code cutoff}. */
    List<UUID> findOpenWithDeadlineBefore(Instant cutoff, int limit);
}
