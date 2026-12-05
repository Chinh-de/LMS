package com.lms.config;

import com.lms.application.usecase.assessment.ManageQuestionBank;
import com.lms.application.usecase.assessment.ManageQuizzes;
import com.lms.application.usecase.assessment.TakeQuiz;
import com.lms.application.query.assessment.ViewAttemptHistory;
import com.lms.application.usecase.assessment.DraftQuestions;
import com.lms.application.usecase.assessment.RemindDueAssignments;
import com.lms.application.query.assessment.ViewGradingInbox;
import com.lms.application.usecase.assessment.GiveAttemptFeedback;
import com.lms.application.usecase.assessment.ManageAssignments;
import com.lms.application.query.assessment.GradingInboxQuery;
import com.lms.application.port.assessment.GradingInboxReader;
import com.lms.application.api.course.TaughtCourses;
import com.lms.application.api.identity.UserDirectory;
import com.lms.application.query.assessment.CourseScoresQuery;
import com.lms.application.query.assessment.QuizResultsQuery;
import com.lms.application.api.media.DocumentTextQuery;
import com.lms.application.api.media.MediaAssetQuery;
import com.lms.application.api.assessment.CourseStudents;
import com.lms.application.usecase.assessment.AssignmentUseCases;
import com.lms.application.usecase.assessment.RemindDueAssignmentsUseCase;
import com.lms.application.query.assessment.SubmissionFileAudience;
import com.lms.application.port.assessment.AssignmentRepository;
import com.lms.application.port.assessment.AttemptRepository;
import com.lms.application.port.assessment.QuestionRepository;
import com.lms.application.port.assessment.QuizRepository;
import com.lms.application.query.assessment.QuizCatalogQuery;
import com.lms.application.query.assessment.AttemptHistoryQuery;
import com.lms.application.api.course.CourseSummaryQuery;
import com.lms.application.usecase.assessment.AttemptUseCases;
import com.lms.application.usecase.assessment.QuestionBankUseCases;
import com.lms.application.usecase.assessment.QuizAuthoringUseCases;
import com.lms.application.api.assessment.QuizAccessPolicy;
import com.lms.application.api.course.CourseMembershipQuery;
import com.lms.application.api.course.QuizUsageQuery;
import com.lms.application.shared.EventPublisher;
import com.lms.application.shared.UnitOfWork;
import com.lms.application.shared.TextGenerator;
import com.lms.application.usecase.assessment.DraftQuestionsUseCase;
import com.lms.application.usecase.assessment.AttemptFeedbackUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration(proxyBeanMethods = false)
class AssessmentConfig {

    @Bean
    ManageQuestionBank questionBankUseCases(QuestionRepository questions,
                                            CourseMembershipQuery memberships) {
        return new QuestionBankUseCases(questions, memberships);
    }

    @Bean
    ManageQuizzes quizAuthoringUseCases(QuizRepository quizzes, QuestionRepository questions,
                                        AttemptRepository attempts,
                                        CourseMembershipQuery memberships, UserDirectory users,
                                        CourseStudents students, UnitOfWork unitOfWork,
                                        EventPublisher publisher, Clock clock, QuizUsageQuery usage) {
        return new QuizAuthoringUseCases(quizzes, questions, attempts, memberships, users, students, unitOfWork,
                publisher, clock, usage);
    }

    @Bean
    TakeQuiz attemptUseCases(QuizRepository quizzes, QuestionRepository questions,
                             AttemptRepository attempts, QuizAccessPolicy access,
                             UnitOfWork unitOfWork, EventPublisher publisher, Clock clock) {
        return new AttemptUseCases(quizzes, questions, attempts, access, unitOfWork, publisher, clock);
    }

    @Bean
    RemindDueAssignments remindDueAssignmentsUseCase(AssignmentRepository assignments,
                                                     UnitOfWork unitOfWork, EventPublisher publisher,
                                                     Clock clock) {
        return new RemindDueAssignmentsUseCase(assignments, unitOfWork, publisher, clock);
    }

    @Bean
    ViewGradingInbox gradingInboxQuery(GradingInboxReader inbox, TaughtCourses courses) {
        return new GradingInboxQuery(inbox, courses);
    }

    @Bean
    ViewAttemptHistory attemptHistoryQuery(AttemptRepository attempts, QuizRepository quizzes,
                                           CourseSummaryQuery courses) {
        return new AttemptHistoryQuery(attempts, quizzes, courses);
    }

    @Bean
    DraftQuestions draftQuestionsUseCase(CourseMembershipQuery memberships, TextGenerator ai,
                                         MediaAssetQuery assets, DocumentTextQuery documents) {
        return new DraftQuestionsUseCase(memberships, ai, assets, documents);
    }

    @Bean
    GiveAttemptFeedback attemptFeedbackUseCase(AttemptRepository attempts, QuizRepository quizzes,
                                               UnitOfWork unitOfWork, TextGenerator ai) {
        return new AttemptFeedbackUseCase(attempts, quizzes, unitOfWork, ai);
    }

    @Bean
    QuizCatalogQuery quizCatalogQuery(QuizRepository quizzes, QuestionRepository questions) {
        return new QuizCatalogQuery(quizzes, questions);
    }

    @Bean
    ManageAssignments assignmentUseCases(AssignmentRepository assignments, CourseMembershipQuery memberships,
                                         CourseStudents students, MediaAssetQuery assets,
                                         UnitOfWork unitOfWork, EventPublisher publisher, Clock clock,
                                         UserDirectory users) {
        return new AssignmentUseCases(assignments, memberships, students, assets, unitOfWork,
                publisher, clock, users);
    }

    @Bean
    SubmissionFileAudience submissionFileAudience(AssignmentRepository assignments) {
        return new SubmissionFileAudience(assignments);
    }

    @Bean
    QuizResultsQuery quizResultsQuery(QuizRepository quizzes, AttemptRepository attempts) {
        return new QuizResultsQuery(quizzes, attempts);
    }

    @Bean
    CourseScoresQuery courseScoresQuery(QuizRepository quizzes, AttemptRepository attempts,
                                        AssignmentRepository assignments) {
        return new CourseScoresQuery(quizzes, attempts, assignments);
    }
}
