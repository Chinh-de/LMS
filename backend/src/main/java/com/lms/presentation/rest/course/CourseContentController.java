package com.lms.presentation.rest.course;

import com.lms.application.query.course.GetCourseTree;
import com.lms.application.usecase.course.EditCourseContent;
import com.lms.application.api.course.CourseRole;
import com.lms.application.api.identity.CurrentUserProvider;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/courses/{courseId}")
class CourseContentController {

    record SectionRequest(@NotBlank @Size(max = 200) String title) {}

    record NewLessonRequest(@NotBlank @Size(max = 200) String title, @NotBlank String type,
                            @NotNull Map<String, String> data) {}

    record LessonRequest(@NotBlank @Size(max = 200) String title, @NotNull Map<String, String> data) {}

    record OrderRequest(@NotNull List<@NotNull UUID> ids) {}

    record AttachmentRequest(@NotNull UUID assetId, @NotBlank @Size(max = 200) String name) {}

    record SettingsRequest(Instant availableFrom, @NotNull List<@Valid AttachmentRequest> attachments) {}

    record CreatedResponse(UUID id) {}

    record AttachmentResponse(UUID assetId, String name) {}

    record LessonResponse(UUID id, String title, String type, Map<String, String> data,
                          Instant availableFrom, List<AttachmentResponse> attachments) {}

    record SectionResponse(UUID id, String title, List<LessonResponse> lessons) {}

    record TreeResponse(UUID id, String title, String status, UUID categoryId,
                        String enrollmentCode, List<SectionResponse> sections,
                        CourseRole myRole, Set<String> permissions,
                        String summary, String description, UUID coverAssetId, String subject) {}

    private final EditCourseContent content;
    private final GetCourseTree courseTree;
    private final CurrentUserProvider currentUser;

    CourseContentController(EditCourseContent content, GetCourseTree courseTree,
                            CurrentUserProvider currentUser) {
        this.content = content;
        this.courseTree = courseTree;
        this.currentUser = currentUser;
    }

    @GetMapping
    TreeResponse tree(@PathVariable UUID courseId) {
        var t = courseTree.execute(actor(), courseId);
        var sections = t.sections().stream()
                .map(s -> new SectionResponse(s.id(), s.title(),
                        s.lessons().stream().map(CourseContentController::toResponse).toList()))
                .toList();
        return new TreeResponse(t.id(), t.title(), t.status(), t.categoryId(), t.enrollmentCode(), sections,
                t.myRole(), t.permissions(), t.summary(), t.description(), t.coverAssetId(), t.subject());
    }

    @PostMapping("/sections")
    @ResponseStatus(HttpStatus.CREATED)
    CreatedResponse addSection(@PathVariable UUID courseId, @Valid @RequestBody SectionRequest request) {
        return new CreatedResponse(content.addSection(actor(), courseId, request.title()));
    }

    @PutMapping("/sections/{sectionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void renameSection(@PathVariable UUID courseId, @PathVariable UUID sectionId,
                       @Valid @RequestBody SectionRequest request) {
        content.renameSection(actor(), courseId, sectionId, request.title());
    }

    @DeleteMapping("/sections/{sectionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeSection(@PathVariable UUID courseId, @PathVariable UUID sectionId) {
        content.removeSection(actor(), courseId, sectionId);
    }

    @PostMapping("/sections/{sectionId}/lessons")
    @ResponseStatus(HttpStatus.CREATED)
    CreatedResponse addLesson(@PathVariable UUID courseId, @PathVariable UUID sectionId,
                              @Valid @RequestBody NewLessonRequest request) {
        return new CreatedResponse(content.addLesson(
                actor(), courseId, sectionId, request.title(), request.type(), request.data()));
    }

    @PutMapping("/lessons/{lessonId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void updateLesson(@PathVariable UUID courseId, @PathVariable UUID lessonId,
                      @Valid @RequestBody LessonRequest request) {
        content.updateLesson(actor(), courseId, lessonId, request.title(), request.data());
    }

    @DeleteMapping("/lessons/{lessonId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeLesson(@PathVariable UUID courseId, @PathVariable UUID lessonId) {
        content.removeLesson(actor(), courseId, lessonId);
    }

    @PutMapping("/sections/order")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void reorderSections(@PathVariable UUID courseId, @Valid @RequestBody OrderRequest request) {
        content.reorderSections(actor(), courseId, request.ids());
    }

    @PutMapping("/sections/{sectionId}/lessons/order")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void reorderLessons(@PathVariable UUID courseId, @PathVariable UUID sectionId,
                        @Valid @RequestBody OrderRequest request) {
        content.reorderLessons(actor(), courseId, sectionId, request.ids());
    }

    @PutMapping("/lessons/{lessonId}/settings")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void configureLesson(@PathVariable UUID courseId, @PathVariable UUID lessonId,
                         @Valid @RequestBody SettingsRequest request) {
        var attachments = request.attachments().stream()
                .map(a -> new EditCourseContent.AttachmentInput(a.assetId(), a.name()))
                .toList();
        content.configureLesson(actor(), courseId, lessonId, request.availableFrom(), attachments);
    }

    private static LessonResponse toResponse(GetCourseTree.LessonView l) {
        var attachments = l.attachments().stream()
                .map(a -> new AttachmentResponse(a.assetId(), a.name()))
                .toList();
        return new LessonResponse(l.id(), l.title(), l.type(), l.data(), l.availableFrom(), attachments);
    }

    private UUID actor() {
        return currentUser.require().id();
    }
}
