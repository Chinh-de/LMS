package com.lms.application.api.assessment;

import java.util.Set;
import java.util.UUID;

/** Kết quả bài kiểm tra, để learning tính lại bài đã đạt khi khóa hoặc luật chấm đổi. */
public interface QuizResults {

    /** Học viên đang đạt bài kiểm tra trong khóa, theo cách tính điểm và điểm đạt hiện tại. */
    Set<UUID> passedStudents(UUID courseId, UUID quizId);
}
