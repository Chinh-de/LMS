package com.lms.domain.flashcard;

import com.lms.kernel.DomainException;

import java.time.Instant;
import java.util.UUID;

/**
 * Bộ thẻ gắn với một khóa. Thẻ nằm ngoài aggregate (sửa từng thẻ, không nạp cả bộ), nên
 * {@link #requireRoomForCard} nhận số thẻ hiện có.
 */
public class Deck {

    public static final int MAX_TITLE = 200;
    public static final int MAX_CARDS = 200;

    private final UUID id;
    private final UUID courseId;
    private final Instant createdAt;
    private String title;

    private Deck(UUID id, UUID courseId, String title, Instant createdAt) {
        this.id = id;
        this.courseId = courseId;
        this.title = title;
        this.createdAt = createdAt;
    }

    public static Deck create(UUID courseId, String title, Instant now) {
        return new Deck(UUID.randomUUID(), courseId, validTitle(title), now);
    }

    public static Deck restore(UUID id, UUID courseId, String title, Instant createdAt) {
        return new Deck(id, courseId, title, createdAt);
    }

    public void rename(String title) {
        this.title = validTitle(title);
    }

    /** Luật 2: một bộ tối đa {@value #MAX_CARDS} thẻ. */
    public void requireRoomForCard(int cardCount) {
        if (cardCount >= MAX_CARDS) {
            throw new DomainException("deck_full", "Bộ thẻ đã đủ " + MAX_CARDS + " thẻ");
        }
    }

    private static String validTitle(String title) {
        var stripped = title == null ? "" : title.strip();
        if (stripped.isEmpty() || stripped.length() > MAX_TITLE) {
            throw new DomainException("invalid_deck_title", "Tên bộ thẻ dài 1-" + MAX_TITLE + " ký tự");
        }
        return stripped;
    }

    public UUID id() {
        return id;
    }

    public UUID courseId() {
        return courseId;
    }

    public String title() {
        return title;
    }

    public Instant createdAt() {
        return createdAt;
    }
}
