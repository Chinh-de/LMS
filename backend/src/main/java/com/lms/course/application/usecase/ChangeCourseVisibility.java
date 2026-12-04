package com.lms.course.application.usecase;

import java.util.UUID;

/** Xuất bản và ẩn khóa. */
public interface ChangeCourseVisibility {

    void publish(UUID actorId, UUID courseId);

    void unpublish(UUID actorId, UUID courseId);
}
