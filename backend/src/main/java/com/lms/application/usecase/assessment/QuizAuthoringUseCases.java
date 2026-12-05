package com.lms.application.usecase.assessment;

import com.lms.application.usecase.assessment.ManageQuestionBank.Difficulty;
import com.lms.application.port.assessment.AttemptRepository;
import com.lms.application.port.assessment.QuestionRepository;
import com.lms.application.port.assessment.QuizRepository;
import com.lms.application.api.identity.UserSummary;
import com.lms.domain.assessment.Attempt;
import com.lms.domain.assessment.Quiz;
import com.lms.application.api.assessment.CourseStudents;
import com.lms.application.api.course.CourseMembershipQuery;
import com.lms.application.api.course.QuizUsageQuery;
import com.lms.application.api.identity.UserDirectory;
import com.lms.application.event.assessment.QuizRulesChanged;
import com.lms.application.shared.EventPublisher;
import com.lms.application.shared.UnitOfWork;
import com.lms.kernel.DomainException;
import com.lms.kernel.NotFoundException;

import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.stream.Collectors;

public class QuizAuthoringUseCases implements ManageQuizzes {

    private static final int MAX_EXTRA_ATTEMPTS = 20;

    private final QuizRepository quizzes;
    private final QuestionRepository questions;
    private final AttemptRepository attempts;
    private final CourseStaff staff;
    private final UserDirectory users;
    private final CourseStudents students;
    private final UnitOfWork unitOfWork;
    private final EventPublisher publisher;
    private final Clock clock;
    private final QuizUsageQuery usage;

    public QuizAuthoringUseCases(QuizRepository quizzes, QuestionRepository questions, AttemptRepository attempts,
                                 CourseMembershipQuery memberships, UserDirectory users,
                                 CourseStudents students, UnitOfWork unitOfWork,
                                 EventPublisher publisher, Clock clock, QuizUsageQuery usage) {
        this.usage = usage;
        this.unitOfWork = unitOfWork;
        this.publisher = publisher;
        this.clock = clock;
        this.quizzes = quizzes;
        this.questions = questions;
        this.attempts = attempts;
        this.staff = new CourseStaff(memberships);
        this.users = users;
        this.students = students;
    }

    @Override
    public UUID create(UUID actorId, UUID courseId, Draft draft) {
        staff.requireInstructor(actorId, courseId);
        var quiz = build(UUID.randomUUID(), courseId, draft);
        save(quiz);
        return quiz.id();
    }

    @Override
    public void update(UUID actorId, UUID courseId, UUID quizId, Draft draft) {
        staff.requireInstructor(actorId, courseId);
        requireQuizInCourse(courseId, quizId);
        var quiz = build(quizId, courseId, draft);
        unitOfWork.execute(() -> {
            save(quiz);
            // learning tính lại bài đã đạt, vì điểm đạt hay cách tính điểm có thể vừa đổi
            publisher.publish(List.of(new QuizRulesChanged(UUID.randomUUID(), clock.instant(), courseId, quizId)));
            return null;
        });
    }

    @Override
    public void grantAttempts(UUID actorId, UUID courseId, UUID quizId, String studentEmail, int extra) {
        staff.requireInstructor(actorId, courseId);
        requireQuizInCourse(courseId, quizId);
        var student = users.findActiveByEmail(studentEmail)
                .filter(user -> students.isStudent(user.id(), courseId))
                // Cùng một lỗi cho "không có tài khoản" và "không học khóa", để không dò được email
                .orElseThrow(() -> new DomainException("not_a_student", "Người này không học khóa này"));
        // Kiểm tra từng lần cấp trước, để số rất lớn không làm tràn số khi cộng trong CSDL
        if (extra < 1 || extra > MAX_EXTRA_ATTEMPTS
                || !quizzes.addExtraAttempts(quizId, student.id(), extra, MAX_EXTRA_ATTEMPTS)) {
            throw new DomainException("invalid_extra_attempts",
                    "Mỗi lần cấp ít nhất 1 lượt, tổng lượt cấp thêm tối đa " + MAX_EXTRA_ATTEMPTS);
        }
    }

    @Override
    public List<StudentResult> results(UUID actorId, UUID courseId, UUID quizId) {
        staff.requireStaff(actorId, courseId);
        var quiz = quizzes.findById(quizId).filter(q -> q.courseId().equals(courseId))
                .orElseThrow(() -> new NotFoundException("quiz_not_found", "Không tìm thấy bài kiểm tra"));
        var scoresByStudent = attempts.findSubmittedInCourse(courseId).stream()
                .filter(a -> a.quizId().equals(quizId))
                .collect(Collectors.groupingBy(Attempt::studentId, Collectors.flatMapping(
                        a -> a.scorePercent().stream(), Collectors.toList())));
        var extra = quizzes.extraAttemptsOf(quizId);
        return users.findByIds(scoresByStudent.keySet()).stream()
                .sorted(Comparator.comparing(UserSummary::displayName))
                .map(user -> {
                    var scores = scoresByStudent.get(user.id());
                    int grade = quiz.gradePolicy().gradeOf(scores);
                    return new StudentResult(user.id(), user.displayName(), user.email(), scores.size(),
                            quiz.maxAttempts() + extra.getOrDefault(user.id(), 0), grade,
                            grade >= quiz.passPercent());
                })
                .toList();
    }

    @Override
    public void delete(UUID actorId, UUID courseId, UUID quizId) {
        staff.requireInstructor(actorId, courseId);
        requireQuizInCourse(courseId, quizId);
        unitOfWork.execute(() -> {
            if (usage.isUsedByAnyLesson(quizId)) {
                throw new DomainException("quiz_in_use", "Bài kiểm tra đang được bài học dùng, hãy gỡ khỏi bài học trước");
            }
            if (attempts.existsForQuiz(quizId)) {
                throw new DomainException("quiz_has_attempts", "Đã có học viên làm bài kiểm tra này nên không xóa được");
            }
            quizzes.delete(quizId);
            return null;
        });
    }

    private void requireQuizInCourse(UUID courseId, UUID quizId) {
        if (quizzes.findById(quizId).filter(q -> q.courseId().equals(courseId)).isEmpty()) {
            throw new NotFoundException("quiz_not_found", "Không tìm thấy bài kiểm tra");
        }
    }

    @Override
    public List<Item> list(UUID actorId, UUID courseId) {
        staff.requireInstructor(actorId, courseId);
        return quizzes.findByCourse(courseId).stream().map(QuizAuthoringUseCases::item).toList();
    }

    private void save(Quiz quiz) {
        // Sinh thử một đề để báo thiếu câu ngay cho giảng viên, không đợi học viên bấm làm bài
        quiz.generate(questions.findAll(quiz.courseId()), new Random());
        quizzes.save(quiz);
    }

    private static Quiz build(UUID id, UUID courseId, Draft draft) {
        // Dòng null giữ nguyên để Quiz xử lý như trước
        var matrix = draft.matrix() == null ? null : draft.matrix().stream()
                .map(r -> r == null ? null : new com.lms.domain.assessment.MatrixRow(
                        r.topic(), QuestionBankUseCases.domain(r.difficulty()), r.count()))
                .toList();
        var scoring = draft.scoringMode() == null ? null
                : com.lms.domain.assessment.ScoringMode.valueOf(draft.scoringMode().name());
        var policy = draft.gradePolicy() == null ? null
                : com.lms.domain.assessment.GradePolicy.valueOf(draft.gradePolicy().name());
        return new Quiz(id, courseId, draft.title(), matrix, draft.durationMinutes(),
                draft.maxAttempts(), draft.passPercent(), scoring, policy, draft.opensAt(), draft.closesAt());
    }

    private static Item item(Quiz q) {
        var matrix = q.matrix().stream()
                .map(r -> new MatrixRow(r.topic(), Difficulty.valueOf(r.difficulty().name()), r.count()))
                .toList();
        return new Item(q.id(), q.courseId(), q.title(), matrix, q.durationMinutes(), q.maxAttempts(),
                q.passPercent(), ScoringMode.valueOf(q.scoringMode().name()),
                GradePolicy.valueOf(q.gradePolicy().name()), q.opensAt(), q.closesAt());
    }
}
