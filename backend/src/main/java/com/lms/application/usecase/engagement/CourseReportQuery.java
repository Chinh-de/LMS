package com.lms.application.usecase.engagement;

import com.lms.application.api.assessment.CourseScores;
import com.lms.application.api.course.CourseMembershipQuery;
import com.lms.application.api.course.CourseRole;
import com.lms.application.api.course.CourseSummaryQuery;
import com.lms.application.port.engagement.ReportRenderer;
import com.lms.domain.engagement.CourseReport;
import com.lms.application.api.identity.UserDirectory;
import com.lms.application.api.identity.UserSummary;
import com.lms.application.api.learning.CourseParticipants;
import com.lms.kernel.DomainException;
import com.lms.kernel.ForbiddenException;
import com.lms.kernel.NotFoundException;

import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Báo cáo cho giảng viên, dựng khi được hỏi từ dữ liệu hiện tại của các module. */
public class CourseReportQuery implements ViewCourseReport {

    private final CourseMembershipQuery memberships;
    private final CourseSummaryQuery courses;
    private final CourseParticipants participants;
    private final CourseScores scores;
    private final UserDirectory users;
    private final List<ReportRenderer> renderers;
    private final Clock clock;

    public CourseReportQuery(CourseMembershipQuery memberships, CourseSummaryQuery courses,
                             CourseParticipants participants, CourseScores scores, UserDirectory users,
                             List<ReportRenderer> renderers, Clock clock) {
        this.memberships = memberships;
        this.courses = courses;
        this.participants = participants;
        this.scores = scores;
        this.users = users;
        this.renderers = List.copyOf(renderers);
        this.clock = clock;
    }

    @Override
    public Report report(UUID actorId, UUID courseId) {
        var report = build(actorId, courseId);
        return new Report(report.courseTitle(), report.generatedAt(), report.studentCount(),
                report.completedCount(), report.completionRate(), report.averageScore(),
                report.scoreBands().stream().map(b -> new Band(b.label(), b.students())).toList(),
                report.rows().stream()
                        .map(r -> new Row(r.studentName(), r.email(), r.progressPercent(), r.completed(),
                                r.averageScore()))
                        .toList());
    }

    private CourseReport build(UUID actorId, UUID courseId) {
        if (memberships.roleOf(actorId, courseId).filter(CourseRole.INSTRUCTOR::equals).isEmpty()) {
            throw new ForbiddenException("not_instructor", "Chỉ giảng viên của khóa được xem");
        }
        var title = courses.summaries(List.of(courseId)).stream().findFirst()
                .orElseThrow(() -> new NotFoundException("course_not_found", "Không tìm thấy khóa học"))
                .title();
        var progress = participants.progress(courseId);
        var people = users.findByIds(progress.stream().map(p -> p.studentId()).toList()).stream()
                .collect(Collectors.toMap(UserSummary::id, Function.identity()));
        var averages = scores.averagePercentByStudent(courseId);
        var rows = progress.stream()
                .filter(p -> people.containsKey(p.studentId()))
                .map(p -> new CourseReport.Row(people.get(p.studentId()).displayName(),
                        people.get(p.studentId()).email(), p.progressPercent(), p.completed(),
                        averages.get(p.studentId())))
                .sorted(Comparator.comparing(CourseReport.Row::studentName)
                        .thenComparing(CourseReport.Row::email))
                .toList();
        return CourseReport.of(title, clock.instant(), rows);
    }

    @Override
    public Export export(UUID actorId, UUID courseId, String format) {
        var renderer = renderers.stream().filter(r -> r.format().equals(format)).findFirst()
                .orElseThrow(() -> new DomainException("unsupported_format",
                        "Chỉ xuất được pdf hoặc xlsx"));
        return new Export("bao-cao." + renderer.format(), renderer.contentType(),
                renderer.render(build(actorId, courseId)));
    }
}
