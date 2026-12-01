package com.lms.assessment.domain;

/** Cách chấm một câu, trả về phần điểm từ 0 đến 1. Xem docs/patterns/scoring-strategy.md. */
public interface ScoringStrategy {

    double score(PaperQuestion question, Answer answer);
}
