package com.lms.application.usecase.course.publication;

import com.lms.application.api.course.QuizReadiness;
import com.lms.domain.course.Course;
import com.lms.domain.course.content.LessonTypes;
import com.lms.kernel.DomainException;

/**
 * Mọi bài kiểm tra trong khóa phải sinh được đề. Câu hỏi có thể bị xóa sau khi tạo bài kiểm tra,
 * nên kiểm tra lại ở đây để học viên không gặp lỗi khi bấm làm bài.
 */
public class QuizzesReadyCheck extends PublicationCheck {

    private final LessonTypes lessonTypes;
    private final QuizReadiness readiness;

    public QuizzesReadyCheck(LessonTypes lessonTypes, QuizReadiness readiness) {
        this.lessonTypes = lessonTypes;
        this.readiness = readiness;
    }

    @Override
    protected void verify(Course course) {
        for (var lesson : course.activeLessons()) {
            var quizId = lessonTypes.quizOf(lesson.content());
            if (quizId.isPresent() && !readiness.canBuildPaper(quizId.get())) {
                throw new DomainException("quiz_not_ready", "Bài kiểm tra của bài \"" + lesson.title()
                        + "\" chưa đủ câu hỏi trong ngân hàng để sinh đề");
            }
        }
    }
}
