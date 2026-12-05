package com.lms.config;

import com.lms.application.port.course.AssetUsage;
import com.lms.application.api.course.QuizCatalog;
import com.lms.application.api.course.QuizReadiness;
import com.lms.application.api.media.MediaReadiness;
import com.lms.application.api.course.QuizUsageQuery;
import com.lms.application.usecase.course.publication.HasLessonsCheck;
import com.lms.application.usecase.course.publication.QuizzesReadyCheck;
import com.lms.application.usecase.course.publication.VideosReadyCheck;
import com.lms.application.port.course.CategoryStore;
import com.lms.application.port.course.CourseRepository;
import com.lms.application.query.course.CourseQueries;
import com.lms.application.query.course.ListCourseRoles;
import com.lms.application.query.course.ListCourseRolesQuery;
import com.lms.application.query.course.ListManagedCourses;
import com.lms.application.query.course.ListManagedCoursesQuery;
import com.lms.application.query.course.PublicCourseQuery;
import com.lms.application.query.course.BrowsePublicCourses;
import com.lms.application.port.course.CourseCatalog;
import com.lms.application.api.media.PublicImageLinks;
import com.lms.application.query.course.AssetAudienceQueries;
import com.lms.application.query.course.GetCourseTreeQuery;
import com.lms.application.query.course.GetCourseTree;
import com.lms.application.usecase.course.CategoryUseCases;
import com.lms.application.usecase.course.ManageCategories;
import com.lms.application.usecase.course.CourseContentUseCases;
import com.lms.application.usecase.course.EditCourseContent;
import com.lms.application.usecase.course.CourseSettingsUseCases;
import com.lms.application.usecase.course.ConfigureCourse;
import com.lms.application.usecase.course.LessonAssets;
import com.lms.application.usecase.course.CourseMemberUseCases;
import com.lms.application.usecase.course.ManageCourseMembers;
import com.lms.application.usecase.course.CreateCourseUseCase;
import com.lms.application.usecase.course.CreateCourse;
import com.lms.application.usecase.course.CourseVisibilityUseCases;
import com.lms.application.usecase.course.ChangeCourseVisibility;
import com.lms.application.usecase.course.OutlineChanges;
import com.lms.domain.course.content.LessonTypes;
import com.lms.application.api.identity.UserDirectory;
import com.lms.application.api.identity.UserPermissions;
import com.lms.application.api.media.MediaAssetQuery;
import com.lms.application.shared.EventPublisher;
import com.lms.application.shared.UnitOfWork;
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
                                            MediaAssetQuery assets, QuizCatalog quizzes,
                                            MediaReadiness readiness) {
        return new CourseContentUseCases(courses, unitOfWork, lessonTypes, changes,
                new LessonAssets(courses, assets, quizzes, lessonTypes, readiness));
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
    QuizUsageQuery quizUsageQuery(AssetUsage usage) {
        // Mã bài kiểm tra nằm trong nội dung bài học, tra giống mã file
        return usage::isInAnyLessonContent;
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
                                                    OutlineChanges changes, LessonTypes lessonTypes,
                                                    QuizReadiness quizReadiness, MediaReadiness media) {
        // Điều kiện rẻ đứng trước; thêm điều kiện mới là nối thêm một mắt xích
        var checks = new HasLessonsCheck()
                .then(new VideosReadyCheck(lessonTypes, media))
                .then(new QuizzesReadyCheck(lessonTypes, quizReadiness));
        return new CourseVisibilityUseCases(courses, unitOfWork, changes, checks);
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
