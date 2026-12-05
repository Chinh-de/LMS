package com.lms.application.usecase.course.publication;

import com.lms.domain.course.Course;
import com.lms.domain.course.content.LessonTypes;
import com.lms.kernel.DomainException;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PublicationChainTest {

    private final LessonTypes types = LessonTypes.standard();
    private final UUID readyQuiz = UUID.randomUUID();
    private final UUID thinQuiz = UUID.randomUUID();
    private final Set<UUID> ready = Set.of(readyQuiz);

    private PublicationCheck chain() {
        return new HasLessonsCheck().then(new QuizzesReadyCheck(types, ready::contains));
    }

    @Test
    void anEmptyCourseStopsAtTheFirstLink() {
        var checked = new ArrayList<String>();
        var spy = new PublicationCheck() {
            @Override
            protected void verify(Course course) {
                checked.add("quiz");
            }
        };

        assertCode(() -> new HasLessonsCheck().then(spy).check(course()), "course_empty");
        assertThat(checked).isEmpty();
    }

    @Test
    void aQuizThatCannotBuildAPaperBlocksPublishing() {
        var course = courseWithQuiz("Kiểm tra giữa kỳ", thinQuiz);

        assertThatThrownBy(() -> chain().check(course))
                .isInstanceOfSatisfying(DomainException.class, e -> {
                    assertThat(e.code()).isEqualTo("quiz_not_ready");
                    assertThat(e.getMessage()).contains("Kiểm tra giữa kỳ");
                });
    }

    @Test
    void aVideoStillProcessingBlocksPublishing() {
        var processing = UUID.randomUUID();
        var course = course();
        var section = UUID.randomUUID();
        course.addSection(section, "Chương 1");
        course.addLesson(UUID.randomUUID(), section, "Bài giảng 1",
                types.create("VIDEO", Map.of("source", "UPLOAD", "assetId", processing.toString())));
        course.addLesson(UUID.randomUUID(), section, "Video YouTube",
                types.create("VIDEO", Map.of("source", "YOUTUBE", "youtubeId", "dQw4w9WgXcQ")));
        var check = new VideosReadyCheck(types, id -> !id.equals(processing));

        assertThatThrownBy(() -> check.check(course))
                .isInstanceOfSatisfying(DomainException.class, e -> {
                    assertThat(e.code()).isEqualTo("video_not_ready");
                    assertThat(e.getMessage()).contains("Bài giảng 1");
                });
    }

    @Test
    void aCourseWithReadyQuizzesPasses() {
        assertThatCode(() -> chain().check(courseWithQuiz("Kiểm tra", readyQuiz))).doesNotThrowAnyException();
    }

    private Course course() {
        return Course.create(UUID.randomUUID(), "Kiến trúc phần mềm", UUID.randomUUID());
    }

    private Course courseWithQuiz(String title, UUID quizId) {
        var course = course();
        var section = UUID.randomUUID();
        course.addSection(section, "Chương 1");
        course.addLesson(UUID.randomUUID(), section, "Bài đọc", types.create("ARTICLE", Map.of("markdown", "x")));
        course.addLesson(UUID.randomUUID(), section, title, types.create("QUIZ", Map.of("quizId", quizId.toString())));
        return course;
    }

    private static void assertCode(Runnable action, String code) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.code()).isEqualTo(code));
    }
}
