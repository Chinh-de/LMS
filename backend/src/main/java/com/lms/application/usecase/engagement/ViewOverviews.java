package com.lms.application.usecase.engagement;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Xem số liệu tổng quan của giảng viên và quản trị. */
public interface ViewOverviews {

    record CourseSize(UUID courseId, String title, int students) {}

    record Month(String month, long enrollments) {}

    record Teaching(int courseCount, long publishedCount, int studentCount, int enrollmentCount,
                    List<CourseSize> topCourses, List<Month> monthly) {}

    record Admin(Map<String, Long> usersByRole, long lockedUsers, long publishedCourses,
                 long draftCourses, long enrollments, List<CourseSize> topCourses, List<Month> monthly) {}

    Teaching teaching(UUID actorId);

    Admin admin(UUID actorId);
}
