package com.lms.domain.flashcard;

import com.lms.kernel.DomainException;

import java.util.UUID;

/** Thẻ hai mặt trong một bộ thẻ; {@code position} giữ thứ tự lúc thêm. */
public class Card {

    public static final int MAX_FRONT = 500;
    public static final int MAX_BACK = 2000;

    private final UUID id;
    private final UUID deckId;
    private final int position;
    private String front;
    private String back;

    private Card(UUID id, UUID deckId, String front, String back, int position) {
        this.id = id;
        this.deckId = deckId;
        this.front = front;
        this.back = back;
        this.position = position;
    }

    public static Card create(UUID deckId, String front, String back, int position) {
        return new Card(UUID.randomUUID(), deckId, validFront(front), validBack(back), position);
    }

    public static Card restore(UUID id, UUID deckId, String front, String back, int position) {
        return new Card(id, deckId, front, back, position);
    }

    public void revise(String front, String back) {
        var newFront = validFront(front);
        var newBack = validBack(back);
        this.front = newFront;
        this.back = newBack;
    }

    private static String validFront(String front) {
        return valid(front, MAX_FRONT, "invalid_card_front", "Mặt trước");
    }

    private static String validBack(String back) {
        return valid(back, MAX_BACK, "invalid_card_back", "Mặt sau");
    }

    private static String valid(String text, int max, String code, String label) {
        var stripped = text == null ? "" : text.strip();
        if (stripped.isEmpty() || stripped.length() > max) {
            throw new DomainException(code, label + " dài 1-" + max + " ký tự");
        }
        return stripped;
    }

    public UUID id() {
        return id;
    }

    public UUID deckId() {
        return deckId;
    }

    public String front() {
        return front;
    }

    public String back() {
        return back;
    }

    public int position() {
        return position;
    }
}
