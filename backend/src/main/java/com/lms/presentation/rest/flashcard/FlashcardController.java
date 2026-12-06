package com.lms.presentation.rest.flashcard;

import com.lms.application.api.identity.CurrentUserProvider;
import com.lms.application.query.flashcard.ViewDecks;
import com.lms.application.usecase.flashcard.ManageDecks;
import com.lms.application.usecase.flashcard.ReviewCard;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Bộ thẻ, thẻ và ôn thẻ; quyền theo khóa và độ dài nội dung kiểm tra trong use case. */
@RestController
@RequestMapping("/api/v1")
class FlashcardController {

    record DeckRequest(@NotNull String title) {}

    record CardRequest(@NotNull String front, @NotNull String back) {}

    record ReviewRequest(@NotNull Boolean remembered) {}

    /** {@code dueCount} là số thẻ đến hạn của người gọi. */
    record DeckSummaryResponse(UUID id, String title, int cardCount, int dueCount) {}

    record DeckResponse(UUID id, UUID courseId, String title, int cardCount) {}

    record CardResponse(UUID id, String front, String back) {}

    record DueCardResponse(UUID id, String front, String back, int box) {}

    record ReviewResponse(int box, Instant dueAt) {}

    private final ManageDecks manage;
    private final ViewDecks view;
    private final ReviewCard review;
    private final CurrentUserProvider currentUser;

    FlashcardController(ManageDecks manage, ViewDecks view, ReviewCard review, CurrentUserProvider currentUser) {
        this.manage = manage;
        this.view = view;
        this.review = review;
        this.currentUser = currentUser;
    }

    @GetMapping("/courses/{courseId}/decks")
    List<DeckSummaryResponse> decks(@PathVariable UUID courseId) {
        return view.decks(actor(), courseId).stream()
                .map(d -> new DeckSummaryResponse(d.id(), d.title(), d.cardCount(), d.dueCount()))
                .toList();
    }

    @PostMapping("/courses/{courseId}/decks")
    @ResponseStatus(HttpStatus.CREATED)
    DeckResponse createDeck(@PathVariable UUID courseId, @Valid @RequestBody DeckRequest request) {
        return response(manage.createDeck(actor(), courseId, request.title()));
    }

    @PutMapping("/decks/{deckId}")
    DeckResponse renameDeck(@PathVariable UUID deckId, @Valid @RequestBody DeckRequest request) {
        return response(manage.renameDeck(actor(), deckId, request.title()));
    }

    @DeleteMapping("/decks/{deckId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteDeck(@PathVariable UUID deckId) {
        manage.deleteDeck(actor(), deckId);
    }

    @GetMapping("/decks/{deckId}/cards")
    List<CardResponse> cards(@PathVariable UUID deckId) {
        return view.cards(actor(), deckId).stream()
                .map(c -> new CardResponse(c.id(), c.front(), c.back()))
                .toList();
    }

    @PostMapping("/decks/{deckId}/cards")
    @ResponseStatus(HttpStatus.CREATED)
    CardResponse addCard(@PathVariable UUID deckId, @Valid @RequestBody CardRequest request) {
        return response(manage.addCard(actor(), deckId, request.front(), request.back()));
    }

    @PutMapping("/cards/{cardId}")
    CardResponse editCard(@PathVariable UUID cardId, @Valid @RequestBody CardRequest request) {
        return response(manage.editCard(actor(), cardId, request.front(), request.back()));
    }

    @DeleteMapping("/cards/{cardId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteCard(@PathVariable UUID cardId) {
        manage.deleteCard(actor(), cardId);
    }

    @GetMapping("/decks/{deckId}/due")
    List<DueCardResponse> due(@PathVariable UUID deckId) {
        return view.due(actor(), deckId).stream()
                .map(d -> new DueCardResponse(d.id(), d.front(), d.back(), d.box()))
                .toList();
    }

    @PostMapping("/cards/{cardId}/review")
    ReviewResponse review(@PathVariable UUID cardId, @Valid @RequestBody ReviewRequest request) {
        var result = review.execute(actor(), cardId, request.remembered());
        return new ReviewResponse(result.box(), result.dueAt());
    }

    private UUID actor() {
        return currentUser.require().id();
    }

    private static DeckResponse response(ManageDecks.DeckView deck) {
        return new DeckResponse(deck.id(), deck.courseId(), deck.title(), deck.cardCount());
    }

    private static CardResponse response(ManageDecks.CardView card) {
        return new CardResponse(card.id(), card.front(), card.back());
    }
}
