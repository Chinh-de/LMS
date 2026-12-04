package com.lms.course.application.query;

import com.lms.course.application.port.CourseRepository;
import com.lms.course.domain.Attachment;
import com.lms.course.domain.CoursePermission;
import com.lms.course.domain.MemberRole;
import com.lms.shared.kernel.NotFoundException;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Cây khóa đầy đủ cho người soạn. Chỉ giảng viên, trợ giảng được xem vì có nội dung bài nháp. */
public class GetCourseTreeQuery {

    public record LessonView(UUID id, String title, String type, Map<String, String> data,
                             Instant availableFrom, List<Attachment> attachments) {}

    public record SectionView(UUID id, String title, List<LessonView> lessons) {}

    public record CourseTree(UUID id, String title, String status, UUID categoryId,
                             String enrollmentCode, List<SectionView> sections,
                             MemberRole myRole, Set<CoursePermission> permissions,
                             String summary, String description, UUID coverAssetId, String subject) {}

    private final CourseRepository courses;

    public GetCourseTreeQuery(CourseRepository courses) {
        this.courses = courses;
    }

    public CourseTree execute(UUID actorId, UUID courseId) {
        var course = courses.findById(courseId)
                .orElseThrow(() -> new NotFoundException("course_not_found", "Không tìm thấy khóa học"));
        course.requireStaff(actorId);
        var myRole = course.roleOf(actorId).orElseThrow();
        var lessons = course.activeLessons();
        var sections = course.activeSections().stream()
                .map(section -> new SectionView(section.id(), section.title(), lessons.stream()
                        .filter(l -> l.sectionId().equals(section.id()))
                        .map(l -> new LessonView(l.id(), l.title(), l.content().type(), l.content().data(),
                                l.availableFrom(), l.attachments()))
                        .toList()))
                .toList();
        return new CourseTree(course.id(), course.title(), course.status().name(), course.categoryId(),
                // Mã lớp chỉ dành cho người quản lý khóa
                myRole.permissions().contains(CoursePermission.COURSE_MANAGE)
                        ? course.enrollmentCode().orElse(null) : null,
                sections, myRole, myRole.permissions(), course.intro().summary(),
                course.intro().description(), course.intro().coverAssetId(), course.subject());
    }
}
