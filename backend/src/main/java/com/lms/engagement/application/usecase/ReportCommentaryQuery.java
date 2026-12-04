package com.lms.engagement.application.usecase;

import com.lms.engagement.domain.CourseReport;
import com.lms.shared.application.TextGenerator;
import com.lms.shared.kernel.DomainException;

import java.util.UUID;
import java.util.stream.Collectors;

/** Nhận xét số liệu của lớp. Chỉ gửi số tổng hợp, không gửi dòng nào của từng học viên. */
public class ReportCommentaryQuery {

    private static final String INSTRUCTIONS = "Bạn hỗ trợ giảng viên đọc số liệu lớp học. Viết nhận xét "
            + "bằng tiếng Việt, tối đa 150 chữ: tình hình chung và tối đa 3 việc nên làm. Chỉ dựa trên số "
            + "liệu được đưa; số liệu ít thì nói rõ là chưa đủ để kết luận.";

    private final CourseReportQuery reports;
    private final TextGenerator ai;

    public ReportCommentaryQuery(CourseReportQuery reports, TextGenerator ai) {
        this.reports = reports;
        this.ai = ai;
    }

    public String comment(UUID actorId, UUID courseId) {
        var report = reports.report(actorId, courseId);
        if (report.rows().isEmpty()) {
            throw new DomainException("no_students", "Khóa chưa có học viên để nhận xét");
        }
        return ai.generate(new TextGenerator.Request(actorId, INSTRUCTIONS, describe(report)));
    }

    private static String describe(CourseReport report) {
        var progress = report.rows().stream()
                .collect(Collectors.groupingBy(row -> Math.min(row.progressPercent() / 25, 3), Collectors.counting()));
        return "Số học viên: " + report.studentCount()
                + "\nSố đã hoàn thành: " + report.completedCount()
                + "\nTỉ lệ hoàn thành (%): " + report.completionRate()
                + "\nĐiểm trung bình (%): " + (report.averageScore() == null ? "chưa có" : report.averageScore())
                + "\nPhân bố điểm: " + report.scoreBands()
                + "\nPhân bố tiến độ (0: dưới 25%, 1: 25-49%, 2: 50-74%, 3: từ 75%): " + progress;
    }
}
