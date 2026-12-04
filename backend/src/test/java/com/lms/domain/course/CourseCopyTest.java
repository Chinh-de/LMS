package com.lms.domain.course;

import com.lms.domain.course.content.LessonTypes;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CourseCopyTest {

    private final UUID owner = UUID.randomUUID();
    private final UUID assistant = UUID.randomUUID();
    private final UUID newOwner = UUID.randomUUID();

    private Course original() {
        var course = Course.create(UUID.randomUUID(), "Kiến trúc", owner);
        course.assignMember(assistant, MemberRole.ASSISTANT);
        course.categorize(UUID.randomUUID());
        course.requireEnrollmentCode("ABCD2345");
        var section = UUID.randomUUID();
        course.addSection(section, "Chương 1");
        var content = LessonTypes.standard().create("ARTICLE", Map.of("markdown", "x"));
        var kept = UUID.randomUUID();
        var removed = UUID.randomUUID();
        course.addLesson(kept, section, "Giữ", content);
        course.addLesson(removed, section, "Đã xóa", content);
        course.configureLesson(kept, null, List.of(new Attachment(UUID.randomUUID(), "a.pdf")));
        course.removeLesson(removed);
        course.publish();
        return course;
    }

    @Test
    void copyIsAFreshDraftWithNewIdsAndTheSameContent() {
        var source = original();
        var copy = source.copy(UUID.randomUUID(), newOwner);

        assertThat(copy.id()).isNotEqualTo(source.id());
        assertThat(copy.title()).isEqualTo("Kiến trúc (bản sao)");
        assertThat(copy.isPublished()).isFalse();
        assertThat(copy.members()).containsExactly(Map.entry(newOwner, MemberRole.INSTRUCTOR));
        assertThat(copy.enrollmentCode()).isEmpty();
        assertThat(copy.categoryId()).isEqualTo(source.categoryId());
        assertThat(copy.allLessons()).singleElement().satisfies(lesson -> {
            var from = source.activeLessons().getFirst();
            assertThat(lesson.id()).isNotEqualTo(from.id());
            assertThat(lesson.sectionId()).isEqualTo(copy.activeSections().getFirst().id())
                    .isNotEqualTo(from.sectionId());
            assertThat(lesson.content()).isEqualTo(from.content());
            assertThat(lesson.attachments()).isEqualTo(from.attachments());
        });
        assertThat(copy.version()).isNull();
    }

    @Test
    void changingTheCopyLeavesTheOriginalAlone() {
        var source = original();
        var copy = source.copy(UUID.randomUUID(), newOwner);

        copy.addSection(UUID.randomUUID(), "Chương mới");

        assertThat(source.activeSections()).hasSize(1);
    }
}
