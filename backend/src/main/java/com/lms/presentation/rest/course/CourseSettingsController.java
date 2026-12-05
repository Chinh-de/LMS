package com.lms.presentation.rest.course;

import com.lms.application.usecase.course.ConfigureCourse;
import com.lms.application.api.identity.CurrentUserProvider;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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
    record CategoryAssignment(UUID categoryId, @Size(max = 50) String subject) {}

    record CodeResponse(String code) {}

    record TitleRequest(@NotBlank @Size(max = 200) String title) {}

    record IntroRequest(@NotNull @Size(max = 300) String summary, @NotNull @Size(max = 5000) String description) {}

    /** {@code assetId} bằng null để bỏ ảnh bìa. */
    record CoverRequest(UUID assetId) {}

    record CreatedResponse(UUID id) {}

    private final ConfigureCourse settings;
    private final CurrentUserProvider currentUser;

    CourseSettingsController(ConfigureCourse settings, CurrentUserProvider currentUser) {
        this.settings = settings;
        this.currentUser = currentUser;
    }

    @PutMapping("/title")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void rename(@PathVariable UUID courseId, @Valid @RequestBody TitleRequest request) {
        settings.rename(actor(), courseId, request.title());
    }

    @PutMapping("/category")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void categorize(@PathVariable UUID courseId, @Valid @RequestBody CategoryAssignment request) {
        settings.categorize(actor(), courseId, request.categoryId(), request.subject());
    }

    @PutMapping("/intro")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void describe(@PathVariable UUID courseId, @Valid @RequestBody IntroRequest request) {
        settings.describe(actor(), courseId, request.summary(), request.description());
    }

    @PutMapping("/cover")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void useCover(@PathVariable UUID courseId, @RequestBody CoverRequest request) {
        settings.useCover(actor(), courseId, request.assetId());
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
