package com.lms.course;

import com.lms.course.application.port.AssetUsage;
import com.lms.course.contracts.QuizCatalog;
import com.lms.course.application.port.CategoryStore;
import com.lms.course.application.port.CourseRepository;
import com.lms.course.application.query.CourseQueries;
import com.lms.course.application.query.ListCourseRoles;
import com.lms.course.application.query.ListCourseRolesQuery;
import com.lms.course.application.query.ListManagedCourses;
import com.lms.course.application.query.ListManagedCoursesQuery;
import com.lms.course.application.query.PublicCourseQuery;
import com.lms.course.application.query.BrowsePublicCourses;
import com.lms.course.application.port.CourseCatalog;
import com.lms.media.contracts.PublicImageLinks;
import com.lms.course.application.query.AssetAudienceQueries;
import com.lms.course.application.query.GetCourseTreeQuery;
import com.lms.course.application.query.GetCourseTree;
import com.lms.course.application.usecase.CategoryUseCases;
import com.lms.course.application.usecase.ManageCategories;
import com.lms.course.application.usecase.CourseContentUseCases;
import com.lms.course.application.usecase.EditCourseContent;
import com.lms.course.application.usecase.CourseSettingsUseCases;
import com.lms.course.application.usecase.ConfigureCourse;
import com.lms.course.application.usecase.LessonAssets;
import com.lms.course.application.usecase.CourseMemberUseCases;
import com.lms.course.application.usecase.ManageCourseMembers;
import com.lms.course.application.usecase.CreateCourseUseCase;
import com.lms.course.application.usecase.CreateCourse;
import com.lms.course.application.usecase.CourseVisibilityUseCases;
import com.lms.course.application.usecase.ChangeCourseVisibility;
import com.lms.course.application.usecase.OutlineChanges;
import com.lms.course.domain.content.LessonTypes;
import com.lms.identity.contracts.UserDirectory;
import com.lms.identity.contracts.UserPermissions;
import com.lms.media.contracts.MediaAssetQuery;
import com.lms.shared.application.EventPublisher;
import com.lms.shared.application.UnitOfWork;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration(proxyBeanMethods = false)
class CourseConfig {

    @Bean
    CreateCourse createCourseUseCase(CourseRepository courses, UnitOfWork unitOfWork,
                                            UserPermissions permissions) {
        return new CreateCourseUseCase(courses, unitOfWork, permissions);
    }

    @Bean
    LessonTypes lessonTypes() {
        return LessonTypes.standard();
    }

    @Bean
    EditCourseContent courseContentUseCases(CourseRepository courses, UnitOfWork unitOfWork,
                                                LessonTypes lessonTypes, OutlineChanges changes,
                                                MediaAssetQuery assets, QuizCatalog quizzes) {
        return new CourseContentUseCases(courses, unitOfWork, lessonTypes, changes,
                new LessonAssets(courses, assets, quizzes));
    }

    @Bean
    ManageCourseMembers courseMemberUseCases(CourseRepository courses, UnitOfWork unitOfWork,
                                              UserDirectory directory, UserPermissions permissions) {
        return new CourseMemberUseCases(courses, unitOfWork, directory, permissions);
    }

    @Bean
    BrowsePublicCourses publicCourseQuery(CourseCatalog catalog, CourseRepository courses,
                                        CategoryStore categories, UserDirectory users,
                                        PublicImageLinks images) {
        return new PublicCourseQuery(catalog, courses, categories, users, images);
    }

    @Bean
    ManageCategories categoryUseCases(CategoryStore categories, UserPermissions permissions,
                                      UnitOfWork unitOfWork, EventPublisher publisher, Clock clock) {
        return new CategoryUseCases(categories, permissions, unitOfWork, publisher, clock);
    }

    @Bean
    ConfigureCourse courseSettingsUseCases(CourseRepository courses, CategoryStore categories,
                                                  UnitOfWork unitOfWork, MediaAssetQuery assets) {
        return new CourseSettingsUseCases(courses, categories, unitOfWork, assets);
    }

    @Bean
    AssetAudienceQueries assetAudienceQueries(CourseRepository courses, AssetUsage usage) {
        return new AssetAudienceQueries(courses, usage);
    }

    @Bean
    GetCourseTree getCourseTreeQuery(CourseRepository courses) {
        return new GetCourseTreeQuery(courses);
    }

    @Bean
    ChangeCourseVisibility courseVisibilityUseCases(CourseRepository courses, UnitOfWork unitOfWork,
                                                      OutlineChanges changes) {
        return new CourseVisibilityUseCases(courses, unitOfWork, changes);
    }

    @Bean
    OutlineChanges outlineChanges(EventPublisher publisher, Clock clock) {
        return new OutlineChanges(publisher, clock);
    }

    @Bean
    ListManagedCourses listManagedCoursesQuery(CourseCatalog catalog) {
        return new ListManagedCoursesQuery(catalog);
    }

    @Bean
    ListCourseRoles listCourseRolesQuery() {
        return new ListCourseRolesQuery();
    }

    @Bean
    CourseQueries courseQueries(CourseRepository courses) {
        return new CourseQueries(courses);
    }
}
