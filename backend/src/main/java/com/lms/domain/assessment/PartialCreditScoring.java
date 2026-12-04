package com.lms.domain.assessment;

/**
 * Câu nhiều đáp án được chấm theo phần: (số chọn đúng − số chọn sai) / số đáp án đúng, không âm,
 * nên chọn hết không được trọn điểm. Loại câu khác chấm như {@link AllOrNothingScoring}.
 */
class PartialCreditScoring implements ScoringStrategy {

    private final ScoringStrategy exact = new AllOrNothingScoring();

    @Override
    public double score(PaperQuestion question, Answer answer) {
        if (question.type() != QuestionType.MULTIPLE_CHOICE) {
            return exact.score(question, answer);
        }
        long total = question.options().stream().filter(Option::correct).count();
        long right = answer.selected().stream().filter(i -> question.options().get(i).correct()).count();
        long wrong = answer.selected().size() - right;
        return Math.max(0, right - wrong) / (double) total;
    }
}
