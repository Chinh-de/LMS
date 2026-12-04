package com.lms.learning.application.usecase;

import java.util.UUID;

/** Học viên rời một khóa. */
public interface Withdraw {

    record Command(UUID studentId, UUID enrollmentId) {}

    void execute(Command command);
}
