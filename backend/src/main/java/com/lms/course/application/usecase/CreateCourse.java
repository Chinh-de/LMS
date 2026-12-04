package com.lms.course.application.usecase;

import java.util.UUID;

/** Giảng viên tạo một khóa mới. */
public interface CreateCourse {

    record Command(UUID actorId, String title) {}

    /** Trả về id của khóa. */
    UUID execute(Command command);
}
