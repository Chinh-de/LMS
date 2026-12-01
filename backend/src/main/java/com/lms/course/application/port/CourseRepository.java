package com.lms.course.application.port;

import com.lms.course.domain.Course;

import java.util.Optional;
import java.util.UUID;

public interface CourseRepository {

    Optional<Course> findById(UUID id);

    void save(Course course);
}
