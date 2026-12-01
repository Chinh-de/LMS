package com.lms.course.presentation.rest;

import com.lms.course.application.usecase.CourseSettingsUseCases;
import com.lms.identity.contracts.CurrentUserProvider;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/courses/{courseId}")
class CourseSettingsController {

    /** {@code categoryId} bằng null để bỏ phân loại. */
    record CategoryAssignment(UUID categoryId) {}

    record CodeResponse(String code) {}

    record CreatedResponse(UUID id) {}

    private final CourseSettingsUseCases settings;
    private final CurrentUserProvider currentUser;

    CourseSettingsController(CourseSettingsUseCases settings, CurrentUserProvider currentUser) {
        this.settings = settings;
        this.currentUser = currentUser;
    }

    @PutMapping("/category")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void categorize(@PathVariable UUID courseId, @RequestBody CategoryAssignment request) {
        settings.categorize(actor(), courseId, request.categoryId());
    }

    @PostMapping("/enrollment-code")
    CodeResponse generateCode(@PathVariable UUID courseId) {
        return new CodeResponse(settings.generateEnrollmentCode(actor(), courseId));
    }

    @DeleteMapping("/enrollment-code")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeCode(@PathVariable UUID courseId) {
        settings.removeEnrollmentCode(actor(), courseId);
    }

    @PostMapping("/copy")
    @ResponseStatus(HttpStatus.CREATED)
    CreatedResponse copy(@PathVariable UUID courseId) {
        return new CreatedResponse(settings.copy(actor(), courseId));
    }

    private UUID actor() {
        return currentUser.require().id();
    }
}
