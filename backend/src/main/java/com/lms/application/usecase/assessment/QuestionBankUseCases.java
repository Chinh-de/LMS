package com.lms.application.usecase.assessment;

import com.lms.application.port.assessment.QuestionRepository;
import com.lms.domain.assessment.Question;
import com.lms.application.api.course.CourseMembershipQuery;
import com.lms.kernel.NotFoundException;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;

import java.util.List;
import java.util.UUID;

public class QuestionBankUseCases implements ManageQuestionBank {

    private final QuestionRepository questions;
    private final CourseStaff staff;

    public QuestionBankUseCases(QuestionRepository questions, CourseMembershipQuery memberships) {
        this.questions = questions;
        this.staff = new CourseStaff(memberships);
    }

    @Override
    public UUID add(UUID actorId, UUID courseId, Draft draft) {
        staff.requireInstructor(actorId, courseId);
        var question = build(UUID.randomUUID(), courseId, draft);
        questions.add(question);
        return question.id();
    }

    @Override
    public void update(UUID actorId, UUID courseId, UUID questionId, Draft draft) {
        staff.requireInstructor(actorId, courseId);
        requireInCourse(courseId, questionId);
        questions.update(build(questionId, courseId, draft));
    }

    @Override
    public void delete(UUID actorId, UUID courseId, UUID questionId) {
        staff.requireInstructor(actorId, courseId);
        requireInCourse(courseId, questionId);
        questions.delete(questionId);
    }

    @Override
    public PageResult<Item> list(UUID actorId, UUID courseId, String topic, Difficulty difficulty,
                                     PageQuery page) {
        staff.requireInstructor(actorId, courseId);
        var found = questions.find(courseId, topic, domain(difficulty), page);
        return new PageResult<>(found.items().stream().map(QuestionBankUseCases::item).toList(),
                found.page(), found.size(), found.total());
    }

    @Override
    public List<TopicCount> topics(UUID actorId, UUID courseId) {
        staff.requireInstructor(actorId, courseId);
        return questions.countByTopic(courseId).stream()
                .map(c -> new TopicCount(c.topic(), Difficulty.valueOf(c.difficulty().name()), c.available()))
                .toList();
    }

    private void requireInCourse(UUID courseId, UUID questionId) {
        if (questions.findById(questionId).filter(q -> q.courseId().equals(courseId)).isEmpty()) {
            throw new NotFoundException("question_not_found", "Không tìm thấy câu hỏi");
        }
    }

    private static Question build(UUID id, UUID courseId, Draft draft) {
        var type = draft.type() == null ? null
                : com.lms.domain.assessment.QuestionType.valueOf(draft.type().name());
        // Phần tử null giữ nguyên để Question xử lý như trước
        var options = draft.options() == null ? null : draft.options().stream()
                .map(o -> o == null ? null : new com.lms.domain.assessment.Option(o.text(), o.correct()))
                .toList();
        return new Question(id, courseId, draft.topic(), domain(draft.difficulty()), type, draft.text(),
                options, draft.acceptedAnswers());
    }

    static com.lms.domain.assessment.Difficulty domain(Difficulty difficulty) {
        return difficulty == null ? null : com.lms.domain.assessment.Difficulty.valueOf(difficulty.name());
    }

    static List<Option> options(List<com.lms.domain.assessment.Option> options) {
        return options.stream().map(o -> new Option(o.text(), o.correct())).toList();
    }

    private static Item item(Question q) {
        return new Item(q.id(), q.courseId(), q.topic(), Difficulty.valueOf(q.difficulty().name()),
                QuestionType.valueOf(q.type().name()), q.text(), options(q.options()), q.acceptedAnswers());
    }
}
