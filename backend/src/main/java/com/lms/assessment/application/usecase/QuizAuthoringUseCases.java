package com.lms.assessment.application.usecase;

import com.lms.assessment.application.port.QuestionRepository;
import com.lms.assessment.application.port.QuizRepository;
import com.lms.assessment.domain.GradePolicy;
import com.lms.assessment.domain.MatrixRow;
import com.lms.assessment.domain.Quiz;
import com.lms.assessment.domain.ScoringMode;
import com.lms.course.contracts.CourseMembershipQuery;
import com.lms.shared.kernel.NotFoundException;

import java.util.List;
import java.util.Random;
import java.util.UUID;

/** Giảng viên định nghĩa bài kiểm tra. Lượt đã làm giữ bản chụp đề nên sửa định nghĩa là an toàn. */
public class QuizAuthoringUseCases {

    public record Draft(String title, List<MatrixRow> matrix, int durationMinutes, int maxAttempts,
                        int passPercent, ScoringMode scoringMode, GradePolicy gradePolicy) {}

    private final QuizRepository quizzes;
    private final QuestionRepository questions;
    private final CourseStaff staff;

    public QuizAuthoringUseCases(QuizRepository quizzes, QuestionRepository questions,
                                 CourseMembershipQuery memberships) {
        this.quizzes = quizzes;
        this.questions = questions;
        this.staff = new CourseStaff(memberships);
    }

    public UUID create(UUID actorId, UUID courseId, Draft draft) {
        staff.requireInstructor(actorId, courseId);
        var quiz = build(UUID.randomUUID(), courseId, draft);
        save(quiz);
        return quiz.id();
    }

    public void update(UUID actorId, UUID courseId, UUID quizId, Draft draft) {
        staff.requireInstructor(actorId, courseId);
        if (quizzes.findById(quizId).filter(q -> q.courseId().equals(courseId)).isEmpty()) {
            throw new NotFoundException("quiz_not_found", "Không tìm thấy bài kiểm tra");
        }
        save(build(quizId, courseId, draft));
    }

    public List<Quiz> list(UUID actorId, UUID courseId) {
        staff.requireInstructor(actorId, courseId);
        return quizzes.findByCourse(courseId);
    }

    private void save(Quiz quiz) {
        // Sinh thử một đề để báo thiếu câu ngay cho giảng viên, không đợi học viên bấm làm bài
        quiz.generate(questions.findAll(quiz.courseId()), new Random());
        quizzes.save(quiz);
    }

    private static Quiz build(UUID id, UUID courseId, Draft draft) {
        return new Quiz(id, courseId, draft.title(), draft.matrix(), draft.durationMinutes(),
                draft.maxAttempts(), draft.passPercent(), draft.scoringMode(), draft.gradePolicy());
    }
}
