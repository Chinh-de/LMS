package com.lms.domain.learning.completion;

/**
 * Luật hoàn thành bài của một loại bài (Strategy). Xem docs/patterns/lesson-completion-strategy.md.
 * Mỗi loại bài hoàn thành theo cách riêng: tự đánh dấu, xem đủ video, hay làm đạt bài kiểm tra.
 */
public interface LessonCompletionRule {

    /** Ném {@link com.lms.kernel.DomainException} nếu loại bài này không cho học viên tự đánh dấu. */
    void requireSelfCompletable();

    /** Bài được hoàn thành qua việc ghi nhận đoạn đã xem. */
    default boolean tracksWatching() {
        return false;
    }

    /** Bài được hoàn thành khi học viên đạt bài kiểm tra gắn với nó. */
    default boolean completedByQuiz() {
        return false;
    }
}
