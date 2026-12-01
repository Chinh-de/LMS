package com.lms.course.infrastructure.persistence;

import com.lms.course.domain.Section;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.UUID;

@Embeddable
record SectionEmbeddable(
        @Column(name = "section_id") UUID sectionId,
        @Column(name = "title") String title,
        @Column(name = "position") int position,
        @Column(name = "deleted") boolean deleted) {

    static SectionEmbeddable from(Section section) {
        return new SectionEmbeddable(section.id(), section.title(), section.position(), section.deleted());
    }

    Section toDomain() {
        return new Section(sectionId, title, position, deleted);
    }
}
