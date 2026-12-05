package com.lms.config;

import com.lms.application.query.learning.CourseParticipantsQuery;
import com.lms.application.query.learning.EnrolledStudents;
import com.lms.application.query.learning.EnrolledStudentQuizAccess;
import com.lms.application.usecase.learning.CompleteQuizLessonsUseCase;
import com.lms.application.usecase.learning.CompleteQuizLessons;
import com.lms.application.api.identity.UserDirectory;
import com.lms.application.api.identity.UserPermissions;
import com.lms.application.api.course.CourseMembershipQuery;
import com.lms.application.query.learning.CertificateQuery;
import com.lms.infrastructure.learning.PdfBoxCertificateRenderer;
import com.lms.application.api.course.CourseSummaryQuery;
import com.lms.application.api.assessment.QuizResults;
import com.lms.application.api.course.LessonContentQuery;
import com.lms.application.query.learning.LearningPageQuery;
import com.lms.application.query.learning.ViewLearning;
import com.lms.application.query.learning.MyEnrollmentsQuery;
import com.lms.application.port.learning.StudentEnrollmentsReader;
import com.lms.application.query.learning.ListMyEnrollments;
import com.lms.application.usecase.learning.RecordWatch;
import com.lms.application.usecase.learning.RecordWatchUseCase;
import com.lms.application.usecase.learning.RefreshCompletionsUseCase;
import com.lms.application.usecase.learning.RefreshCompletions;
import com.lms.infrastructure.learning.RetryingRecordWatch;
import com.lms.application.shared.IdempotentConsumer;
import com.lms.application.api.course.CourseAssetUsageQuery;
import com.lms.application.api.course.CourseEnrollmentPolicy;
import com.lms.application.api.course.CourseOutlineQuery;
import com.lms.application.port.learning.EnrollmentRepository;
import com.lms.application.query.learning.EnrolledStudentAudience;
import com.lms.application.usecase.learning.CompleteLesson;
import com.lms.application.usecase.learning.CompleteLessonUseCase;
import com.lms.application.usecase.learning.Enroll;
import com.lms.application.usecase.learning.EnrollUseCase;
import com.lms.application.usecase.learning.WithdrawUseCase;
import com.lms.application.usecase.learning.Withdraw;
import com.lms.infrastructure.learning.RetryingCompleteLesson;
import com.lms.application.shared.EventPublisher;
import com.lms.application.shared.UnitOfWork;
import com.lms.application.shared.TextGenerator;
import com.lms.application.query.learning.LessonSummaryQuery;
import com.lms.application.query.learning.SummarizeLesson;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.lms.application.usecase.learning.EnrollPaidStudentUseCase;
import com.lms.application.usecase.learning.EnrollPaidStudent;
import com.lms.application.api.payment.CoursePurchases;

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
                                          LessonContentQuery contents, QuizResults quizResults,
                                          CourseAssetUsageQuery usage,
                                          IdempotentConsumer consumer,
                                          UnitOfWork unitOfWork,
                                          EventPublisher publisher, Clock clock) {
        return new RefreshCompletionsUseCase(enrollments, outlines, contents, quizResults, usage, consumer,
                unitOfWork, publisher, clock);
    }

    @Bean
    ListMyEnrollments listMyEnrollments(StudentEnrollmentsReader enrollments) {
        return new MyEnrollmentsQuery(enrollments);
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
    CertificateQuery certificates(EnrollmentRepository enrollments, CourseSummaryQuery courses,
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
