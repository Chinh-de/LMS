package com.lms.infrastructure.persistence.flashcard;

import com.lms.application.port.flashcard.ReviewStateRepository;
import com.lms.domain.flashcard.ReviewState;
import com.lms.kernel.ConflictException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
class JdbcReviewStateRepository implements ReviewStateRepository {

    private final JdbcTemplate jdbc;

    JdbcReviewStateRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<ReviewState> find(UUID userId, UUID cardId) {
        return jdbc.query("select * from review_states where user_id = ? and card_id = ?",
                (row, index) -> ReviewState.restore(userId, cardId, row.getInt("box"),
                        row.getTimestamp("due_at").toInstant(), row.getLong("version")),
                userId, cardId).stream().findFirst();
    }

    /** Lần ôn đầu chèn với {@code on conflict do nothing}; lần sau cập nhật theo version. Không ghi được là bị đè. */
    @Override
    public void save(ReviewState s) {
        int written = s.version() == null
                ? jdbc.update("""
                        insert into review_states (user_id, card_id, box, due_at, version)
                        values (?, ?, ?, ?, 0) on conflict do nothing""",
                        s.userId(), s.cardId(), s.box(), Timestamp.from(s.dueAt()))
                : jdbc.update("""
                        update review_states set box = ?, due_at = ?, version = version + 1
                        where user_id = ? and card_id = ? and version = ?""",
                        s.box(), Timestamp.from(s.dueAt()), s.userId(), s.cardId(), s.version());
        if (written == 0) {
            throw new ConflictException("review_state_changed", "Thẻ vừa được ôn ở nơi khác, hãy tải lại");
        }
    }

    @Override
    public List<DueCard> dueCards(UUID userId, UUID deckId, Instant now) {
        return jdbc.query("""
                select c.*, coalesce(s.box, 1) as box from cards c
                left join review_states s on s.card_id = c.id and s.user_id = ?
                where c.deck_id = ? and (s.card_id is null or s.due_at <= ?)
                order by c.position""",
                (row, index) -> new DueCard(JdbcCardRepository.card(row), row.getInt("box")),
                userId, deckId, Timestamp.from(now));
    }
}
