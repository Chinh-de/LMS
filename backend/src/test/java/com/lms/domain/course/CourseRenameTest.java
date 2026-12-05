package com.lms.domain.course;

import com.lms.kernel.DomainException;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CourseRenameTest {

    private final Course course = Course.create(UUID.randomUUID(), "Tên cũ", UUID.randomUUID());

    @Test
    void renameStripsSpaces() {
        course.rename("  Kiến trúc phần mềm  ");

        assertThat(course.title()).isEqualTo("Kiến trúc phần mềm");
    }

    @Test
    void blankOrTooLongTitlesAreRejected() {
        for (var title : new String[]{" ", "a".repeat(201)}) {
            assertThatThrownBy(() -> course.rename(title))
                    .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.code()).isEqualTo("invalid_title"));
        }
        assertThat(course.title()).isEqualTo("Tên cũ");
    }
}
