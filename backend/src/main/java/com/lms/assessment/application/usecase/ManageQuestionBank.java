package com.lms.assessment.application.usecase;

import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;

import java.util.List;
import java.util.UUID;

/** Giảng viên soạn ngân hàng câu hỏi; trợ giảng chỉ được xem. Học viên không có đường nào đọc. */
public interface ManageQuestionBank {

    enum Difficulty { EASY, MEDIUM, HARD }

    enum QuestionType { SINGLE_CHOICE, MULTIPLE_CHOICE, TRUE_FALSE, SHORT_ANSWER }

    record Option(String text, boolean correct) {}

    record Draft(String topic, Difficulty difficulty, QuestionType type, String text,
                 List<Option> options, List<String> acceptedAnswers) {}

    record Item(UUID id, UUID courseId, String topic, Difficulty difficulty, QuestionType type,
                String text, List<Option> options, List<String> acceptedAnswers) {}

    UUID add(UUID actorId, UUID courseId, Draft draft);

    void update(UUID actorId, UUID courseId, UUID questionId, Draft draft);

    void delete(UUID actorId, UUID courseId, UUID questionId);

    PageResult<Item> list(UUID actorId, UUID courseId, String topic, Difficulty difficulty, PageQuery page);
}
