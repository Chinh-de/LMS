package com.lms.application.usecase.learning;

import java.util.UUID;

/** Tính lại việc học xong khóa khi nội dung khóa đổi. */
public interface RefreshCompletions {

    record Command(UUID eventId, UUID courseId) {}

    void execute(Command command);

    /** Bài kiểm tra đổi luật: tính lại mọi khóa đang dùng nó, kể cả khóa nhân bản dùng lại bài của khóa gốc. */
    record QuizCommand(UUID eventId, UUID quizId) {}

    void execute(QuizCommand command);
}
