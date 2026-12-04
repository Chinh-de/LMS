package com.lms.application.api.assessment;

import java.util.Map;
import java.util.UUID;

public interface CourseScores {

    /**
     * Điểm trung bình (0 đến 100) của mỗi học viên trên các bài đã có điểm: bài kiểm tra theo cách
     * tính của bài đó, bài tập theo thang điểm của nó. Người chưa có điểm không có trong kết quả.
     */
    Map<UUID, Integer> averagePercentByStudent(UUID courseId);
}
