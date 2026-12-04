package com.lms.course.application.query;

import com.lms.course.application.port.CourseRepository;
import com.lms.course.contracts.CourseRole;
import com.lms.course.domain.CoursePermission;
import com.lms.shared.kernel.NotFoundException;

import java.util.UUID;
import java.util.stream.Collectors;

/** Cây khóa đầy đủ cho người soạn. Chỉ giảng viên, trợ giảng được xem vì có nội dung bài nháp. */
public class GetCourseTreeQuery implements GetCourseTree {

    private final CourseRepository courses;

    public GetCourseTreeQuery(CourseRepository courses) {
        this.courses = courses;
    }

    @Override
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
                                l.availableFrom(), l.attachments().stream()
                                        .map(a -> new AttachmentView(a.assetId(), a.name()))
                                        .toList()))
                        .toList()))
                .toList();
        return new CourseTree(course.id(), course.title(), course.status().name(), course.categoryId(),
                // Mã lớp chỉ dành cho người quản lý khóa
                myRole.permissions().contains(CoursePermission.COURSE_MANAGE)
                        ? course.enrollmentCode().orElse(null) : null,
                sections, CourseRole.valueOf(myRole.name()),
                myRole.permissions().stream().map(Enum::name).collect(Collectors.toUnmodifiableSet()),
                course.intro().summary(),
                course.intro().description(), course.intro().coverAssetId(), course.subject());
    }
}
