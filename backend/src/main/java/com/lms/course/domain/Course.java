package com.lms.course.domain;

import com.lms.shared.kernel.DomainException;
import com.lms.shared.kernel.ForbiddenException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Aggregate root. Bản tối thiểu với danh sách bài phẳng; cây chương bài làm ở plan M1. */
public class Course {

    private final UUID id;
    private final String title;
    private final List<Lesson> lessons;
    private final Map<UUID, MemberRole> members;
    private final Long version;
    private CourseStatus status;

    private Course(UUID id, String title, CourseStatus status, List<Lesson> lessons,
                   Map<UUID, MemberRole> members, Long version) {
        this.id = id;
        this.title = title;
        this.status = status;
        this.lessons = new ArrayList<>(lessons);
        this.lessons.sort(Comparator.comparingInt(Lesson::position));
        this.members = new HashMap<>(members);
        this.version = version;
    }

    public static Course create(UUID id, String title, UUID creatorId) {
        return new Course(id, title, CourseStatus.DRAFT, List.of(),
                Map.of(creatorId, MemberRole.INSTRUCTOR), null);
    }

    public static Course restore(UUID id, String title, CourseStatus status, List<Lesson> lessons,
                                 Map<UUID, MemberRole> members, Long version) {
        return new Course(id, title, status, lessons, members, version);
    }

    public void requireInstructor(UUID userId) {
        if (members.get(userId) != MemberRole.INSTRUCTOR) {
            throw new ForbiddenException("not_instructor", "Chỉ giảng viên của khóa được thực hiện");
        }
    }

    public void addLesson(UUID lessonId, String lessonTitle) {
        lessons.add(new Lesson(lessonId, lessonTitle, lessons.size() + 1));
    }

    public void publish() {
        if (lessons.isEmpty()) {
            throw new DomainException("course_empty", "Khóa học chưa có bài học");
        }
        status = CourseStatus.PUBLISHED;
    }

    public boolean isPublished() {
        return status == CourseStatus.PUBLISHED;
    }

    public Optional<MemberRole> roleOf(UUID userId) {
        return Optional.ofNullable(members.get(userId));
    }

    public UUID id() {
        return id;
    }

    public String title() {
        return title;
    }

    public CourseStatus status() {
        return status;
    }

    public List<Lesson> lessons() {
        return List.copyOf(lessons);
    }

    public Map<UUID, MemberRole> members() {
        return Map.copyOf(members);
    }

    public Long version() {
        return version;
    }
}
