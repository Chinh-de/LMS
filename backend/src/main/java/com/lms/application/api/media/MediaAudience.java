package com.lms.application.api.media;

import java.util.UUID;

/**
 * Ai được xem một file. Media khai báo, module biết câu trả lời cài đặt (course: giảng viên và
 * trợ giảng; learning: học viên đã đăng ký). Chỉ cần một bên đồng ý.
 */
public interface MediaAudience {

    boolean canWatch(UUID userId, UUID assetId, UUID owningCourseId);
}
