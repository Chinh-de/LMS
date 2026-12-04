package com.lms.engagement.presentation.event;

import com.lms.identity.contracts.RolePermissionChanged;
import com.lms.identity.contracts.AccountPasswordReset;
import com.lms.course.contracts.CategoryCreated;
import com.lms.course.contracts.CategoryDeleted;
import com.lms.engagement.application.usecase.ManageAudit;
import com.lms.identity.contracts.AccountCreatedByAdmin;
import com.lms.identity.contracts.AccountLockChanged;
import com.lms.identity.contracts.AccountRoleChanged;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/** Ghi nhật ký từ sự kiện, nên identity và course không biết nhật ký tồn tại. */
@Component
class AuditEventsListener {

    private final ManageAudit audit;

    AuditEventsListener(ManageAudit audit) {
        this.audit = audit;
    }

    @ApplicationModuleListener(id = "engagement.audit-account-created")
    void on(AccountCreatedByAdmin event) {
        audit.record(event.eventId(), event.occurredAt(), event.actorId(),
                "Tạo tài khoản " + event.email() + " (" + event.role() + ")");
    }

    @ApplicationModuleListener(id = "engagement.audit-role-changed")
    void on(AccountRoleChanged event) {
        audit.record(event.eventId(), event.occurredAt(), event.actorId(),
                "Đổi vai trò " + event.email() + ": " + event.from() + " sang " + event.to());
    }

    @ApplicationModuleListener(id = "engagement.audit-password-reset")
    void on(AccountPasswordReset event) {
        audit.record(event.eventId(), event.occurredAt(), event.actorId(),
                "Đặt lại mật khẩu " + event.email());
    }

    @ApplicationModuleListener(id = "engagement.audit-role-permission")
    void on(RolePermissionChanged event) {
        audit.record(event.eventId(), event.occurredAt(), event.actorId(),
                (event.granted() ? "Cấp quyền " : "Thu quyền ") + event.permission()
                        + " của vai trò " + event.role());
    }

    @ApplicationModuleListener(id = "engagement.audit-lock-changed")
    void on(AccountLockChanged event) {
        audit.record(event.eventId(), event.occurredAt(), event.actorId(),
                (event.locked() ? "Khóa tài khoản " : "Mở khóa tài khoản ") + event.email());
    }

    @ApplicationModuleListener(id = "engagement.audit-category-created")
    void on(CategoryCreated event) {
        audit.record(event.eventId(), event.occurredAt(), event.actorId(), "Tạo danh mục " + event.name());
    }

    @ApplicationModuleListener(id = "engagement.audit-category-deleted")
    void on(CategoryDeleted event) {
        audit.record(event.eventId(), event.occurredAt(), event.actorId(), "Xóa danh mục " + event.name());
    }
}
