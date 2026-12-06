package com.lms.config;

import com.lms.application.api.course.CourseMembershipQuery;
import com.lms.application.api.learning.CourseParticipants;
import com.lms.application.port.flashcard.CardRepository;
import com.lms.application.port.flashcard.DeckRepository;
import com.lms.application.port.flashcard.ReviewStateRepository;
import com.lms.application.query.flashcard.DeckQuery;
import com.lms.application.query.flashcard.ViewDecks;
import com.lms.application.shared.UnitOfWork;
import com.lms.application.usecase.flashcard.CourseAccess;
import com.lms.application.usecase.flashcard.DeckUseCases;
import com.lms.application.usecase.flashcard.ManageDecks;
import com.lms.application.usecase.flashcard.ReviewCard;
import com.lms.application.usecase.flashcard.ReviewCardUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/** Nối port với adapter và khai báo bean use case của module flashcard. */
@Configuration(proxyBeanMethods = false)
class FlashcardConfig {

    @Bean
    ManageDecks manageDecks(DeckRepository decks, CardRepository cards, CourseMembershipQuery memberships,
                            CourseParticipants participants, UnitOfWork unitOfWork, Clock clock) {
        return new DeckUseCases(decks, cards, new CourseAccess(memberships, participants), unitOfWork, clock);
    }

    @Bean
    ViewDecks viewDecks(DeckRepository decks, CardRepository cards, ReviewStateRepository states,
                        CourseMembershipQuery memberships, CourseParticipants participants, Clock clock) {
        return new DeckQuery(decks, cards, states, new CourseAccess(memberships, participants), clock);
    }

    @Bean
    ReviewCard reviewCard(DeckRepository decks, CardRepository cards, ReviewStateRepository states,
                          CourseMembershipQuery memberships, CourseParticipants participants,
                          UnitOfWork unitOfWork, Clock clock) {
        return new ReviewCardUseCase(decks, cards, states, new CourseAccess(memberships, participants),
                unitOfWork, clock);
    }
}
