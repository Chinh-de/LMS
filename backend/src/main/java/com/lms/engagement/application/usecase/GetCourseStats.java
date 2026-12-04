package com.lms.engagement.application.usecase;

import java.util.UUID;

/** Giảng viên xem số liệu khóa của mình. */
public interface GetCourseStats {

    record Result(int studentCount, int completedLessonCount) {}

    Result execute(UUID actorId, UUID courseId);
}
