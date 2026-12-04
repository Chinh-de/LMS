package com.lms.learning.application.usecase;

import java.util.UUID;

/** Tính lại việc học xong khóa khi nội dung khóa đổi. */
public interface RefreshCompletions {

    record Command(UUID eventId, UUID courseId) {}

    void execute(Command command);
}
