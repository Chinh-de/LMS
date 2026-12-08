package com.lms.domain.flashcard;

import com.lms.kernel.DomainException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DeckTest {

    private static final Instant NOW = Instant.parse("2026-12-06T08:00:00Z");
    private final UUID courseId = UUID.randomUUID();

    @Test
    void createsDeckWithTrimmedTitle() {
        var deck = Deck.create(courseId, "  Từ vựng bài 1  ", NOW);

        assertThat(deck.id()).isNotNull();
        assertThat(deck.courseId()).isEqualTo(courseId);
        assertThat(deck.title()).isEqualTo("Từ vựng bài 1");
        assertThat(deck.createdAt()).isEqualTo(NOW);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void rejectsBlankTitle(String title) {
        assertThatThrownBy(() -> Deck.create(courseId, title, NOW))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo("invalid_deck_title");
    }

    @Test
    void rejectsMissingOrTooLongTitle() {
        assertThatThrownBy(() -> Deck.create(courseId, null, NOW))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo("invalid_deck_title");
        assertThatThrownBy(() -> Deck.create(courseId, "a".repeat(201), NOW))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo("invalid_deck_title");
        assertThat(Deck.create(courseId, "a".repeat(200), NOW).title()).hasSize(200);
    }

    @Test
    void renameValidatesTitle() {
        var deck = Deck.create(courseId, "Cũ", NOW);

        deck.rename(" Mới ");

        assertThat(deck.title()).isEqualTo("Mới");
        assertThatThrownBy(() -> deck.rename(" "))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo("invalid_deck_title");
    }

    // Luật 2: bộ thẻ tối đa 200 thẻ

    @Test
    void deckHoldsAtMostTwoHundredCards() {
        var deck = Deck.create(courseId, "Bộ thẻ", NOW);

        assertThatCode(() -> deck.requireRoomForCard(199)).doesNotThrowAnyException();
        assertThatThrownBy(() -> deck.requireRoomForCard(200))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo("deck_full");
    }
}
