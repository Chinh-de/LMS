package com.lms.assessment.application.usecase;

import com.lms.assessment.domain.Answer;
import com.lms.assessment.domain.Attempt;
import com.lms.assessment.domain.Option;
import com.lms.assessment.domain.PaperQuestion;
import com.lms.assessment.domain.QuestionType;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Những gì học viên được thấy. Không có trường nào mang đáp án đúng, kể cả sau khi nộp. */
public record AttemptView(UUID attemptId, UUID quizId, String title, int number, Instant startedAt,
                          Instant deadline, long revision, List<Item> questions, Map<UUID, Answer> answers,
                          Instant submittedAt, Integer scorePercent) {

    public record Item(UUID questionId, QuestionType type, String text, List<String> options) {

        private static Item of(PaperQuestion question) {
            return new Item(question.questionId(), question.type(), question.text(),
                    question.options().stream().map(Option::text).toList());
        }
    }

    static AttemptView of(Attempt attempt, String title) {
        return new AttemptView(attempt.id(), attempt.quizId(), title, attempt.number(), attempt.startedAt(),
                attempt.deadline(), attempt.revision(), attempt.paper().stream().map(Item::of).toList(),
                attempt.answers(), attempt.submittedAt().orElse(null), attempt.scorePercent().orElse(null));
    }
}
