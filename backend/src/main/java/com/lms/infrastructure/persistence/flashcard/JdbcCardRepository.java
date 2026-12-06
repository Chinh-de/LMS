package com.lms.infrastructure.persistence.flashcard;

import com.lms.application.port.flashcard.CardRepository;
import com.lms.domain.flashcard.Card;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
class JdbcCardRepository implements CardRepository {

    private static final RowMapper<Card> ROW = (row, index) -> card(row);

    private final JdbcTemplate jdbc;

    JdbcCardRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Card> findCard(UUID id) {
        return jdbc.query("select * from cards where id = ?", ROW, id).stream().findFirst();
    }

    @Override
    public List<Card> listByDeck(UUID deckId) {
        return jdbc.query("select * from cards where deck_id = ? order by position", ROW, deckId);
    }

    @Override
    public int countByDeck(UUID deckId) {
        return jdbc.queryForObject("select count(*) from cards where deck_id = ?", Integer.class, deckId);
    }

    @Override
    public int nextPosition(UUID deckId) {
        return jdbc.queryForObject("select coalesce(max(position) + 1, 0) from cards where deck_id = ?",
                Integer.class, deckId);
    }

    @Override
    public void add(Card c) {
        jdbc.update("insert into cards (id, deck_id, front, back, position) values (?, ?, ?, ?, ?)",
                c.id(), c.deckId(), c.front(), c.back(), c.position());
    }

    @Override
    public void save(Card c) {
        jdbc.update("update cards set front = ?, back = ? where id = ?", c.front(), c.back(), c.id());
    }

    /** Lịch ôn của thẻ xóa theo bằng {@code on delete cascade}. */
    @Override
    public void deleteCard(UUID cardId) {
        jdbc.update("delete from cards where id = ?", cardId);
    }

    static Card card(ResultSet row) throws SQLException {
        return Card.restore(row.getObject("id", UUID.class), row.getObject("deck_id", UUID.class),
                row.getString("front"), row.getString("back"), row.getInt("position"));
    }
}
