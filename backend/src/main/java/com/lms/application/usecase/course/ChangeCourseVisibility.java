package com.lms.application.usecase.course;

import java.util.UUID;

/** Xuất bản và ẩn khóa. */
public interface ChangeCourseVisibility {

    void publish(UUID actorId, UUID courseId);

    void unpublish(UUID actorId, UUID courseId);
}
