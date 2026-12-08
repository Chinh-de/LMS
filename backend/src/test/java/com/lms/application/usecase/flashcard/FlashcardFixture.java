package com.lms.application.usecase.flashcard;

import com.lms.application.api.course.CourseMembershipQuery;
import com.lms.application.api.course.CourseRole;
import com.lms.application.api.learning.CourseParticipants;
import com.lms.application.port.flashcard.InMemoryFlashcardStore;
import com.lms.application.shared.UnitOfWork;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/** Một khóa có giảng viên, trợ giảng, học viên và người ngoài; dùng chung cho test của flashcard. */
public class FlashcardFixture {

    public static final Instant NOW = Instant.parse("2026-12-06T08:00:00Z");

    public final UUID courseId = UUID.randomUUID();
    public final UUID instructor = UUID.randomUUID();
    public final UUID assistant = UUID.randomUUID();
    public final UUID student = UUID.randomUUID();
    public final UUID outsider = UUID.randomUUID();

    public final InMemoryFlashcardStore store = new InMemoryFlashcardStore();
    public final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

    public final UnitOfWork unitOfWork = new UnitOfWork() {
        public <T> T execute(Supplier<T> work) {
            return work.get();
        }
    };

    public final CourseMembershipQuery memberships = (userId, course) -> {
        if (!course.equals(courseId)) {
            return Optional.empty();
        }
        if (userId.equals(instructor)) {
            return Optional.of(CourseRole.INSTRUCTOR);
        }
        return userId.equals(assistant) ? Optional.of(CourseRole.ASSISTANT) : Optional.empty();
    };

    public final CourseParticipants participants = new CourseParticipants() {
        public List<UUID> studentIds(UUID course) {
            return course.equals(courseId) ? List.of(student) : List.of();
        }

        public List<StudentProgress> progress(UUID course) {
            return List.of();
        }

        public List<Instant> enrollmentDates(UUID course) {
            return List.of();
        }

        public boolean canOpenLesson(UUID userId, UUID course, UUID lessonId) {
            return false;
        }
    };

    public final CourseAccess access = new CourseAccess(memberships, participants);

    public ManageDecks manageDecks() {
        return new DeckUseCases(store, store, access, unitOfWork, clock);
    }

    public ReviewCard reviewCard() {
        return new ReviewCardUseCase(store, store, store, access, unitOfWork, clock);
    }
}
