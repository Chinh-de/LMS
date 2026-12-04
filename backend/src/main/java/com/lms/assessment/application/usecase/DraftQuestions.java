package com.lms.assessment.application.usecase;

import com.lms.assessment.application.usecase.ManageQuestionBank.Difficulty;
import com.lms.assessment.application.usecase.ManageQuestionBank.Option;
import com.lms.assessment.application.usecase.ManageQuestionBank.QuestionType;

import java.util.List;
import java.util.UUID;

/**
 * Nhờ AI soạn câu hỏi nháp. Không lưu gì: giảng viên xem lại rồi mới thêm vào ngân hàng.
 */
public interface DraftQuestions {

    record Command(UUID actorId, UUID courseId, String topic, Difficulty difficulty, int count,
                   String sourceText) {}

    record Draft(String topic, Difficulty difficulty, QuestionType type, String text,
                 List<Option> options, List<String> acceptedAnswers) {}

    List<Draft> execute(Command command);
}
