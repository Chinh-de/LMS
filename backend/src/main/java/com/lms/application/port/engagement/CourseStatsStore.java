package com.lms.application.port.engagement;

import java.util.UUID;

/** Bảng đọc do engagement tự dựng từ event. Mỗi lần cộng phải là thao tác nguyên tử. */
public interface CourseStatsStore {

    record CourseStats(int studentCount, int completedLessonCount) {}

    void addStudent(UUID courseId);

    void addCompletedLesson(UUID courseId);

    CourseStats find(UUID courseId);
}
