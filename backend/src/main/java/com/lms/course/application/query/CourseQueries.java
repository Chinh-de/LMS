package com.lms.course.application.query;

import com.lms.course.application.port.CourseRepository;
import com.lms.course.contracts.CourseMembershipQuery;
import com.lms.course.contracts.CourseOutline;
import com.lms.course.contracts.CourseOutlineQuery;
import com.lms.course.contracts.CourseRole;
import com.lms.course.contracts.LessonRef;
import com.lms.course.domain.Course;
import com.lms.course.domain.MemberRole;

import java.util.Optional;
import java.util.UUID;

/** Cài đặt các câu hỏi chỉ đọc mà module course công bố cho module khác. */
public class CourseQueries implements CourseOutlineQuery, CourseMembershipQuery {

    private final CourseRepository courses;

    public CourseQueries(CourseRepository courses) {
        this.courses = courses;
    }

    @Override
    public Optional<CourseOutline> findPublished(UUID courseId) {
        return courses.findById(courseId)
                .filter(Course::isPublished)
                .map(course -> new CourseOutline(course.id(), course.lessons().stream()
                        .map(l -> new LessonRef(l.id(), l.position(), l.title()))
                        .toList()));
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
