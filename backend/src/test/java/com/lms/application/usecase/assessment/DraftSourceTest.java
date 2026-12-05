package com.lms.application.usecase.assessment;

import com.lms.application.api.course.CourseRole;
import com.lms.application.api.media.DocumentTextQuery;
import com.lms.application.api.media.MediaAssetQuery;
import com.lms.application.shared.TextGenerator;
import com.lms.application.usecase.assessment.ManageQuestionBank.Difficulty;
import com.lms.kernel.DomainException;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DraftSourceTest {

    private final UUID teacher = UUID.randomUUID();
    private final UUID course = UUID.randomUUID();
    private final UUID otherCourse = UUID.randomUUID();
    private final Map<UUID, MediaAssetQuery.AssetInfo> assets = new HashMap<>();
    private final Map<UUID, String> texts = new HashMap<>();
    private final FakeAi ai = new FakeAi();
    private final DraftQuestionsUseCase useCase = new DraftQuestionsUseCase(
            (user, courseId) -> user.equals(teacher) && courseId.equals(course)
                    ? Optional.of(CourseRole.INSTRUCTOR) : Optional.empty(),
            ai, id -> Optional.ofNullable(assets.get(id)), id -> texts.get(id));

    @Test
    void textFromTheCoursesPdfIsSentToTheAi() {
        var pdf = pdf(course, "Nội dung chương 1");

        useCase.execute(command("", List.of(pdf)));

        assertThat(ai.material).contains("Nội dung chương 1");
    }

    @Test
    void filesOfAnotherCourseOrNotDocumentsAreRejected() {
        var foreign = pdf(otherCourse, "x");
        var video = UUID.randomUUID();
        assets.put(video, new MediaAssetQuery.AssetInfo(course, true, false, true, teacher));
        var notReady = UUID.randomUUID();
        assets.put(notReady, new MediaAssetQuery.AssetInfo(course, false, false, false, teacher));

        for (var id : List.of(foreign, video, notReady, UUID.randomUUID())) {
            assertCode(() -> useCase.execute(command("", List.of(id))), "asset_not_usable");
        }
        assertThat(ai.material).isNull();
    }

    @Test
    void sourceMustBeGivenAndShortEnough() {
        assertCode(() -> useCase.execute(command(" ", List.of())), "source_required");
        var long1 = pdf(course, "a".repeat(15_000));
        var long2 = pdf(course, "b".repeat(6_000));
        assertThatThrownBy(() -> useCase.execute(command("", List.of(long1, long2))))
                .isInstanceOfSatisfying(DomainException.class, e -> {
                    assertThat(e.code()).isEqualTo("source_too_long");
                    assertThat(e.getMessage()).contains("21");
                });
        assertThat(ai.material).isNull();
    }

    private UUID pdf(UUID owner, String text) {
        var id = UUID.randomUUID();
        assets.put(id, new MediaAssetQuery.AssetInfo(owner, false, false, true, teacher));
        texts.put(id, text);
        return id;
    }

    private DraftQuestions.Command command(String sourceText, List<UUID> assetIds) {
        return new DraftQuestions.Command(teacher, course, "MVC", Difficulty.EASY, 1, sourceText, assetIds);
    }

    private static void assertCode(Runnable action, String code) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.code()).isEqualTo(code));
    }

    private static final class FakeAi implements TextGenerator {
        String material;

        @Override
        public boolean available() {
            return true;
        }

        @Override
        public String generate(Request request) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Map<String, Object> generateObject(Request request, Map<String, Object> jsonSchema) {
            material = request.material();
            return Map.of("questions", List.of(Map.of("type", "TRUE_FALSE", "text", "MVC là mẫu kiến trúc?",
                    "options", List.of(Map.of("text", "Đúng", "correct", true), Map.of("text", "Sai", "correct", false)),
                    "acceptedAnswers", List.of())));
        }
    }
}
