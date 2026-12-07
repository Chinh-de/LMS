package com.lms.domain.flashcard;

import com.lms.kernel.DomainException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Luật 2: mặt trước 1-500 ký tự, mặt sau 1-2000. */
class CardTest {

    private final UUID deckId = UUID.randomUUID();

    @Test
    void createsCardWithTrimmedSides() {
        var card = Card.create(deckId, " apple ", " quả táo ", 3);

        assertThat(card.id()).isNotNull();
        assertThat(card.deckId()).isEqualTo(deckId);
        assertThat(card.front()).isEqualTo("apple");
        assertThat(card.back()).isEqualTo("quả táo");
        assertThat(card.position()).isEqualTo(3);
    }

    @Test
    void acceptsSidesAtTheLimit() {
        var card = Card.create(deckId, "a".repeat(500), "b".repeat(2000), 0);

        assertThat(card.front()).hasSize(500);
        assertThat(card.back()).hasSize(2000);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  "})
    void rejectsBlankFront(String front) {
        assertThatThrownBy(() -> Card.create(deckId, front, "mặt sau", 0))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo("invalid_card_front");
    }

    @Test
    void rejectsMissingOrTooLongFront() {
        assertThatThrownBy(() -> Card.create(deckId, null, "mặt sau", 0))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo("invalid_card_front");
        assertThatThrownBy(() -> Card.create(deckId, "a".repeat(501), "mặt sau", 0))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo("invalid_card_front");
    }

    @Test
    void rejectsBlankMissingOrTooLongBack() {
        assertThatThrownBy(() -> Card.create(deckId, "mặt trước", " ", 0))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo("invalid_card_back");
        assertThatThrownBy(() -> Card.create(deckId, "mặt trước", null, 0))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo("invalid_card_back");
        assertThatThrownBy(() -> Card.create(deckId, "mặt trước", "b".repeat(2001), 0))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo("invalid_card_back");
    }

    @Test
    void reviseReplacesBothSidesAndKeepsPosition() {
        var card = Card.create(deckId, "cat", "con mèo", 2);

        card.revise("dog", "con chó");

        assertThat(card.front()).isEqualTo("dog");
        assertThat(card.back()).isEqualTo("con chó");
        assertThat(card.position()).isEqualTo(2);
        assertThatThrownBy(() -> card.revise("", "x"))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo("invalid_card_front");
    }
}
