package com.lms.application.usecase.course;

import java.util.UUID;

/** Danh mục, giới thiệu, ảnh bìa, mã lớp và nhân bản khóa. */
public interface ConfigureCourse {

    /** {@code subject} bằng null nghĩa là giữ môn đang có. */
    void rename(UUID actorId, UUID courseId, String title);

    void categorize(UUID actorId, UUID courseId, UUID categoryId, String subject);

    void describe(UUID actorId, UUID courseId, String summary, String description);

    void useCover(UUID actorId, UUID courseId, UUID assetId);

    /** Tạo mã mới; mã cũ hết hiệu lực. */
    String generateEnrollmentCode(UUID actorId, UUID courseId);

    void removeEnrollmentCode(UUID actorId, UUID courseId);

    /** Trả về id của bản sao. */
    UUID copy(UUID actorId, UUID courseId);
}
