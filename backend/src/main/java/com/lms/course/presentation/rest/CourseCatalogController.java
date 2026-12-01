package com.lms.course.presentation.rest;

import com.lms.course.application.port.CourseCatalog;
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
    private final CurrentUserProvider currentUser;

    CourseCatalogController(CourseCatalog catalog, CurrentUserProvider currentUser) {
        this.catalog = catalog;
        this.currentUser = currentUser;
    }

    @GetMapping
    PageResult<CourseCatalog.CourseSummary> published(@RequestParam(required = false) UUID categoryId,
                                                      @RequestParam(defaultValue = "0") int page,
                                                      @RequestParam(defaultValue = "20") int size) {
        return catalog.published(categoryId, new PageQuery(page, size));
    }

    @GetMapping("/mine")
    PageResult<CourseCatalog.CourseSummary> mine(@RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        return catalog.managedBy(currentUser.require().id(), new PageQuery(page, size));
    }
}
