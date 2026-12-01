package com.lms.course.presentation.rest;

import com.lms.course.application.usecase.AddLessonUseCase;
import com.lms.course.application.usecase.CreateCourseUseCase;
import com.lms.course.application.usecase.PublishCourseUseCase;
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
    private final AddLessonUseCase addLesson;
    private final PublishCourseUseCase publishCourse;
    private final CurrentUserProvider currentUser;

    CourseController(CreateCourseUseCase createCourse, AddLessonUseCase addLesson,
                     PublishCourseUseCase publishCourse, CurrentUserProvider currentUser) {
        this.createCourse = createCourse;
        this.addLesson = addLesson;
        this.publishCourse = publishCourse;
        this.currentUser = currentUser;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    CreatedResponse create(@Valid @RequestBody TitleRequest request) {
        return new CreatedResponse(createCourse.execute(
                new CreateCourseUseCase.Command(currentUser.require().id(), request.title())));
    }

    @PostMapping("/{courseId}/lessons")
    @ResponseStatus(HttpStatus.CREATED)
    CreatedResponse addLesson(@PathVariable UUID courseId, @Valid @RequestBody TitleRequest request) {
        return new CreatedResponse(addLesson.execute(
                new AddLessonUseCase.Command(currentUser.require().id(), courseId, request.title())));
    }

    @PostMapping("/{courseId}/publish")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void publish(@PathVariable UUID courseId) {
        publishCourse.execute(new PublishCourseUseCase.Command(currentUser.require().id(), courseId));
    }
}
