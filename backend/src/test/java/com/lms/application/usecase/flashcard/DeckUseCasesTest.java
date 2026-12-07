package com.lms.application.usecase.flashcard;

import com.lms.domain.flashcard.Card;
import com.lms.kernel.DomainException;
import com.lms.kernel.ForbiddenException;
import com.lms.kernel.NotFoundException;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Luật 1: người quản lý khóa tạo, sửa, xóa bộ thẻ và thẻ. Luật 2: giới hạn độ dài và số thẻ. */
class DeckUseCasesTest {

    private final FlashcardFixture f = new FlashcardFixture();
    private final ManageDecks decks = f.manageDecks();

    @Test
    void instructorCreatesDeck() {
        var deck = decks.createDeck(f.instructor, f.courseId, " Từ vựng ");

        assertThat(deck.courseId()).isEqualTo(f.courseId);
        assertThat(deck.title()).isEqualTo("Từ vựng");
        assertThat(deck.cardCount()).isZero();
        assertThat(f.store.findById(deck.id()).orElseThrow().createdAt()).isEqualTo(FlashcardFixture.NOW);
    }

    @Test
    void onlyInstructorManagesDecks() {
        for (var actor : new UUID[] {f.assistant, f.student, f.outsider}) {
            assertThatThrownBy(() -> decks.createDeck(actor, f.courseId, "Bộ thẻ"))
                    .isInstanceOf(ForbiddenException.class)
                    .extracting("code").isEqualTo("not_course_manager");
        }
    }

    @Test
    void instructorOfAnotherCourseCannotCreate() {
        assertThatThrownBy(() -> decks.createDeck(f.instructor, UUID.randomUUID(), "Bộ thẻ"))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void instructorRenamesDeck() {
        var deck = decks.createDeck(f.instructor, f.courseId, "Cũ");
        decks.addCard(f.instructor, deck.id(), "a", "b");

        var renamed = decks.renameDeck(f.instructor, deck.id(), "Mới");

        assertThat(renamed.title()).isEqualTo("Mới");
        assertThat(renamed.cardCount()).isEqualTo(1);
        assertThat(f.store.findById(deck.id()).orElseThrow().title()).isEqualTo("Mới");
    }

    @Test
    void studentCannotRenameOrDeleteDeck() {
        var deck = decks.createDeck(f.instructor, f.courseId, "Bộ thẻ");

        assertThatThrownBy(() -> decks.renameDeck(f.student, deck.id(), "Đổi"))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> decks.deleteDeck(f.assistant, deck.id()))
                .isInstanceOf(ForbiddenException.class);
        assertThat(f.store.findById(deck.id())).isPresent();
    }

    @Test
    void deletingDeckRemovesItsCards() {
        var deck = decks.createDeck(f.instructor, f.courseId, "Bộ thẻ");
        decks.addCard(f.instructor, deck.id(), "a", "b");

        decks.deleteDeck(f.instructor, deck.id());

        assertThat(f.store.findById(deck.id())).isEmpty();
        assertThat(f.store.listByDeck(deck.id())).isEmpty();
    }

    @Test
    void unknownDeckIsNotFound() {
        assertThatThrownBy(() -> decks.renameDeck(f.instructor, UUID.randomUUID(), "x"))
                .isInstanceOf(NotFoundException.class)
                .extracting("code").isEqualTo("deck_not_found");
        assertThatThrownBy(() -> decks.deleteDeck(f.instructor, UUID.randomUUID()))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> decks.addCard(f.instructor, UUID.randomUUID(), "a", "b"))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void instructorAddsCardsInOrder() {
        var deck = decks.createDeck(f.instructor, f.courseId, "Bộ thẻ");

        var first = decks.addCard(f.instructor, deck.id(), " apple ", " quả táo ");
        var second = decks.addCard(f.instructor, deck.id(), "pear", "quả lê");

        assertThat(first.front()).isEqualTo("apple");
        assertThat(first.back()).isEqualTo("quả táo");
        assertThat(first.deckId()).isEqualTo(deck.id());
        assertThat(f.store.listByDeck(deck.id())).extracting(Card::id).containsExactly(first.id(), second.id());
    }

    @Test
    void studentCannotAddCard() {
        var deck = decks.createDeck(f.instructor, f.courseId, "Bộ thẻ");

        assertThatThrownBy(() -> decks.addCard(f.student, deck.id(), "a", "b"))
                .isInstanceOf(ForbiddenException.class);
        assertThat(f.store.countByDeck(deck.id())).isZero();
    }

    @Test
    void deckRejectsCardTwoHundredAndOne() {
        var deck = decks.createDeck(f.instructor, f.courseId, "Bộ thẻ");
        for (int i = 0; i < 200; i++) {
            decks.addCard(f.instructor, deck.id(), "mặt trước " + i, "mặt sau");
        }

        assertThatThrownBy(() -> decks.addCard(f.instructor, deck.id(), "thừa", "thừa"))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo("deck_full");
        assertThat(f.store.countByDeck(deck.id())).isEqualTo(200);
    }

    @Test
    void invalidCardIsRejected() {
        var deck = decks.createDeck(f.instructor, f.courseId, "Bộ thẻ");

        assertThatThrownBy(() -> decks.addCard(f.instructor, deck.id(), "a".repeat(501), "b"))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo("invalid_card_front");
    }

    @Test
    void instructorEditsAndDeletesCard() {
        var deck = decks.createDeck(f.instructor, f.courseId, "Bộ thẻ");
        var card = decks.addCard(f.instructor, deck.id(), "cat", "con mèo");

        var edited = decks.editCard(f.instructor, card.id(), "dog", "con chó");

        assertThat(edited.front()).isEqualTo("dog");
        assertThat(f.store.findCard(card.id()).orElseThrow().back()).isEqualTo("con chó");

        decks.deleteCard(f.instructor, card.id());

        assertThat(f.store.findCard(card.id())).isEmpty();
    }

    @Test
    void studentCannotEditOrDeleteCard() {
        var deck = decks.createDeck(f.instructor, f.courseId, "Bộ thẻ");
        var card = decks.addCard(f.instructor, deck.id(), "cat", "con mèo");

        assertThatThrownBy(() -> decks.editCard(f.student, card.id(), "x", "y"))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> decks.deleteCard(f.outsider, card.id()))
                .isInstanceOf(ForbiddenException.class);
        assertThat(f.store.findCard(card.id()).orElseThrow().front()).isEqualTo("cat");
    }

    @Test
    void unknownCardIsNotFound() {
        assertThatThrownBy(() -> decks.editCard(f.instructor, UUID.randomUUID(), "a", "b"))
                .isInstanceOf(NotFoundException.class)
                .extracting("code").isEqualTo("card_not_found");
        assertThatThrownBy(() -> decks.deleteCard(f.instructor, UUID.randomUUID()))
                .isInstanceOf(NotFoundException.class);
    }
}
