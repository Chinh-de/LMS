package com.lms.it.flashcard;

import com.lms.TestcontainersConfiguration;
import com.lms.application.port.flashcard.ReviewStateRepository;
import com.lms.application.query.flashcard.ViewDecks;
import com.lms.application.usecase.flashcard.ManageDecks;
import com.lms.application.usecase.flashcard.ReviewCard;
import com.lms.domain.flashcard.ReviewState;
import com.lms.kernel.ConflictException;
import com.lms.kernel.DomainException;
import com.lms.kernel.ForbiddenException;
import com.lms.support.ApiTestClient;
import com.lms.support.CourseFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.context.WebApplicationContext;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class FlashcardPersistenceIT {

    @Autowired WebApplicationContext context;
    @Autowired ManageDecks manage;
    @Autowired ViewDecks view;
    @Autowired ReviewCard review;
    @Autowired ReviewStateRepository states;
    @Autowired JdbcTemplate jdbc;

    private record Course(UUID id, UUID instructor, UUID student, UUID outsider) {}

    private Course course() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var student = api.newStudent();
        var fixture = CourseFixture.published(api, teacher, 1);
        api.post("/api/v1/courses/" + fixture.courseId() + "/enrollments", student.token(), null)
                .andExpect(status().isCreated());
        return new Course(UUID.fromString(fixture.courseId()), teacher.id(), student.id(), api.newStudent().id());
    }

    @Test
    void decksAndCardsAreStoredAndReadByParticipants() throws Exception {
        var c = course();
        var deck = manage.createDeck(c.instructor(), c.id(), "Từ vựng");
        var first = manage.addCard(c.instructor(), deck.id(), "apple", "quả táo");
        var second = manage.addCard(c.instructor(), deck.id(), "pear", "quả lê");
        manage.renameDeck(c.instructor(), deck.id(), "Từ vựng bài 1");
        manage.editCard(c.instructor(), second.id(), "pear", "quả lê xanh");

        assertThat(view.decks(c.student(), c.id()))
                .containsExactly(new ViewDecks.DeckItem(deck.id(), "Từ vựng bài 1", 2, 2));
        assertThat(view.cards(c.student(), deck.id())).containsExactly(
                new ViewDecks.CardItem(first.id(), "apple", "quả táo"),
                new ViewDecks.CardItem(second.id(), "pear", "quả lê xanh"));
        assertThatThrownBy(() -> view.cards(c.outsider(), deck.id())).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> manage.addCard(c.student(), deck.id(), "x", "y"))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void reviewScheduleIsStoredPerPerson() throws Exception {
        var c = course();
        var deck = manage.createDeck(c.instructor(), c.id(), "Bộ thẻ");
        var first = manage.addCard(c.instructor(), deck.id(), "apple", "quả táo");
        var second = manage.addCard(c.instructor(), deck.id(), "pear", "quả lê");

        var result = review.execute(c.student(), first.id(), true);

        assertThat(result.box()).isEqualTo(2);
        assertThat(states.find(c.student(), first.id()).orElseThrow().dueAt())
                .isCloseTo(result.dueAt(), within(1, ChronoUnit.MILLIS));
        assertThat(view.due(c.student(), deck.id()))
                .containsExactly(new ViewDecks.DueItem(second.id(), "pear", "quả lê", 1));
        assertThat(view.decks(c.student(), c.id())).extracting(ViewDecks.DeckItem::dueCount).containsExactly(1);
        assertThat(view.due(c.instructor(), deck.id())).hasSize(2);
        assertThatThrownBy(() -> review.execute(c.student(), first.id(), false))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo("card_not_due");
    }

    @Test
    void concurrentFirstReviewsOfTheSameCardDoNotOverwrite() throws Exception {
        var c = course();
        var deck = manage.createDeck(c.instructor(), c.id(), "Bộ thẻ");
        var card = manage.addCard(c.instructor(), deck.id(), "apple", "quả táo");
        var now = Instant.now();
        var a = ReviewState.unreviewed(c.student(), card.id(), now);
        var b = ReviewState.unreviewed(c.student(), card.id(), now);
        a.record(true, now);
        b.record(false, now);

        states.save(a);

        assertThatThrownBy(() -> states.save(b)).isInstanceOf(ConflictException.class);
        var stored = states.find(c.student(), card.id()).orElseThrow();
        assertThat(stored.box()).isEqualTo(2);
        assertThatThrownBy(() -> states.save(ReviewState.restore(c.student(), card.id(), 1, now, 99L)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void deletingCardsAndDecksRemovesTheirSchedules() throws Exception {
        var c = course();
        var deck = manage.createDeck(c.instructor(), c.id(), "Bộ thẻ");
        var first = manage.addCard(c.instructor(), deck.id(), "apple", "quả táo");
        var second = manage.addCard(c.instructor(), deck.id(), "pear", "quả lê");
        review.execute(c.student(), first.id(), true);
        review.execute(c.student(), second.id(), true);

        manage.deleteCard(c.instructor(), first.id());

        assertThat(view.cards(c.student(), deck.id())).extracting(ViewDecks.CardItem::id)
                .containsExactly(second.id());
        assertThat(states.find(c.student(), first.id())).isEmpty();

        manage.deleteDeck(c.instructor(), deck.id());

        assertThat(view.decks(c.student(), c.id())).isEmpty();
        assertThat(jdbc.queryForObject("select count(*) from review_states where card_id = ?", Integer.class,
                second.id())).isZero();
    }
}
