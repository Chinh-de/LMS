package com.lms.application.usecase.course.publication;

import com.lms.domain.course.Course;
import com.lms.kernel.DomainException;

/** Khóa phải có ít nhất một bài. Kiểm tra rẻ nhất nên đứng đầu chuỗi. */
public class HasLessonsCheck extends PublicationCheck {

    @Override
    protected void verify(Course course) {
        if (course.activeLessons().isEmpty()) {
            throw new DomainException("course_empty", "Khóa học chưa có bài học");
        }
    }
}
