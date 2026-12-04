package com.lms.course.presentation.rest;

import com.lms.course.application.query.BrowsePublicCourses;
import com.lms.course.application.query.ListManagedCourses;
import com.lms.course.contracts.CourseRole;
import java.net.URI;
import java.util.List;
import org.springframework.web.bind.annotation.PathVariable;
import com.lms.identity.contracts.CurrentUserProvider;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/courses")
class CourseCatalogController {

    record CardResponse(UUID id, String title, String summary, String categoryName, URI coverUrl,
                        String subject) {}

    record LessonTitleResponse(String title, String type) {}

    record SectionResponse(String title, List<LessonTitleResponse> lessons) {}

    record PreviewResponse(UUID id, String title, String summary, String description, String categoryName,
                           URI coverUrl, List<String> instructors, boolean requiresCode,
                           List<SectionResponse> sections) {}

    record ManagedCourseResponse(UUID id, String title, String status, CourseRole myRole) {}

    private final ListManagedCourses managedCourses;
    private final BrowsePublicCourses publicCourses;
    private final CurrentUserProvider currentUser;

    CourseCatalogController(ListManagedCourses managedCourses, BrowsePublicCourses publicCourses,
                            CurrentUserProvider currentUser) {
        this.managedCourses = managedCourses;
        this.publicCourses = publicCourses;
        this.currentUser = currentUser;
    }

    /** Công khai, xem SecurityConfig. */
    @GetMapping
    PageResult<CardResponse> published(@RequestParam(required = false) UUID categoryId,
                                                 @RequestParam(defaultValue = "") String subject,
                                                 @RequestParam(defaultValue = "") String q,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        var found = publicCourses.search(categoryId, subject, q, new PageQuery(page, size));
        return new PageResult<>(found.items().stream()
                .map(c -> new CardResponse(c.id(), c.title(), c.summary(), c.categoryName(), c.coverUrl(),
                        c.subject()))
                .toList(), found.page(), found.size(), found.total());
    }

    /** Công khai, xem SecurityConfig. */
    @GetMapping("/subjects")
    List<String> subjects() {
        return publicCourses.subjects();
    }

    /** Công khai, xem SecurityConfig. */
    @GetMapping("/{courseId}/preview")
    PreviewResponse preview(@PathVariable UUID courseId) {
        var p = publicCourses.preview(courseId);
        var sections = p.sections().stream()
                .map(s -> new SectionResponse(s.title(), s.lessons().stream()
                        .map(l -> new LessonTitleResponse(l.title(), l.type()))
                        .toList()))
                .toList();
        return new PreviewResponse(p.id(), p.title(), p.summary(), p.description(), p.categoryName(),
                p.coverUrl(), p.instructors(), p.requiresCode(), sections);
    }

    @GetMapping("/mine")
    PageResult<ManagedCourseResponse> mine(@RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        var found = managedCourses.execute(currentUser.require().id(), new PageQuery(page, size));
        return new PageResult<>(found.items().stream()
                .map(c -> new ManagedCourseResponse(c.id(), c.title(), c.status(), c.myRole()))
                .toList(), found.page(), found.size(), found.total());
    }
}
