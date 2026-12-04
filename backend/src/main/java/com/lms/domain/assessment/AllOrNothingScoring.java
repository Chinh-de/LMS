package com.lms.domain.assessment;

import java.text.Normalizer;
import java.util.stream.IntStream;

/** Đúng hoàn toàn mới được điểm. */
class AllOrNothingScoring implements ScoringStrategy {

    @Override
    public double score(PaperQuestion question, Answer answer) {
        if (question.type() == QuestionType.SHORT_ANSWER) {
            return answer.text() != null && question.acceptedAnswers().stream()
                    .anyMatch(accepted -> normalize(accepted).equals(normalize(answer.text()))) ? 1 : 0;
        }
        var correct = IntStream.range(0, question.options().size())
                .filter(i -> question.options().get(i).correct()).boxed().toList();
        return correct.equals(answer.selected()) ? 1 : 0;
    }

    /** Bỏ qua hoa thường, khoảng trắng thừa và cách gõ dấu (dựng sẵn hay tổ hợp). */
    private static String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFC)
                .strip().replaceAll("\\s+", " ").toLowerCase();
    }
}
