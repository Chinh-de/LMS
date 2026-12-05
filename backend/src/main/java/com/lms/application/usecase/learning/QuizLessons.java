package com.lms.application.usecase.learning;

import com.lms.application.api.course.CourseOutline;
import com.lms.application.api.course.LessonContentQuery;
import com.lms.domain.learning.completion.LessonCompletionRules;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Những bài trong khóa đang dùng một bài kiểm tra. */
public final class QuizLessons {

    private QuizLessons() {
    }

    public static List<UUID> using(CourseOutline outline, LessonContentQuery contents, UUID quizId) {
        return byQuiz(outline, contents).getOrDefault(quizId, List.of());
    }

    /** Các bài kiểm tra trong khóa, mỗi bài kèm những bài học đang dùng nó. */
    public static Map<UUID, List<UUID>> byQuiz(CourseOutline outline, LessonContentQuery contents) {
        var result = new HashMap<UUID, List<UUID>>();
        outline.lessons().stream()
                .filter(lesson -> LessonCompletionRules.of(lesson.type()).completedByQuiz())
                .forEach(lesson -> contents.findPublishedLesson(outline.courseId(), lesson.lessonId())
                        .map(detail -> UUID.fromString(detail.data().get("quizId")))
                        .ifPresent(quizId -> result.computeIfAbsent(quizId, id -> new ArrayList<>())
                                .add(lesson.lessonId())));
        return result;
    }
}
