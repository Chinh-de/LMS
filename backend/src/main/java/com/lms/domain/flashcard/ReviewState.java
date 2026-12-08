package com.lms.domain.flashcard;

import com.lms.kernel.DomainException;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Lịch ôn một thẻ của một người theo Leitner 5 hộp. Nhớ thì lên một hộp, quên thì về hộp 1; lần ôn sau cách
 * 1, 2, 4, 8, 16 ngày theo hộp. Thẻ chưa ôn nằm ở hộp 1 và đến hạn ngay.
 */
public class ReviewState {

    public static final int FIRST_BOX = 1;
    public static final int LAST_BOX = 5;
    private static final int[] INTERVAL_DAYS = {1, 2, 4, 8, 16};

    private final UUID userId;
    private final UUID cardId;
    private final Long version;
    private int box;
    private Instant dueAt;

    private ReviewState(UUID userId, UUID cardId, int box, Instant dueAt, Long version) {
        this.userId = userId;
        this.cardId = cardId;
        this.box = box;
        this.dueAt = dueAt;
        this.version = version;
    }

    /** Thẻ chưa ôn lần nào; {@code version} null nghĩa là chưa lưu. */
    public static ReviewState unreviewed(UUID userId, UUID cardId, Instant now) {
        return new ReviewState(userId, cardId, FIRST_BOX, now, null);
    }

    public static ReviewState restore(UUID userId, UUID cardId, int box, Instant dueAt, Long version) {
        return new ReviewState(userId, cardId, box, dueAt, version);
    }

    public boolean isDue(Instant now) {
        return !dueAt.isAfter(now);
    }

    /** Luật 5: chỉ ghi kết quả cho thẻ đang đến hạn. */
    public void record(boolean remembered, Instant now) {
        if (!isDue(now)) {
            throw new DomainException("card_not_due", "Thẻ chưa đến hạn ôn");
        }
        box = remembered ? Math.min(box + 1, LAST_BOX) : FIRST_BOX;
        dueAt = now.plus(Duration.ofDays(INTERVAL_DAYS[box - 1]));
    }

    public UUID userId() {
        return userId;
    }

    public UUID cardId() {
        return cardId;
    }

    public int box() {
        return box;
    }

    public Instant dueAt() {
        return dueAt;
    }

    public Long version() {
        return version;
    }
}
