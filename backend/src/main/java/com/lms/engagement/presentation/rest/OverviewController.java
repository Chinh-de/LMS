package com.lms.engagement.presentation.rest;

import com.lms.engagement.application.usecase.ManageAudit;
import com.lms.engagement.application.usecase.ViewOverviews;
import com.lms.identity.contracts.CurrentUserProvider;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
class OverviewController {

    private final ViewOverviews overviews;
    private final ManageAudit audit;
    private final CurrentUserProvider currentUser;

    OverviewController(ViewOverviews overviews, ManageAudit audit, CurrentUserProvider currentUser) {
        this.overviews = overviews;
        this.audit = audit;
        this.currentUser = currentUser;
    }

    record CourseSizeResponse(UUID courseId, String title, int students) {}

    record MonthResponse(String month, long enrollments) {}

    record TeachingResponse(int courseCount, long publishedCount, int studentCount, int enrollmentCount,
                            List<CourseSizeResponse> topCourses, List<MonthResponse> monthly) {}

    record AdminResponse(Map<String, Long> usersByRole, long lockedUsers, long publishedCourses,
                         long draftCourses, long enrollments, List<CourseSizeResponse> topCourses,
                         List<MonthResponse> monthly) {}

    record AuditItemResponse(Instant occurredAt, String actorName, String detail) {}

    @GetMapping("/teaching/overview")
    TeachingResponse teaching() {
        var view = overviews.teaching(currentUser.require().id());
        return new TeachingResponse(view.courseCount(), view.publishedCount(), view.studentCount(),
                view.enrollmentCount(), sizes(view.topCourses()), months(view.monthly()));
    }

    @GetMapping("/admin/overview")
    AdminResponse admin() {
        var view = overviews.admin(currentUser.require().id());
        return new AdminResponse(view.usersByRole(), view.lockedUsers(), view.publishedCourses(),
                view.draftCourses(), view.enrollments(), sizes(view.topCourses()), months(view.monthly()));
    }

    @GetMapping("/admin/audit-log")
    PageResult<AuditItemResponse> auditLog(@RequestParam(required = false) UUID actorId,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        var found = audit.list(currentUser.require().id(), actorId, new PageQuery(page, size));
        var items = found.items().stream()
                .map(i -> new AuditItemResponse(i.occurredAt(), i.actorName(), i.detail()))
                .toList();
        return new PageResult<>(items, found.page(), found.size(), found.total());
    }

    private static List<CourseSizeResponse> sizes(List<ViewOverviews.CourseSize> sizes) {
        return sizes.stream().map(s -> new CourseSizeResponse(s.courseId(), s.title(), s.students())).toList();
    }

    private static List<MonthResponse> months(List<ViewOverviews.Month> months) {
        return months.stream().map(m -> new MonthResponse(m.month(), m.enrollments())).toList();
    }
}
