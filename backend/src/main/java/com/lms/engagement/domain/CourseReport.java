package com.lms.engagement.domain;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Số liệu một khóa tại một thời điểm. Điểm trung bình chỉ tính người đã có ít nhất một điểm,
 * để người chưa được chấm không bị coi là 0 điểm.
 */
public record CourseReport(String courseTitle, Instant generatedAt, int studentCount, int completedCount,
                           int completionRate, Integer averageScore, List<Band> scoreBands, List<Row> rows) {

    /** {@code averageScore} null: chưa có điểm nào. */
    public record Row(String studentName, String email, int progressPercent, boolean completed,
                      Integer averageScore) {}

    public record Band(String label, int students) {}

    public static CourseReport of(String courseTitle, Instant now, List<Row> rows) {
        var scores = rows.stream().map(Row::averageScore).filter(Objects::nonNull).toList();
        int completed = (int) rows.stream().filter(Row::completed).count();
        Integer average = scores.isEmpty() ? null
                : (int) scores.stream().mapToInt(Integer::intValue).average().orElse(0);
        return new CourseReport(courseTitle, now, rows.size(), completed,
                rows.isEmpty() ? 0 : completed * 100 / rows.size(), average,
                List.of(band("Dưới 50", scores, 0, 49), band("50 đến 64", scores, 50, 64),
                        band("65 đến 79", scores, 65, 79), band("80 đến 100", scores, 80, 100)),
                List.copyOf(rows));
    }

    private static Band band(String label, List<Integer> scores, int from, int to) {
        return new Band(label, (int) scores.stream().filter(s -> s >= from && s <= to).count());
    }
}
