package com.lms.domain.course;

import com.lms.domain.course.content.AssetReference;
import com.lms.domain.course.content.LessonTypes;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class LessonReferencesTest {

    private final LessonTypes types = LessonTypes.standard();
    private final UUID id = UUID.randomUUID();

    @Test
    void uploadedVideoReferencesAVideoAsset() {
        var content = types.create("VIDEO", Map.of("source", "UPLOAD", "assetId", id.toString()));

        assertThat(types.assetOf(content)).contains(new AssetReference(id, true));
        assertThat(types.quizOf(content)).isEmpty();
    }

    @Test
    void youtubeVideoReferencesNothing() {
        var content = types.create("VIDEO", Map.of("source", "YOUTUBE", "youtubeId", "dQw4w9WgXcQ"));

        assertThat(types.assetOf(content)).isEmpty();
    }

    @Test
    void documentReferencesANonVideoAsset() {
        var content = types.create("DOCUMENT", Map.of("assetId", id.toString()));

        assertThat(types.assetOf(content)).contains(new AssetReference(id, false));
    }

    @Test
    void quizLessonReferencesItsQuiz() {
        var content = types.create("QUIZ", Map.of("quizId", id.toString()));

        assertThat(types.quizOf(content)).contains(id);
        assertThat(types.assetOf(content)).isEmpty();
    }

    @Test
    void articleReferencesNothing() {
        var content = types.create("ARTICLE", Map.of("markdown", "# Bài 1"));

        assertThat(types.assetOf(content)).isEmpty();
        assertThat(types.quizOf(content)).isEmpty();
    }
}
