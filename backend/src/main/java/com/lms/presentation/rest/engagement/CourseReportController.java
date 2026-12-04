package com.lms.presentation.rest.engagement;

import com.lms.application.usecase.engagement.ViewCourseReport;
import com.lms.application.usecase.engagement.CommentOnReport;
import org.springframework.web.bind.annotation.PostMapping;
import com.lms.application.api.identity.CurrentUserProvider;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/courses/{courseId}/report")
class CourseReportController {

    private final ViewCourseReport reports;
    private final CommentOnReport commentary;
    private final CurrentUserProvider currentUser;

    CourseReportController(ViewCourseReport reports, CurrentUserProvider currentUser,
                           CommentOnReport commentary) {
        this.commentary = commentary;
        this.reports = reports;
        this.currentUser = currentUser;
    }

    record RowResponse(String studentName, String email, int progressPercent, boolean completed,
                       Integer averageScore) {}

    record BandResponse(String label, int students) {}

    record ReportResponse(String courseTitle, Instant generatedAt, int studentCount, int completedCount,
                          int completionRate, Integer averageScore, List<BandResponse> scoreBands,
                          List<RowResponse> rows) {}

    @GetMapping
    ReportResponse report(@PathVariable UUID courseId) {
        var report = reports.report(currentUser.require().id(), courseId);
        return new ReportResponse(report.courseTitle(), report.generatedAt(), report.studentCount(),
                report.completedCount(), report.completionRate(), report.averageScore(),
                report.scoreBands().stream().map(b -> new BandResponse(b.label(), b.students())).toList(),
                report.rows().stream()
                        .map(r -> new RowResponse(r.studentName(), r.email(), r.progressPercent(), r.completed(),
                                r.averageScore()))
                        .toList());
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
