package com.lms.domain.assessment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * Bản chụp một câu trong đề của một lượt làm. Chứa đáp án đúng, nên không bao giờ được trả
 * thẳng cho học viên.
 */
public record PaperQuestion(UUID questionId, QuestionType type, String text, List<Option> options,
                            List<String> acceptedAnswers) {

    static PaperQuestion of(Question question, Random random) {
        var options = new ArrayList<>(question.options());
        // "Đúng / Sai" giữ nguyên thứ tự cho dễ đọc
        if (question.type() != QuestionType.TRUE_FALSE) {
            Collections.shuffle(options, random);
        }
        return new PaperQuestion(question.id(), question.type(), question.text(), List.copyOf(options),
                question.acceptedAnswers());
    }
}
