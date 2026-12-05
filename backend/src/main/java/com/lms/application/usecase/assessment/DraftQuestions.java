package com.lms.application.usecase.assessment;

import com.lms.application.usecase.assessment.ManageQuestionBank.Difficulty;
import com.lms.application.usecase.assessment.ManageQuestionBank.Option;
import com.lms.application.usecase.assessment.ManageQuestionBank.QuestionType;

import java.util.List;
import java.util.UUID;

/**
 * Nhờ AI soạn câu hỏi nháp. Không lưu gì: giảng viên xem lại rồi mới thêm vào ngân hàng.
 */
public interface DraftQuestions {

    /** Nguồn là đoạn văn bản tự nhập cộng chữ trong các tài liệu PDF {@code assetIds} của khóa. */
    record Command(UUID actorId, UUID courseId, String topic, Difficulty difficulty, int count,
                   String sourceText, List<UUID> assetIds) {}

    record Draft(String topic, Difficulty difficulty, QuestionType type, String text,
                 List<Option> options, List<String> acceptedAnswers) {}

    List<Draft> execute(Command command);
}
