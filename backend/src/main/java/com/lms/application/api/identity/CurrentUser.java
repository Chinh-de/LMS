package com.lms.application.api.identity;

import java.util.UUID;

/** Người đang gọi API. Quyền được kiểm tra trong use case, qua {@link UserPermissions}. */
public record CurrentUser(UUID id) {
}
