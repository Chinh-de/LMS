package com.lms.assessment.domain;

import com.lms.shared.kernel.DomainException;

import java.util.List;
import java.util.UUID;

/**
 * Câu hỏi trong ngân hàng của một khóa. Sửa hay xóa không được ảnh hưởng bài đã làm,
 * nên lượt làm phải giữ bản chụp riêng.
 */
public record Question(UUID id, UUID courseId, String topic, Difficulty difficulty, QuestionType type,
                       String text, List<Option> options, List<String> acceptedAnswers) {

    private static final int MAX_TOPIC = 100;
    private static final int MAX_TEXT = 4000;

    public Question {
        topic = strip(topic);
        text = strip(text);
        if (topic.isEmpty() || topic.length() > MAX_TOPIC) {
            throw invalid("Chủ đề dài từ 1 đến " + MAX_TOPIC + " ký tự");
        }
        if (text.isEmpty() || text.length() > MAX_TEXT) {
            throw invalid("Nội dung câu hỏi dài từ 1 đến " + MAX_TEXT + " ký tự");
        }
        if (difficulty == null || type == null) {
            throw invalid("Thiếu độ khó hoặc loại câu");
        }
        options = options == null ? List.of()
                : options.stream().map(o -> new Option(strip(o.text()), o.correct())).toList();
        acceptedAnswers = acceptedAnswers == null ? List.of()
                : acceptedAnswers.stream().map(Question::strip).toList();
        type.validate(options, acceptedAnswers);
    }

    private static String strip(String value) {
        return value == null ? "" : value.strip();
    }

    static DomainException invalid(String message) {
        return new DomainException("invalid_question", message);
    }
}
