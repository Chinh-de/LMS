package com.lms.config;

import com.lms.application.usecase.engagement.ProjectEnrollment;
import com.lms.application.usecase.engagement.ProjectLessonCompletion;
import com.lms.application.usecase.engagement.GetCourseStats;
import com.lms.application.usecase.engagement.DiscussLessons;
import com.lms.application.usecase.engagement.Notify;
import com.lms.application.usecase.engagement.SendPendingEmails;
import com.lms.application.usecase.engagement.ManageAudit;
import com.lms.application.usecase.engagement.ViewOverviews;
import com.lms.application.usecase.engagement.CommentOnReport;
import com.lms.application.usecase.engagement.ViewCourseReport;
import com.lms.application.usecase.engagement.ReadNotifications;
import com.lms.application.usecase.engagement.NotificationInboxUseCases;
import com.lms.application.port.engagement.NotificationInbox;
import com.lms.infrastructure.report.engagement.PdfReportRenderer;
import com.lms.infrastructure.report.engagement.ExcelReportRenderer;
import com.lms.application.usecase.engagement.CourseReportQuery;
import com.lms.application.usecase.engagement.AuditUseCases;
import com.lms.application.usecase.engagement.OverviewQueries;
import com.lms.application.port.engagement.AuditLog;
import com.lms.application.api.course.CourseStatistics;
import com.lms.application.api.course.TaughtCourses;
import com.lms.application.api.identity.UserPermissions;
import com.lms.application.api.identity.UserStatistics;
import com.lms.application.api.learning.EnrollmentStatistics;
import com.lms.application.api.course.CourseSummaryQuery;
import com.lms.application.api.assessment.CourseScores;
import java.util.List;
import java.time.Clock;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Value;
import com.lms.application.api.learning.CourseParticipants;
import com.lms.application.api.identity.UserDirectory;
import com.lms.infrastructure.notification.engagement.InAppChannel;
import com.lms.infrastructure.notification.engagement.EmailChannel;
import com.lms.application.usecase.engagement.SendPendingEmailsUseCase;
import com.lms.application.usecase.engagement.NotifyUseCase;
import com.lms.application.usecase.engagement.DiscussionUseCases;
import com.lms.application.port.engagement.PostStore;
import com.lms.application.port.engagement.NotificationChannel;
import com.lms.application.port.engagement.EmailSender;
import com.lms.application.port.engagement.EmailOutbox;
import com.lms.application.api.course.CourseMembershipQuery;
import com.lms.application.port.engagement.CourseStatsStore;
import com.lms.application.usecase.engagement.GetCourseStatsUseCase;
import com.lms.application.usecase.engagement.ProjectEnrollmentUseCase;
import com.lms.application.usecase.engagement.ProjectLessonCompletionUseCase;
import com.lms.application.shared.IdempotentConsumer;
import com.lms.application.shared.UnitOfWork;
import com.lms.application.shared.TextGenerator;
import com.lms.application.usecase.engagement.ReportCommentaryQuery;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class EngagementConfig {

    @Bean
    ProjectEnrollment projectEnrollmentUseCase(CourseStatsStore stats, IdempotentConsumer consumer,
                                               UnitOfWork unitOfWork) {
        return new ProjectEnrollmentUseCase(stats, consumer, unitOfWork);
    }

    @Bean
    ProjectLessonCompletion projectLessonCompletionUseCase(
            CourseStatsStore stats, IdempotentConsumer consumer, UnitOfWork unitOfWork) {
        return new ProjectLessonCompletionUseCase(stats, consumer, unitOfWork);
    }

    @Bean
    GetCourseStats getCourseStatsUseCase(CourseStatsStore stats, CourseMembershipQuery memberships) {
        return new GetCourseStatsUseCase(stats, memberships);
    }

    @Bean
    DiscussLessons discussionUseCases(PostStore posts, CourseMembershipQuery memberships,
                                      CourseParticipants participants, UserDirectory users, Clock clock,
                                      TaughtCourses courses) {
        return new DiscussionUseCases(posts, memberships, participants, users, clock, courses);
    }

    @Bean
    ReadNotifications readNotifications(NotificationInbox inbox) {
        return new NotificationInboxUseCases(inbox);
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
    Notify notifyUseCase(List<NotificationChannel> channels,
                         @Value("${lms.notifications.channels}") List<String> enabled,
                         UserDirectory users, IdempotentConsumer consumer, UnitOfWork unitOfWork,
                         Clock clock) {
        var active = channels.stream().filter(channel -> enabled.contains(channel.name())).toList();
        return new NotifyUseCase(active, users, consumer, unitOfWork, clock);
    }

    @Bean
    SendPendingEmails sendPendingEmailsUseCase(EmailOutbox outbox, EmailSender sender,
                                               UnitOfWork unitOfWork) {
        return new SendPendingEmailsUseCase(outbox, sender, unitOfWork);
    }

    @Bean
    ManageAudit auditUseCases(AuditLog log, UserDirectory users, UserPermissions permissions,
                              IdempotentConsumer consumer, UnitOfWork unitOfWork) {
        return new AuditUseCases(log, users, permissions, consumer, unitOfWork);
    }

    @Bean
    ViewOverviews overviewQueries(UserPermissions permissions, TaughtCourses taught, CourseSummaryQuery courses,
                                  CourseParticipants participants, UserStatistics users,
                                  CourseStatistics courseNumbers, EnrollmentStatistics enrollments,
                                  Clock clock) {
        return new OverviewQueries(permissions, taught, courses, participants, users, courseNumbers,
                enrollments, clock);
    }

    @Bean
    CommentOnReport reportCommentaryQuery(ViewCourseReport reports, TextGenerator ai) {
        return new ReportCommentaryQuery(reports, ai);
    }

    @Bean
    ViewCourseReport courseReportQuery(CourseMembershipQuery memberships, CourseSummaryQuery courses,
                                       CourseParticipants participants, CourseScores scores,
                                       UserDirectory users, Clock clock) {
        return new CourseReportQuery(memberships, courses, participants, scores, users,
                List.of(new PdfReportRenderer(), new ExcelReportRenderer()), clock);
    }
}
