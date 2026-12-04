package com.lms.engagement;

import com.lms.engagement.infrastructure.report.PdfReportRenderer;
import com.lms.engagement.infrastructure.report.ExcelReportRenderer;
import com.lms.engagement.application.usecase.CourseReportQuery;
import com.lms.engagement.application.usecase.AuditUseCases;
import com.lms.engagement.application.usecase.OverviewQueries;
import com.lms.engagement.application.port.AuditLog;
import com.lms.course.contracts.CourseStatistics;
import com.lms.course.contracts.TaughtCourses;
import com.lms.identity.contracts.UserPermissions;
import com.lms.identity.contracts.UserStatistics;
import com.lms.learning.contracts.EnrollmentStatistics;
import com.lms.course.contracts.CourseSummaryQuery;
import com.lms.assessment.contracts.CourseScores;
import java.util.List;
import java.time.Clock;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Value;
import com.lms.learning.contracts.CourseParticipants;
import com.lms.identity.contracts.UserDirectory;
import com.lms.engagement.infrastructure.notification.InAppChannel;
import com.lms.engagement.infrastructure.notification.EmailChannel;
import com.lms.engagement.application.usecase.SendPendingEmailsUseCase;
import com.lms.engagement.application.usecase.NotifyUseCase;
import com.lms.engagement.application.usecase.DiscussionUseCases;
import com.lms.engagement.application.port.PostStore;
import com.lms.engagement.application.port.NotificationChannel;
import com.lms.engagement.application.port.EmailSender;
import com.lms.engagement.application.port.EmailOutbox;
import com.lms.course.contracts.CourseMembershipQuery;
import com.lms.engagement.application.port.CourseStatsStore;
import com.lms.engagement.application.usecase.GetCourseStatsUseCase;
import com.lms.engagement.application.usecase.ProjectEnrollmentUseCase;
import com.lms.engagement.application.usecase.ProjectLessonCompletionUseCase;
import com.lms.shared.application.IdempotentConsumer;
import com.lms.shared.application.UnitOfWork;
import com.lms.shared.application.TextGenerator;
import com.lms.engagement.application.usecase.ReportCommentaryQuery;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class EngagementConfig {

    @Bean
    ProjectEnrollmentUseCase projectEnrollmentUseCase(CourseStatsStore stats, IdempotentConsumer consumer,
                                                      UnitOfWork unitOfWork) {
        return new ProjectEnrollmentUseCase(stats, consumer, unitOfWork);
    }

    @Bean
    ProjectLessonCompletionUseCase projectLessonCompletionUseCase(
            CourseStatsStore stats, IdempotentConsumer consumer, UnitOfWork unitOfWork) {
        return new ProjectLessonCompletionUseCase(stats, consumer, unitOfWork);
    }

    @Bean
    GetCourseStatsUseCase getCourseStatsUseCase(CourseStatsStore stats, CourseMembershipQuery memberships) {
        return new GetCourseStatsUseCase(stats, memberships);
    }

    @Bean
    DiscussionUseCases discussionUseCases(PostStore posts, CourseMembershipQuery memberships,
                                          CourseParticipants participants, UserDirectory users, Clock clock,
                                          TaughtCourses courses) {
        return new DiscussionUseCases(posts, memberships, participants, users, clock, courses);
    }

    @Bean
    InAppChannel inAppChannel(JdbcTemplate jdbc) {
        return new InAppChannel(jdbc);
    }

    @Bean
    EmailChannel emailChannel(EmailOutbox outbox) {
        return new EmailChannel(outbox);
    }

    /** Kênh được bật và tắt bằng cấu hình, không phải sửa use case. */
    @Bean
    NotifyUseCase notifyUseCase(List<NotificationChannel> channels,
                                @Value("${lms.notifications.channels}") List<String> enabled,
                                UserDirectory users, IdempotentConsumer consumer, UnitOfWork unitOfWork,
                                Clock clock) {
        var active = channels.stream().filter(channel -> enabled.contains(channel.name())).toList();
        return new NotifyUseCase(active, users, consumer, unitOfWork, clock);
    }

    @Bean
    SendPendingEmailsUseCase sendPendingEmailsUseCase(EmailOutbox outbox, EmailSender sender,
                                                      UnitOfWork unitOfWork) {
        return new SendPendingEmailsUseCase(outbox, sender, unitOfWork);
    }

    @Bean
    AuditUseCases auditUseCases(AuditLog log, UserDirectory users, UserPermissions permissions,
                                IdempotentConsumer consumer, UnitOfWork unitOfWork) {
        return new AuditUseCases(log, users, permissions, consumer, unitOfWork);
    }

    @Bean
    OverviewQueries overviewQueries(UserPermissions permissions, TaughtCourses taught, CourseSummaryQuery courses,
                                    CourseParticipants participants, UserStatistics users,
                                    CourseStatistics courseNumbers, EnrollmentStatistics enrollments,
                                    Clock clock) {
        return new OverviewQueries(permissions, taught, courses, participants, users, courseNumbers,
                enrollments, clock);
    }

    @Bean
    ReportCommentaryQuery reportCommentaryQuery(CourseReportQuery reports, TextGenerator ai) {
        return new ReportCommentaryQuery(reports, ai);
    }

    @Bean
    CourseReportQuery courseReportQuery(CourseMembershipQuery memberships, CourseSummaryQuery courses,
                                        CourseParticipants participants, CourseScores scores,
                                        UserDirectory users, Clock clock) {
        return new CourseReportQuery(memberships, courses, participants, scores, users,
                List.of(new PdfReportRenderer(), new ExcelReportRenderer()), clock);
    }
}
