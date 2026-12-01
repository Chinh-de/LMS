package com.lms.engagement.presentation.rest;

import com.lms.engagement.application.usecase.AuditUseCases;
import com.lms.engagement.application.usecase.OverviewQueries;
import com.lms.identity.contracts.CurrentUserProvider;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
class OverviewController {

    private final OverviewQueries overviews;
    private final AuditUseCases audit;
    private final CurrentUserProvider currentUser;

    OverviewController(OverviewQueries overviews, AuditUseCases audit, CurrentUserProvider currentUser) {
        this.overviews = overviews;
        this.audit = audit;
        this.currentUser = currentUser;
    }

    @GetMapping("/teaching/overview")
    OverviewQueries.Teaching teaching() {
        return overviews.teaching(currentUser.require().id());
    }

    @GetMapping("/admin/overview")
    OverviewQueries.Admin admin() {
        return overviews.admin(currentUser.require().id());
    }

    @GetMapping("/admin/audit-log")
    PageResult<AuditUseCases.Item> auditLog(@RequestParam(required = false) UUID actorId,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "20") int size) {
        return audit.list(currentUser.require().id(), actorId, new PageQuery(page, size));
    }
}
