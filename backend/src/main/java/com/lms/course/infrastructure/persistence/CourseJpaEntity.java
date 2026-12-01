package com.lms.course.infrastructure.persistence;

import com.lms.course.domain.Course;
import com.lms.course.domain.CourseStatus;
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
import java.util.List;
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
        course.lessons().forEach(lesson -> entity.lessons.add(LessonEmbeddable.from(lesson)));
        entity.members.putAll(course.members());
        return entity;
    }

    Course toDomain() {
        List<com.lms.course.domain.Lesson> domainLessons =
                lessons.stream().map(LessonEmbeddable::toDomain).toList();
        return Course.restore(id, title, status, domainLessons, members, version);
    }
}
