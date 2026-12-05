package com.lms.domain.learning.completion;

import com.lms.kernel.DomainException;
import org.junit.jupiter.api.Test;

import static com.lms.domain.learning.completion.LessonCompletionRules.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LessonCompletionRulesTest {

    @Test
    void videoAndQuizCannotBeMarkedByHand() {
        assertRejected("VIDEO", "video_not_watched");
        assertRejected("QUIZ", "quiz_not_passed");
    }

    @Test
    void articleAndDocumentCanBeMarkedByHand() {
        assertThatCode(() -> of("ARTICLE").requireSelfCompletable()).doesNotThrowAnyException();
        assertThatCode(() -> of("DOCUMENT").requireSelfCompletable()).doesNotThrowAnyException();
    }

    @Test
    void onlyVideoTracksWatchingAndOnlyQuizIsCompletedByQuiz() {
        assertThat(of("VIDEO").tracksWatching()).isTrue();
        assertThat(of("ARTICLE").tracksWatching()).isFalse();
        assertThat(of("QUIZ").completedByQuiz()).isTrue();
        assertThat(of("VIDEO").completedByQuiz()).isFalse();
    }

    @Test
    void unknownTypeIsRejected() {
        assertThatThrownBy(() -> of("X"))
                .isInstanceOfSatisfying(DomainException.class,
                        e -> assertThat(e.code()).isEqualTo("unknown_lesson_type"));
    }

    private static void assertRejected(String type, String code) {
        assertThatThrownBy(() -> of(type).requireSelfCompletable())
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.code()).isEqualTo(code));
    }
}
