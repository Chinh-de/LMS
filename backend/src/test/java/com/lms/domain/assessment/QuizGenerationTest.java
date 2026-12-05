package com.lms.domain.assessment;

import com.lms.kernel.DomainException;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class QuizGenerationTest {

    private final UUID courseId = UUID.randomUUID();

    private Question question(String topic, Difficulty difficulty, int number) {
        return new Question(UUID.randomUUID(), courseId, topic, difficulty, QuestionType.SINGLE_CHOICE,
                "Câu " + number, List.of(new Option("A", true), new Option("B", false),
                new Option("C", false), new Option("D", false)), List.of());
    }

    private List<Question> bank() {
        var bank = new ArrayList<Question>();
        for (int i = 0; i < 5; i++) {
            bank.add(question("Pattern", Difficulty.EASY, i));
        }
        bank.add(question("Pattern", Difficulty.HARD, 10));
        bank.add(question("Kiến trúc", Difficulty.EASY, 20));
        return bank;
    }

    private Quiz quiz(MatrixRow... rows) {
        return new Quiz(UUID.randomUUID(), courseId, "Giữa kỳ", List.of(rows), 30, 2, 50,
                ScoringMode.ALL_OR_NOTHING, GradePolicy.HIGHEST, null, null);
    }

    @Test
    void picksTheRequestedNumberPerTopicAndDifficultyWithoutRepeats() {
        var paper = quiz(new MatrixRow("Pattern", Difficulty.EASY, 3),
                new MatrixRow("Kiến trúc", Difficulty.EASY, 1)).generate(bank(), new Random(1));

        assertThat(paper).hasSize(4).extracting(PaperQuestion::questionId).doesNotHaveDuplicates();
        assertThat(paper).extracting(PaperQuestion::text).contains("Câu 20");
    }

    @Test
    void refusesWhenTheBankHasTooFewQuestions() {
        var quiz = quiz(new MatrixRow("Pattern", Difficulty.HARD, 2));

        assertThatThrownBy(() -> quiz.generate(bank(), new Random(1)))
                .isInstanceOfSatisfying(DomainException.class,
                        e -> assertThat(e.code()).isEqualTo("not_enough_questions"));
    }

    @Test
    void shufflesQuestionsAndOptionsButKeepsEachOptionsCorrectness() {
        var quiz = quiz(new MatrixRow("Pattern", Difficulty.EASY, 5));
        var orders = new ArrayList<String>();
        for (int seed = 0; seed < 5; seed++) {
            var paper = quiz.generate(bank(), new Random(seed));
            paper.forEach(q -> assertThat(q.options()).filteredOn(Option::correct)
                    .extracting(Option::text).containsExactly("A"));
            orders.add(paper.stream()
                    .map(q -> q.text() + q.options().stream().map(Option::text).toList()).toList()
                    .toString());
        }
        assertThat(orders.stream().distinct().count()).isGreaterThan(1);
    }

    @Test
    void rejectsAnInvalidDefinition() {
        var row = new MatrixRow("Pattern", Difficulty.EASY, 1);
        assertThatThrownBy(this::quiz).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> quiz(row, row)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> new MatrixRow("Pattern", Difficulty.EASY, 0))
                .isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> new Quiz(UUID.randomUUID(), courseId, "x", List.of(row), 0, 1, 50,
                ScoringMode.PARTIAL, GradePolicy.LATEST, null, null)).isInstanceOf(DomainException.class);
    }

    @Test
    void gradePoliciesCombineAttemptScores() {
        var scores = List.of(40, 90, 50);

        assertThat(GradePolicy.HIGHEST.gradeOf(scores)).isEqualTo(90);
        assertThat(GradePolicy.LATEST.gradeOf(scores)).isEqualTo(50);
        assertThat(GradePolicy.AVERAGE.gradeOf(scores)).isEqualTo(60);
    }
}
