package com.lms.application.usecase.learning;

import java.util.UUID;

/** Ghi danh học viên sau khi thanh toán thành công. */
public interface EnrollPaidStudent {

    record Command(UUID eventId, UUID studentId, UUID courseId) {}

    void execute(Command command);
}
