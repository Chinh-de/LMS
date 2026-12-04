package com.lms.application.port.course;

import com.lms.domain.course.Course;

import java.util.Optional;
import java.util.UUID;

public interface CourseRepository {

    Optional<Course> findById(UUID id);

    void save(Course course);
}
