package com.lms.infrastructure.persistence.course;

import com.lms.application.port.course.CourseRepository;
import com.lms.domain.course.Course;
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
