package com.lms.course;

import com.lms.course.application.port.CourseRepository;
import com.lms.course.application.query.CourseQueries;
import com.lms.course.application.query.GetCourseTreeQuery;
import com.lms.course.application.usecase.CourseContentUseCases;
import com.lms.course.application.usecase.CreateCourseUseCase;
import com.lms.course.application.usecase.PublishCourseUseCase;
import com.lms.course.domain.content.LessonTypes;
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
    LessonTypes lessonTypes() {
        return LessonTypes.standard();
    }

    @Bean
    CourseContentUseCases courseContentUseCases(CourseRepository courses, UnitOfWork unitOfWork,
                                                LessonTypes lessonTypes) {
        return new CourseContentUseCases(courses, unitOfWork, lessonTypes);
    }

    @Bean
    GetCourseTreeQuery getCourseTreeQuery(CourseRepository courses) {
        return new GetCourseTreeQuery(courses);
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
