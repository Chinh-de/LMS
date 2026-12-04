package com.lms.application.usecase.learning;

import java.util.UUID;

/** Học viên rời một khóa. */
public interface Withdraw {

    record Command(UUID studentId, UUID enrollmentId) {}

    void execute(Command command);
}
