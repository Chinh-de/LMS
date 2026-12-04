package com.lms.assessment.domain;

import com.lms.shared.kernel.DomainException;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class QuestionTest {

    private static final Option RIGHT = new Option("Đúng", true);
    private static final Option WRONG = new Option("Sai", false);

    private static Question question(QuestionType type, List<Option> options, List<String> answers) {
        return new Question(UUID.randomUUID(), UUID.randomUUID(), " Kiến trúc ", Difficulty.EASY,
                type, "Câu hỏi?", options, answers);
    }

    private static void assertInvalid(QuestionType type, List<Option> options, List<String> answers) {
        assertThatThrownBy(() -> question(type, options, answers))
                .isInstanceOfSatisfying(DomainException.class,
                        e -> assertThat(e.code()).isEqualTo("invalid_question"));
    }

    @Test
    void acceptsEachOfTheFourTypes() {
        var other = new Option("Khác", false);

        question(QuestionType.SINGLE_CHOICE, List.of(RIGHT, WRONG, other), List.of());
        question(QuestionType.MULTIPLE_CHOICE, List.of(RIGHT, new Option("Cũng đúng", true), WRONG), List.of());
        question(QuestionType.TRUE_FALSE, List.of(RIGHT, WRONG), List.of());
        assertThat(question(QuestionType.SHORT_ANSWER, List.of(), List.of(" MVC ")).acceptedAnswers())
                .containsExactly("MVC");
    }

    @Test
    void singleChoiceNeedsExactlyOneCorrectOption() {
        assertInvalid(QuestionType.SINGLE_CHOICE, List.of(RIGHT, new Option("B", true)), List.of());
        assertInvalid(QuestionType.SINGLE_CHOICE, List.of(WRONG, new Option("B", false)), List.of());
        assertInvalid(QuestionType.SINGLE_CHOICE, List.of(RIGHT), List.of());
    }

    @Test
    void multipleChoiceNeedsACorrectOption() {
        assertInvalid(QuestionType.MULTIPLE_CHOICE, List.of(WRONG, new Option("B", false)), List.of());
    }

    @Test
    void trueFalseHasExactlyTwoOptions() {
        assertInvalid(QuestionType.TRUE_FALSE, List.of(RIGHT, WRONG, new Option("C", false)), List.of());
    }

    @Test
    void shortAnswerNeedsAnAnswerAndNoOptions() {
        assertInvalid(QuestionType.SHORT_ANSWER, List.of(), List.of());
        assertInvalid(QuestionType.SHORT_ANSWER, List.of(), List.of("  "));
        assertInvalid(QuestionType.SHORT_ANSWER, List.of(RIGHT, WRONG), List.of("MVC"));
    }

    @Test
    void rejectsDuplicateOptionsAndStrayAnswers() {
        assertInvalid(QuestionType.SINGLE_CHOICE, List.of(RIGHT, new Option(" đúng ", false)), List.of());
        assertInvalid(QuestionType.SINGLE_CHOICE, List.of(RIGHT, WRONG), List.of("MVC"));
    }

    @Test
    void topicIsTrimmedSoTheQuizMatrixCanMatchIt() {
        assertThat(question(QuestionType.TRUE_FALSE, List.of(RIGHT, WRONG), List.of()).topic())
                .isEqualTo("Kiến trúc");
    }
}
