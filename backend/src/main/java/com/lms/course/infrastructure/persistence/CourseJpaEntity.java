package com.lms.course.infrastructure.persistence;

import com.lms.course.domain.Course;
import com.lms.course.domain.CourseStatus;
import com.lms.course.domain.Intro;
import com.lms.course.domain.MemberRole;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "courses", schema = "course")
class CourseJpaEntity {

    @Id
    private UUID id;
    private String title;
    @Enumerated(EnumType.STRING)
    private CourseStatus status;
    @Version
    private Long version;
    @Column(name = "category_id")
    private UUID categoryId;
    @Column(name = "enrollment_code")
    private String enrollmentCode;

    private String subject;
    private String summary;
    private String description;
    @Column(name = "cover_asset_id")
    private UUID coverAssetId;

    @ElementCollection
    @CollectionTable(name = "sections", schema = "course", joinColumns = @JoinColumn(name = "course_id"))
    private Set<SectionEmbeddable> sections = new HashSet<>();

    @ElementCollection
    @CollectionTable(name = "lessons", schema = "course", joinColumns = @JoinColumn(name = "course_id"))
    private Set<LessonEmbeddable> lessons = new HashSet<>();

    @ElementCollection
    @CollectionTable(name = "course_members", schema = "course",
            joinColumns = @JoinColumn(name = "course_id"))
    @MapKeyColumn(name = "user_id")
    @Column(name = "role")
    @Enumerated(EnumType.STRING)
    private Map<UUID, MemberRole> members = new HashMap<>();

    protected CourseJpaEntity() {
    }

    static CourseJpaEntity from(Course course) {
        var entity = new CourseJpaEntity();
        entity.id = course.id();
        entity.title = course.title();
        entity.status = course.status();
        entity.version = course.version();
        entity.categoryId = course.categoryId();
        entity.enrollmentCode = course.enrollmentCode().orElse(null);
        entity.subject = course.subject();
        entity.summary = course.intro().summary();
        entity.description = course.intro().description();
        entity.coverAssetId = course.intro().coverAssetId();
        course.allSections().forEach(section -> entity.sections.add(SectionEmbeddable.from(section)));
        course.allLessons().forEach(lesson -> entity.lessons.add(LessonEmbeddable.from(lesson)));
        entity.members.putAll(course.members());
        return entity;
    }

    Course toDomain() {
        var course = Course.restore(id, title, status,
                sections.stream().map(SectionEmbeddable::toDomain).toList(),
                lessons.stream().map(LessonEmbeddable::toDomain).toList(),
                members, categoryId, enrollmentCode,
                new Intro(summary, description, coverAssetId), version);
        course.assignSubject(subject);
        return course;
    }
}
