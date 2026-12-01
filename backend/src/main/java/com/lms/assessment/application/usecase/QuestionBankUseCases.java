package com.lms.assessment.application.usecase;

import com.lms.assessment.application.port.QuestionRepository;
import com.lms.assessment.domain.Difficulty;
import com.lms.assessment.domain.Option;
import com.lms.assessment.domain.Question;
import com.lms.assessment.domain.QuestionType;
import com.lms.course.contracts.CourseMembershipQuery;
import com.lms.course.contracts.CourseRole;
import com.lms.shared.kernel.ForbiddenException;
import com.lms.shared.kernel.NotFoundException;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;

import java.util.List;
import java.util.UUID;

/** Giảng viên soạn ngân hàng câu hỏi; trợ giảng chỉ được xem. Học viên không có đường nào đọc. */
public class QuestionBankUseCases {

    public record Draft(String topic, Difficulty difficulty, QuestionType type, String text,
                        List<Option> options, List<String> acceptedAnswers) {}

    private final QuestionRepository questions;
    private final CourseMembershipQuery memberships;

    public QuestionBankUseCases(QuestionRepository questions, CourseMembershipQuery memberships) {
        this.questions = questions;
        this.memberships = memberships;
    }

    public UUID add(UUID actorId, UUID courseId, Draft draft) {
        requireInstructor(actorId, courseId);
        var question = build(UUID.randomUUID(), courseId, draft);
        questions.add(question);
        return question.id();
    }

    public void update(UUID actorId, UUID courseId, UUID questionId, Draft draft) {
        requireInstructor(actorId, courseId);
        requireInCourse(courseId, questionId);
        questions.update(build(questionId, courseId, draft));
    }

    public void delete(UUID actorId, UUID courseId, UUID questionId) {
        requireInstructor(actorId, courseId);
        requireInCourse(courseId, questionId);
        questions.delete(questionId);
    }

    public PageResult<Question> list(UUID actorId, UUID courseId, String topic, Difficulty difficulty,
                                     PageQuery page) {
        if (memberships.roleOf(actorId, courseId).isEmpty()) {
            throw new ForbiddenException("not_course_staff", "Chỉ giảng viên và trợ giảng của khóa được xem");
        }
        return questions.find(courseId, topic, difficulty, page);
    }

    private void requireInstructor(UUID actorId, UUID courseId) {
        if (memberships.roleOf(actorId, courseId).filter(r -> r == CourseRole.INSTRUCTOR).isEmpty()) {
            throw new ForbiddenException("not_instructor", "Chỉ giảng viên của khóa được thực hiện");
        }
    }

    private void requireInCourse(UUID courseId, UUID questionId) {
        if (questions.findById(questionId).filter(q -> q.courseId().equals(courseId)).isEmpty()) {
            throw new NotFoundException("question_not_found", "Không tìm thấy câu hỏi");
        }
    }

    private static Question build(UUID id, UUID courseId, Draft draft) {
        return new Question(id, courseId, draft.topic(), draft.difficulty(), draft.type(), draft.text(),
                draft.options(), draft.acceptedAnswers());
    }
}
