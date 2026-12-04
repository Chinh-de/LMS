package com.lms.application.usecase.learning;

import java.util.UUID;

/** Hoàn thành các bài học dùng bài kiểm tra vừa đạt. */
public interface CompleteQuizLessons {

    record Command(UUID eventId, UUID studentId, UUID courseId, UUID quizId) {}

    void execute(Command command);
}
