package com.lms.course.application.query;

import com.lms.course.application.port.CourseRepository;
import com.lms.course.contracts.CourseEnrollmentPolicy;
import com.lms.course.contracts.CourseMembershipQuery;
import com.lms.course.contracts.CourseOutline;
import com.lms.course.contracts.CourseOutlineQuery;
import com.lms.course.contracts.CourseRole;
import com.lms.course.contracts.LessonRef;
import com.lms.course.domain.Course;
import com.lms.course.domain.MemberRole;
import com.lms.course.domain.Section;
import com.lms.media.contracts.MediaUploadPolicy;

import com.lms.course.contracts.CourseSummaryQuery;
import com.lms.course.contracts.LessonContentQuery;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** Cài đặt các câu hỏi chỉ đọc mà module course công bố cho module khác. */
public class CourseQueries implements CourseOutlineQuery, CourseMembershipQuery,
        CourseEnrollmentPolicy, CourseSummaryQuery, LessonContentQuery, MediaUploadPolicy {

    private final CourseRepository courses;

    public CourseQueries(CourseRepository courses) {
        this.courses = courses;
    }

    @Override
    public Optional<CourseOutline> findPublished(UUID courseId) {
        return courses.findById(courseId)
                .filter(Course::isPublished)
                .map(CourseQueries::toOutline);
    }

    @Override
    public List<CourseSummary> summaries(Collection<UUID> courseIds) {
        // shortcut: mỗi khóa tải một lần, đủ cho một trang tối đa 100 mục; chậm thì thêm truy vấn theo lô
        return courseIds.stream().distinct()
                .flatMap(id -> courses.findById(id).stream())
                .map(course -> new CourseSummary(course.id(), course.title(), course.isPublished()))
                .toList();
    }

    @Override
    public Optional<LessonDetail> findPublishedLesson(UUID courseId, UUID lessonId) {
        return courses.findById(courseId)
                .filter(Course::isPublished)
                .flatMap(course -> course.activeLessons().stream()
                        .filter(l -> l.id().equals(lessonId))
                        .findFirst())
                .map(l -> new LessonDetail(l.id(), l.title(), l.content().type(), l.content().data(),
                        l.attachments().stream()
                                .map(a -> new AttachmentRef(a.assetId(), a.name()))
                                .toList()));
    }

    private static CourseOutline toOutline(Course course) {
        var sectionTitles = course.activeSections().stream()
                .collect(Collectors.toMap(Section::id, Section::title));
        var lessons = course.activeLessons();
        return new CourseOutline(course.id(), IntStream.range(0, lessons.size())
                .mapToObj(index -> {
                    var l = lessons.get(index);
                    return new LessonRef(l.id(), index + 1, l.title(), l.sectionId(),
                            sectionTitles.get(l.sectionId()), l.content().type(), l.availableFrom());
                })
                .toList());
    }

    @Override
    public boolean canUpload(UUID userId, UUID courseId) {
        return roleOf(userId, courseId).filter(role -> role == CourseRole.INSTRUCTOR).isPresent();
    }

    @Override
    public boolean admits(UUID courseId, String code) {
        return courses.findById(courseId).map(course -> course.admits(code)).orElse(false);
    }

    @Override
    public Optional<CourseRole> roleOf(UUID userId, UUID courseId) {
        return courses.findById(courseId)
                .flatMap(course -> course.roleOf(userId))
                .map(CourseQueries::toContract);
    }

    private static CourseRole toContract(MemberRole role) {
        return switch (role) {
            case INSTRUCTOR -> CourseRole.INSTRUCTOR;
            case ASSISTANT -> CourseRole.ASSISTANT;
        };
    }
}
