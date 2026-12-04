package com.lms.learning;

import com.lms.learning.application.query.CourseParticipantsQuery;
import com.lms.learning.application.query.EnrolledStudents;
import com.lms.learning.application.query.EnrolledStudentQuizAccess;
import com.lms.learning.application.usecase.CompleteQuizLessonsUseCase;
import com.lms.learning.application.usecase.CompleteQuizLessons;
import com.lms.identity.contracts.UserDirectory;
import com.lms.identity.contracts.UserPermissions;
import com.lms.course.contracts.CourseMembershipQuery;
import com.lms.learning.application.query.CertificateQuery;
import com.lms.learning.application.query.DownloadCertificate;
import com.lms.learning.infrastructure.PdfBoxCertificateRenderer;
import com.lms.course.contracts.CourseSummaryQuery;
import com.lms.course.contracts.LessonContentQuery;
import com.lms.learning.application.query.LearningPageQuery;
import com.lms.learning.application.query.ViewLearning;
import com.lms.learning.application.query.MyEnrollmentsQuery;
import com.lms.learning.application.query.ListMyEnrollments;
import com.lms.learning.application.usecase.RecordWatch;
import com.lms.learning.application.usecase.RecordWatchUseCase;
import com.lms.learning.application.usecase.RefreshCompletionsUseCase;
import com.lms.learning.application.usecase.RefreshCompletions;
import com.lms.learning.infrastructure.RetryingRecordWatch;
import com.lms.shared.application.IdempotentConsumer;
import com.lms.course.contracts.CourseAssetUsageQuery;
import com.lms.course.contracts.CourseEnrollmentPolicy;
import com.lms.course.contracts.CourseOutlineQuery;
import com.lms.learning.application.port.EnrollmentRepository;
import com.lms.learning.application.query.EnrolledStudentAudience;
import com.lms.learning.application.usecase.CompleteLesson;
import com.lms.learning.application.usecase.CompleteLessonUseCase;
import com.lms.learning.application.usecase.Enroll;
import com.lms.learning.application.usecase.EnrollUseCase;
import com.lms.learning.application.usecase.WithdrawUseCase;
import com.lms.learning.application.usecase.Withdraw;
import com.lms.learning.infrastructure.RetryingCompleteLesson;
import com.lms.shared.application.EventPublisher;
import com.lms.shared.application.UnitOfWork;
import com.lms.shared.application.TextGenerator;
import com.lms.learning.application.query.LessonSummaryQuery;
import com.lms.learning.application.query.SummarizeLesson;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.lms.learning.application.usecase.EnrollPaidStudentUseCase;
import com.lms.learning.application.usecase.EnrollPaidStudent;
import com.lms.payment.contracts.CoursePurchases;

import java.time.Clock;

@Configuration(proxyBeanMethods = false)
class LearningConfig {

    @Bean
    Enroll enroll(EnrollmentRepository enrollments, CourseOutlineQuery outlines,
                                CourseEnrollmentPolicy policy, UnitOfWork unitOfWork,
                                EventPublisher publisher, Clock clock, UserPermissions permissions,
                                CourseMembershipQuery memberships, CoursePurchases purchases) {
        return new EnrollUseCase(enrollments, outlines, policy, unitOfWork, publisher, clock,
                permissions, memberships, purchases);
    }

    @Bean
    EnrollPaidStudent enrollPaidStudent(EnrollmentRepository enrollments, IdempotentConsumer consumer,
                                        UnitOfWork unitOfWork, EventPublisher publisher,
                                        Clock clock) {
        return new EnrollPaidStudentUseCase(enrollments, consumer, unitOfWork, publisher, clock);
    }

    @Bean
    Withdraw withdraw(EnrollmentRepository enrollments, UnitOfWork unitOfWork, Clock clock) {
        return new WithdrawUseCase(enrollments, unitOfWork, clock);
    }

    @Bean
    EnrolledStudentAudience enrolledStudentAudience(EnrollmentRepository enrollments,
                                                    CourseAssetUsageQuery usage,
                                                    CourseOutlineQuery outlines, Clock clock) {
        return new EnrolledStudentAudience(enrollments, usage, outlines, clock);
    }

    @Bean
    CompleteLesson completeLesson(EnrollmentRepository enrollments, CourseOutlineQuery outlines,
                                  UnitOfWork unitOfWork, EventPublisher publisher, Clock clock) {
        return new RetryingCompleteLesson(
                new CompleteLessonUseCase(enrollments, outlines, unitOfWork, publisher, clock));
    }

    @Bean
    RecordWatch recordWatch(EnrollmentRepository enrollments, CourseOutlineQuery outlines,
                            UnitOfWork unitOfWork, EventPublisher publisher, Clock clock) {
        return new RetryingRecordWatch(
                new RecordWatchUseCase(enrollments, outlines, unitOfWork, publisher, clock));
    }

    @Bean
    RefreshCompletions refreshCompletions(EnrollmentRepository enrollments,
                                          CourseOutlineQuery outlines,
                                          IdempotentConsumer consumer,
                                          UnitOfWork unitOfWork,
                                          EventPublisher publisher, Clock clock) {
        return new RefreshCompletionsUseCase(enrollments, outlines, consumer, unitOfWork,
                publisher, clock);
    }

    @Bean
    ListMyEnrollments listMyEnrollments(EnrollmentRepository enrollments, CourseSummaryQuery courses,
                                        CourseOutlineQuery outlines) {
        return new MyEnrollmentsQuery(enrollments, courses, outlines);
    }

    @Bean
    ViewLearning viewLearning(EnrollmentRepository enrollments, CourseOutlineQuery outlines,
                              CourseSummaryQuery courses, LessonContentQuery contents,
                              Clock clock) {
        return new LearningPageQuery(enrollments, outlines, courses, contents, clock);
    }

    @Bean
    SummarizeLesson summarizeLesson(ViewLearning learning, TextGenerator ai) {
        return new LessonSummaryQuery(learning, ai);
    }

    @Bean
    DownloadCertificate downloadCertificate(EnrollmentRepository enrollments, CourseSummaryQuery courses,
                                            UserDirectory users) {
        return new CertificateQuery(enrollments, courses, users, new PdfBoxCertificateRenderer());
    }

    @Bean
    CompleteQuizLessons completeQuizLessons(EnrollmentRepository enrollments,
                                            CourseOutlineQuery outlines,
                                            LessonContentQuery contents,
                                            IdempotentConsumer consumer,
                                            UnitOfWork unitOfWork,
                                            EventPublisher publisher, Clock clock) {
        return new CompleteQuizLessonsUseCase(enrollments, outlines, contents, consumer, unitOfWork,
                publisher, clock);
    }

    @Bean
    EnrolledStudentQuizAccess enrolledStudentQuizAccess(EnrollmentRepository enrollments,
                                                        CourseOutlineQuery outlines,
                                                        LessonContentQuery contents, Clock clock) {
        return new EnrolledStudentQuizAccess(enrollments, outlines, contents, clock);
    }

    @Bean
    EnrolledStudents enrolledStudents(EnrollmentRepository enrollments, CourseOutlineQuery outlines) {
        return new EnrolledStudents(enrollments, outlines);
    }

    @Bean
    CourseParticipantsQuery courseParticipantsQuery(EnrollmentRepository enrollments,
                                                    CourseOutlineQuery outlines, Clock clock) {
        return new CourseParticipantsQuery(enrollments, outlines, clock);
    }
}
