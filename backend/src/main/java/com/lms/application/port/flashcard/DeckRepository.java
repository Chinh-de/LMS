package com.lms.application.port.flashcard;

import com.lms.domain.flashcard.Deck;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DeckRepository {

    /** Một bộ thẻ cùng số thẻ và số thẻ đến hạn của một người, đọc trong một lần để hiển thị danh sách. */
    record Summary(Deck deck, int cardCount, int dueCount) {}

    Optional<Deck> findById(UUID id);

    /** Khóa dòng của bộ thẻ đến hết transaction, để đếm rồi thêm thẻ không vượt giới hạn. */
    Optional<Deck> findForUpdate(UUID id);

    void add(Deck deck);

    void save(Deck deck);

    /** Xóa kèm thẻ và lịch ôn của bộ. */
    void deleteDeck(UUID deckId);

    /** Theo thứ tự tạo; {@code dueCount} tính cho {@code userId} tại {@code now}. */
    List<Summary> listByCourse(UUID courseId, UUID userId, Instant now);
}
