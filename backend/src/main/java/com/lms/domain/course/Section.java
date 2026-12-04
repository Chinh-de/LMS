package com.lms.domain.course;

import java.util.UUID;

public record Section(UUID id, String title, int position, boolean deleted) {

    Section renamed(String newTitle) {
        return new Section(id, newTitle, position, deleted);
    }

    Section movedTo(int newPosition) {
        return new Section(id, title, newPosition, deleted);
    }

    Section remove() {
        return new Section(id, title, position, true);
    }
}
