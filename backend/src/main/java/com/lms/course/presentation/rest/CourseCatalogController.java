package com.lms.course.presentation.rest;

import com.lms.course.application.port.CourseCatalog;
import com.lms.course.application.query.PublicCourseQuery;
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

    private final CourseCatalog catalog;
    private final PublicCourseQuery publicCourses;
    private final CurrentUserProvider currentUser;

    CourseCatalogController(CourseCatalog catalog, PublicCourseQuery publicCourses,
                            CurrentUserProvider currentUser) {
        this.catalog = catalog;
        this.publicCourses = publicCourses;
        this.currentUser = currentUser;
    }

    /** Công khai, xem SecurityConfig. */
    @GetMapping
    PageResult<PublicCourseQuery.Card> published(@RequestParam(required = false) UUID categoryId,
                                                 @RequestParam(defaultValue = "") String subject,
                                                 @RequestParam(defaultValue = "") String q,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        return publicCourses.search(categoryId, subject, q, new PageQuery(page, size));
    }

    /** Công khai, xem SecurityConfig. */
    @GetMapping("/subjects")
    java.util.List<String> subjects() {
        return publicCourses.subjects();
    }

    /** Công khai, xem SecurityConfig. */
    @GetMapping("/{courseId}/preview")
    PublicCourseQuery.Preview preview(@PathVariable UUID courseId) {
        return publicCourses.preview(courseId);
    }

    @GetMapping("/mine")
    PageResult<CourseCatalog.ManagedCourse> mine(@RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        return catalog.managedBy(currentUser.require().id(), new PageQuery(page, size));
    }
}
