package com.lms.assessment.application.query;

import com.lms.assessment.application.usecase.ManageAssignments.File;
import com.lms.assessment.application.usecase.ManageAssignments.GradeEntry;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;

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
