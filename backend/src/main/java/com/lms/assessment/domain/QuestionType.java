package com.lms.assessment.domain;

import java.util.List;

/** Mỗi loại tự nói dữ liệu thế nào là hợp lệ. Cách chấm là việc riêng, vì có thể đổi theo cấu hình. */
public enum QuestionType {

    SINGLE_CHOICE {
        @Override
        void validate(List<Option> options, List<String> answers) {
            requireChoices(options, answers);
            require(correct(options) == 1, "Câu một đáp án cần đúng một lựa chọn đúng");
        }
    },
    MULTIPLE_CHOICE {
        @Override
        void validate(List<Option> options, List<String> answers) {
            requireChoices(options, answers);
            require(correct(options) >= 1, "Câu nhiều đáp án cần ít nhất một lựa chọn đúng");
        }
    },
    TRUE_FALSE {
        @Override
        void validate(List<Option> options, List<String> answers) {
            requireChoices(options, answers);
            require(options.size() == 2 && correct(options) == 1, "Câu đúng/sai cần hai lựa chọn, một đúng");
        }
    },
    SHORT_ANSWER {
        @Override
        void validate(List<Option> options, List<String> answers) {
            require(options.isEmpty(), "Câu điền ngắn không có lựa chọn");
            require(!answers.isEmpty() && answers.size() <= MAX_ITEMS
                            && answers.stream().noneMatch(String::isEmpty),
                    "Câu điền ngắn cần từ 1 đến " + MAX_ITEMS + " đáp án chấp nhận");
        }
    };

    private static final int MAX_ITEMS = 10;

    abstract void validate(List<Option> options, List<String> answers);

    private static void requireChoices(List<Option> options, List<String> answers) {
        require(answers.isEmpty(), "Câu lựa chọn không dùng đáp án điền");
        require(options.size() >= 2 && options.size() <= MAX_ITEMS,
                "Cần từ 2 đến " + MAX_ITEMS + " lựa chọn");
        require(options.stream().noneMatch(o -> o.text().isEmpty()), "Lựa chọn không được để trống");
        require(options.stream().map(o -> o.text().toLowerCase()).distinct().count() == options.size(),
                "Các lựa chọn không được trùng nhau");
    }

    private static long correct(List<Option> options) {
        return options.stream().filter(Option::correct).count();
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw Question.invalid(message);
        }
    }
}
