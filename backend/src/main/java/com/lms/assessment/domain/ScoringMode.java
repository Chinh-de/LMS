package com.lms.assessment.domain;

/** Giảng viên chọn cách chấm cho từng bài kiểm tra. */
public enum ScoringMode {

    ALL_OR_NOTHING(new AllOrNothingScoring()),
    PARTIAL(new PartialCreditScoring());

    private final ScoringStrategy strategy;

    ScoringMode(ScoringStrategy strategy) {
        this.strategy = strategy;
    }

    public ScoringStrategy strategy() {
        return strategy;
    }
}
