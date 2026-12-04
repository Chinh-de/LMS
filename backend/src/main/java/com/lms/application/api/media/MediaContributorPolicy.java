package com.lms.application.api.media;

import java.util.UUID;

/**
 * Người được góp file vào khóa mà không quản lý khóa (học viên nộp bài). Họ chỉ được tải file
 * không phải video và chỉ thao tác trên file của chính mình.
 */
public interface MediaContributorPolicy {

    boolean canContribute(UUID userId, UUID courseId);
}
