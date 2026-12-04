package com.lms.domain.assessment;

/** Một ô của ma trận đề: lấy {@code count} câu thuộc chủ đề và độ khó này. */
public record MatrixRow(String topic, Difficulty difficulty, int count) {

    public MatrixRow {
        topic = topic == null ? "" : topic.strip();
        if (topic.isEmpty() || difficulty == null || count < 1 || count > 100) {
            throw Quiz.invalid("Mỗi dòng ma trận cần chủ đề, độ khó và số câu từ 1 đến 100");
        }
    }
}
