package com.lms.application.query.assessment;

import com.lms.application.usecase.assessment.ManageAssignments.File;
import com.lms.application.usecase.assessment.ManageAssignments.GradeEntry;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Bài nộp cần chấm của mọi khóa mà người này giảng dạy hoặc trợ giảng. */
public interface ViewGradingInbox {

    record Item(UUID id, UUID courseId, UUID assignmentId, String assignmentTitle, int maxScore,
                UUID studentId, String studentName, String text, List<File> files,
                Instant submittedAt, Integer score, List<GradeEntry> history) {}

    PageResult<Item> execute(UUID actorId, UUID courseId, UUID assignmentId, Boolean graded, PageQuery page);
}
