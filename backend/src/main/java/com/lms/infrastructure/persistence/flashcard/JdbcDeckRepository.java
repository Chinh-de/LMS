package com.lms.infrastructure.persistence.flashcard;

import com.lms.application.port.flashcard.DeckRepository;
import com.lms.domain.flashcard.Deck;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
class JdbcDeckRepository implements DeckRepository {

    private static final RowMapper<Deck> ROW = (row, index) -> deck(row);

    private final JdbcTemplate jdbc;

    JdbcDeckRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Deck> findById(UUID id) {
        return jdbc.query("select * from decks where id = ?", ROW, id).stream().findFirst();
    }

    @Override
    public Optional<Deck> findForUpdate(UUID id) {
        return jdbc.query("select * from decks where id = ? for update", ROW, id).stream().findFirst();
    }

    @Override
    public void add(Deck d) {
        jdbc.update("insert into decks (id, course_id, title, created_at) values (?, ?, ?, ?)",
                d.id(), d.courseId(), d.title(), Timestamp.from(d.createdAt()));
    }

    @Override
    public void save(Deck d) {
        jdbc.update("update decks set title = ? where id = ?", d.title(), d.id());
    }

    /** Thẻ và lịch ôn xóa theo bằng {@code on delete cascade}. */
    @Override
    public void deleteDeck(UUID deckId) {
        jdbc.update("delete from decks where id = ?", deckId);
    }

    @Override
    public List<Summary> listByCourse(UUID courseId, UUID userId, Instant now) {
        return jdbc.query("""
                select d.*,
                       (select count(*) from cards c where c.deck_id = d.id) as card_count,
                       (select count(*) from cards c
                          left join review_states s on s.card_id = c.id and s.user_id = ?
                         where c.deck_id = d.id and (s.card_id is null or s.due_at <= ?)) as due_count
                from decks d where d.course_id = ? order by d.created_at, d.id""",
                (row, index) -> new Summary(deck(row), row.getInt("card_count"), row.getInt("due_count")),
                userId, Timestamp.from(now), courseId);
    }

    private static Deck deck(ResultSet row) throws SQLException {
        return Deck.restore(row.getObject("id", UUID.class), row.getObject("course_id", UUID.class),
                row.getString("title"), row.getTimestamp("created_at").toInstant());
    }
}
