package com.lms.identity.contracts;

import java.util.UUID;

/** Người đang gọi API. {@code admin} là vai trò hệ thống, không phải quyền trong khóa học. */
public record CurrentUser(UUID id, boolean admin) {
}
