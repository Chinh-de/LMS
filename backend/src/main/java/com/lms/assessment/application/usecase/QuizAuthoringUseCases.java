package com.lms.assessment.application.usecase;

import com.lms.assessment.application.usecase.ManageQuestionBank.Difficulty;
import com.lms.assessment.application.port.QuestionRepository;
import com.lms.assessment.application.port.QuizRepository;
import com.lms.assessment.domain.Quiz;
import com.lms.course.contracts.CourseMembershipQuery;
import com.lms.shared.kernel.NotFoundException;

import java.util.List;
import java.util.Random;
import java.util.UUID;

public class QuizAuthoringUseCases implements ManageQuizzes {

    private final QuizRepository quizzes;
    private final QuestionRepository questions;
    private final CourseStaff staff;

    public QuizAuthoringUseCases(QuizRepository quizzes, QuestionRepository questions,
                                 CourseMembershipQuery memberships) {
        this.quizzes = quizzes;
        this.questions = questions;
        this.staff = new CourseStaff(memberships);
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
        if (quizzes.findById(quizId).filter(q -> q.courseId().equals(courseId)).isEmpty()) {
            throw new NotFoundException("quiz_not_found", "Không tìm thấy bài kiểm tra");
        }
        save(build(quizId, courseId, draft));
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
                .map(r -> r == null ? null : new com.lms.assessment.domain.MatrixRow(
                        r.topic(), QuestionBankUseCases.domain(r.difficulty()), r.count()))
                .toList();
        var scoring = draft.scoringMode() == null ? null
                : com.lms.assessment.domain.ScoringMode.valueOf(draft.scoringMode().name());
        var policy = draft.gradePolicy() == null ? null
                : com.lms.assessment.domain.GradePolicy.valueOf(draft.gradePolicy().name());
        return new Quiz(id, courseId, draft.title(), matrix, draft.durationMinutes(),
                draft.maxAttempts(), draft.passPercent(), scoring, policy);
    }

    private static Item item(Quiz q) {
        var matrix = q.matrix().stream()
                .map(r -> new MatrixRow(r.topic(), Difficulty.valueOf(r.difficulty().name()), r.count()))
                .toList();
        return new Item(q.id(), q.courseId(), q.title(), matrix, q.durationMinutes(), q.maxAttempts(),
                q.passPercent(), ScoringMode.valueOf(q.scoringMode().name()),
                GradePolicy.valueOf(q.gradePolicy().name()));
    }
}
