package com.lms.course;

import com.lms.course.application.port.CourseRepository;
import com.lms.course.application.query.CourseQueries;
import com.lms.course.application.usecase.AddLessonUseCase;
import com.lms.course.application.usecase.CreateCourseUseCase;
import com.lms.course.application.usecase.PublishCourseUseCase;
import com.lms.shared.application.UnitOfWork;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class CourseConfig {

    @Bean
    CreateCourseUseCase createCourseUseCase(CourseRepository courses, UnitOfWork unitOfWork) {
        return new CreateCourseUseCase(courses, unitOfWork);
    }

    @Bean
    AddLessonUseCase addLessonUseCase(CourseRepository courses, UnitOfWork unitOfWork) {
        return new AddLessonUseCase(courses, unitOfWork);
    }

    @Bean
    PublishCourseUseCase publishCourseUseCase(CourseRepository courses, UnitOfWork unitOfWork) {
        return new PublishCourseUseCase(courses, unitOfWork);
    }

    @Bean
    CourseQueries courseQueries(CourseRepository courses) {
        return new CourseQueries(courses);
    }
}
