package com.lms.engagement.application.usecase;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Xem và xuất báo cáo của một khóa. */
public interface ViewCourseReport {

    record Report(String courseTitle, Instant generatedAt, int studentCount, int completedCount,
                  int completionRate, Integer averageScore, List<Band> scoreBands, List<Row> rows) {}

    /** {@code averageScore} null: chưa có điểm nào. */
    record Row(String studentName, String email, int progressPercent, boolean completed, Integer averageScore) {}

    record Band(String label, int students) {}

    record Export(String fileName, String contentType, byte[] content) {}

    Report report(UUID actorId, UUID courseId);

    Export export(UUID actorId, UUID courseId, String format);
}
