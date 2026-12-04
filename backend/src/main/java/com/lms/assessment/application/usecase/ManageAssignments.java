package com.lms.assessment.application.usecase;

import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Bài tập tự luận: giảng viên giao và gia hạn, học viên nộp, giảng viên và trợ giảng chấm. */
public interface ManageAssignments {

    record Draft(String title, String instructions, int maxScore, Instant dueAt) {}

    record Item(UUID id, UUID courseId, String title, String instructions, int maxScore, Instant dueAt) {}

    record File(UUID assetId, String name) {

        // Giữ quy tắc của domain ngay lúc đọc request
        public File {
            new com.lms.assessment.domain.SubmittedFile(assetId, name);
        }
    }

    /** {@code score} null nghĩa là sau thay đổi này bài chưa có điểm. */
    record GradeEntry(Integer score, String comment, UUID graderId, Instant at, boolean undo) {}

    /** Những gì học viên thấy về bài của mình: không có lịch sử chấm. */
    record MySubmission(Instant dueAt, String text, List<File> files, Instant submittedAt,
                        Integer score, String comment) {}

    record SubmissionDetail(UUID id, UUID studentId, String studentName, String text,
                            List<File> files, Instant submittedAt, Integer score,
                            List<GradeEntry> history) {}

    UUID create(UUID actorId, UUID courseId, Draft draft);

    void update(UUID actorId, UUID assignmentId, Draft draft);

    List<Item> list(UUID actorId, UUID courseId);

    void extend(UUID actorId, UUID assignmentId, UUID studentId, Instant dueAt);

    void submit(UUID studentId, UUID assignmentId, String text, List<File> files);

    MySubmission mine(UUID studentId, UUID assignmentId);

    PageResult<SubmissionDetail> submissions(UUID actorId, UUID assignmentId, PageQuery page);

    SubmissionDetail submission(UUID actorId, UUID submissionId);

    void grade(UUID actorId, UUID submissionId, int score, String comment);

    void undoGrade(UUID actorId, UUID submissionId);
}
