package com.lms.application.api.media;

import java.util.UUID;

/**
 * Đảo phụ thuộc: media cần hỏi nhưng không được phụ thuộc module course (sẽ tạo vòng),
 * nên media khai báo câu hỏi và course trả lời.
 */
public interface MediaUploadPolicy {

    boolean canUpload(UUID userId, UUID courseId);
}
