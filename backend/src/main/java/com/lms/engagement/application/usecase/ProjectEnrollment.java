package com.lms.engagement.application.usecase;

import java.util.UUID;

/** Cộng một lượt đăng ký vào số liệu khóa. */
public interface ProjectEnrollment {

    void execute(UUID eventId, UUID courseId);
}
