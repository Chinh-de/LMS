package com.lms.course.presentation.rest;

import com.lms.course.application.usecase.CreateCourseUseCase;
import com.lms.course.application.usecase.CourseVisibilityUseCases;
import com.lms.identity.contracts.CurrentUserProvider;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/courses")
class CourseController {

    record TitleRequest(@NotBlank @Size(max = 200) String title) {}

    record CreatedResponse(UUID id) {}

    private final CreateCourseUseCase createCourse;
    private final CourseVisibilityUseCases visibility;
    private final CurrentUserProvider currentUser;

    CourseController(CreateCourseUseCase createCourse, CourseVisibilityUseCases visibility,
                     CurrentUserProvider currentUser) {
        this.createCourse = createCourse;
        this.visibility = visibility;
        this.currentUser = currentUser;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    CreatedResponse create(@Valid @RequestBody TitleRequest request) {
        return new CreatedResponse(createCourse.execute(
                new CreateCourseUseCase.Command(currentUser.require().id(), request.title())));
    }

    @PostMapping("/{courseId}/publish")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void publish(@PathVariable UUID courseId) {
        visibility.publish(currentUser.require().id(), courseId);
    }

    @PostMapping("/{courseId}/unpublish")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void unpublish(@PathVariable UUID courseId) {
        visibility.unpublish(currentUser.require().id(), courseId);
    }
}
