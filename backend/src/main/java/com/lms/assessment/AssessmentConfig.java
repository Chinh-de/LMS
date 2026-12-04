package com.lms.assessment;

import com.lms.assessment.application.usecase.ManageQuestionBank;
import com.lms.assessment.application.usecase.ManageQuizzes;
import com.lms.assessment.application.usecase.TakeQuiz;
import com.lms.assessment.application.query.ViewAttemptHistory;
import com.lms.assessment.application.usecase.DraftQuestions;
import com.lms.assessment.application.usecase.RemindDueAssignments;
import com.lms.assessment.application.query.ViewGradingInbox;
import com.lms.assessment.application.usecase.GiveAttemptFeedback;
import com.lms.assessment.application.usecase.ManageAssignments;
import com.lms.assessment.application.query.GradingInboxQuery;
import com.lms.course.contracts.TaughtCourses;
import com.lms.identity.contracts.UserDirectory;
import com.lms.assessment.application.query.CourseScoresQuery;
import com.lms.media.contracts.MediaAssetQuery;
import com.lms.assessment.contracts.CourseStudents;
import com.lms.assessment.application.usecase.AssignmentUseCases;
import com.lms.assessment.application.usecase.RemindDueAssignmentsUseCase;
import com.lms.assessment.application.query.SubmissionFileAudience;
import com.lms.assessment.application.port.AssignmentRepository;
import com.lms.assessment.application.port.AttemptRepository;
import com.lms.assessment.application.port.QuestionRepository;
import com.lms.assessment.application.port.QuizRepository;
import com.lms.assessment.application.query.QuizCatalogQuery;
import com.lms.assessment.application.query.AttemptHistoryQuery;
import com.lms.course.contracts.CourseSummaryQuery;
import com.lms.assessment.application.usecase.AttemptUseCases;
import com.lms.assessment.application.usecase.QuestionBankUseCases;
import com.lms.assessment.application.usecase.QuizAuthoringUseCases;
import com.lms.assessment.contracts.QuizAccessPolicy;
import com.lms.course.contracts.CourseMembershipQuery;
import com.lms.shared.application.EventPublisher;
import com.lms.shared.application.UnitOfWork;
import com.lms.shared.application.TextGenerator;
import com.lms.assessment.application.usecase.DraftQuestionsUseCase;
import com.lms.assessment.application.usecase.AttemptFeedbackUseCase;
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
                                                CourseMembershipQuery memberships) {
        return new QuizAuthoringUseCases(quizzes, questions, memberships);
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
    ViewGradingInbox gradingInboxQuery(AssignmentRepository assignments, TaughtCourses courses,
                                        UserDirectory users) {
        return new GradingInboxQuery(assignments, courses, users);
    }

    @Bean
    ViewAttemptHistory attemptHistoryQuery(AttemptRepository attempts, QuizRepository quizzes,
                                            CourseSummaryQuery courses) {
        return new AttemptHistoryQuery(attempts, quizzes, courses);
    }

    @Bean
    DraftQuestions draftQuestionsUseCase(CourseMembershipQuery memberships, TextGenerator ai) {
        return new DraftQuestionsUseCase(memberships, ai);
    }

    @Bean
    GiveAttemptFeedback attemptFeedbackUseCase(AttemptRepository attempts, QuizRepository quizzes,
                                                  UnitOfWork unitOfWork, TextGenerator ai) {
        return new AttemptFeedbackUseCase(attempts, quizzes, unitOfWork, ai);
    }

    @Bean
    QuizCatalogQuery quizCatalogQuery(QuizRepository quizzes) {
        return new QuizCatalogQuery(quizzes);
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
    CourseScoresQuery courseScoresQuery(QuizRepository quizzes, AttemptRepository attempts,
                                        AssignmentRepository assignments) {
        return new CourseScoresQuery(quizzes, attempts, assignments);
    }
}
