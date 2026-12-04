package com.lms.assessment.application.query;

import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;

import java.time.Instant;
import java.util.UUID;

/** Điểm các lượt đã nộp của chính người hỏi. Không kèm đề hay đáp án vì câu hỏi còn dùng lại. */
public interface ViewAttemptHistory {

    record Item(UUID attemptId, UUID courseId, String courseTitle, String quizTitle, int number,
                Instant submittedAt, int scorePercent, boolean passed) {}

    PageResult<Item> execute(UUID studentId, PageQuery page);
}
