package com.lms.application.usecase.engagement;

import java.util.UUID;

/** Giảng viên xem số liệu khóa của mình. */
public interface GetCourseStats {

    record Result(int studentCount, int completedLessonCount) {}

    Result execute(UUID actorId, UUID courseId);
}
