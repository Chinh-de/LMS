package com.lms.course.infrastructure.persistence;

import com.lms.course.application.port.CourseRepository;
import com.lms.course.domain.Course;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Repository
class JpaCourseRepository implements CourseRepository {

    private final CourseSpringDataRepository jpa;

    JpaCourseRepository(CourseSpringDataRepository jpa) {
        this.jpa = jpa;
    }

    /** Cần session mở để đọc các collection lazy khi map sang domain. */
    @Override
    @Transactional(readOnly = true)
    public Optional<Course> findById(UUID id) {
        return jpa.findById(id).map(CourseJpaEntity::toDomain);
    }

    @Override
    public void save(Course course) {
        jpa.save(CourseJpaEntity.from(course));
    }
}
