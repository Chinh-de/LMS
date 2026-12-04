package com.lms.application.port.assessment;

import com.lms.domain.assessment.Submission;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;

import java.util.UUID;

/** Bài nộp kèm bài tập và tên học viên, trong các khóa mà một người giảng dạy hoặc trợ giảng. */
public interface GradingInboxReader {

    /** {@code studentName} rỗng nếu tài khoản không còn. */
    record Row(Submission submission, UUID courseId, String assignmentTitle, int maxScore, String studentName) {}

    /**
     * Cũ nhất trước. {@code courseId}, {@code assignmentId} hay {@code graded} null nghĩa là không lọc;
     * khóa mà {@code staffId} không dạy thì không có trong kết quả.
     */
    PageResult<Row> findForStaff(UUID staffId, UUID courseId, UUID assignmentId, Boolean graded, PageQuery page);
}
