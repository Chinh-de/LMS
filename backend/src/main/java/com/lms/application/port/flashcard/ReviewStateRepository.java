package com.lms.application.port.flashcard;

import com.lms.domain.flashcard.Card;
import com.lms.domain.flashcard.ReviewState;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Lịch ôn của từng người với từng thẻ. */
public interface ReviewStateRepository {

    record DueCard(Card card, int box) {}

    Optional<ReviewState> find(UUID userId, UUID cardId);

    /** Thêm khi {@code version} null, nếu không thì cập nhật theo version; ném ConflictException khi bị ghi đè. */
    void save(ReviewState state);

    /** Thẻ chưa ôn hoặc đã đến hạn của người này, theo {@code position}. */
    List<DueCard> dueCards(UUID userId, UUID deckId, Instant now);
}
