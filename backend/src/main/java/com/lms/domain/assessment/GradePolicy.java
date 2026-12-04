package com.lms.domain.assessment;

import java.util.Collections;
import java.util.List;

/** Cách lấy điểm của bài kiểm tra từ điểm các lượt làm, theo thứ tự lượt. */
public enum GradePolicy {
    HIGHEST, LATEST, AVERAGE;

    public int gradeOf(List<Integer> scores) {
        if (scores.isEmpty()) {
            return 0;
        }
        return switch (this) {
            case HIGHEST -> Collections.max(scores);
            case LATEST -> scores.getLast();
            case AVERAGE -> (int) scores.stream().mapToInt(Integer::intValue).average().orElse(0);
        };
    }
}
