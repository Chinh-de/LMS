package com.lms.engagement.presentation.rest;

import com.lms.engagement.application.usecase.CourseReportQuery;
import com.lms.engagement.application.usecase.ReportCommentaryQuery;
import org.springframework.web.bind.annotation.PostMapping;
import com.lms.engagement.domain.CourseReport;
import com.lms.identity.contracts.CurrentUserProvider;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/courses/{courseId}/report")
class CourseReportController {

    private final CourseReportQuery reports;
    private final ReportCommentaryQuery commentary;
    private final CurrentUserProvider currentUser;

    CourseReportController(CourseReportQuery reports, CurrentUserProvider currentUser,
                           ReportCommentaryQuery commentary) {
        this.commentary = commentary;
        this.reports = reports;
        this.currentUser = currentUser;
    }

    @GetMapping
    CourseReport report(@PathVariable UUID courseId) {
        return reports.report(currentUser.require().id(), courseId);
    }

    record CommentaryResponse(String text) {}

    @PostMapping("/commentary")
    CommentaryResponse commentary(@PathVariable UUID courseId) {
        return new CommentaryResponse(commentary.comment(currentUser.require().id(), courseId));
    }

    @GetMapping("/export")
    ResponseEntity<byte[]> export(@PathVariable UUID courseId, @RequestParam String format) {
        var file = reports.export(currentUser.require().id(), courseId, format);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.fileName() + "\"")
                .body(file.content());
    }
}
