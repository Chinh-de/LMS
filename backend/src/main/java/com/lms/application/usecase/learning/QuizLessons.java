package com.lms.application.usecase.learning;

import com.lms.application.api.course.CourseOutline;
import com.lms.application.api.course.LessonContentQuery;
import com.lms.application.api.course.LessonRef;
import com.lms.domain.learning.completion.LessonCompletionRules;

import java.util.List;
import java.util.UUID;

/** Những bài trong khóa đang dùng một bài kiểm tra. */
public final class QuizLessons {

    private QuizLessons() {
    }

    public static List<UUID> using(CourseOutline outline, LessonContentQuery contents, UUID quizId) {
        return outline.lessons().stream()
                .filter(lesson -> LessonCompletionRules.of(lesson.type()).completedByQuiz())
                .map(LessonRef::lessonId)
                .filter(lessonId -> contents.findPublishedLesson(outline.courseId(), lessonId)
                        .map(detail -> quizId.toString().equals(detail.data().get("quizId")))
                        .orElse(false))
                .toList();
    }
}
