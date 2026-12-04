package com.lms.application.query.assessment;

import com.lms.application.port.assessment.AttemptRepository;
import com.lms.application.port.assessment.QuizRepository;
import com.lms.domain.assessment.Attempt;
import com.lms.domain.assessment.Quiz;
import com.lms.application.api.course.CourseSummaryQuery;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;

import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

public class AttemptHistoryQuery implements ViewAttemptHistory {

    private final AttemptRepository attempts;
    private final QuizRepository quizzes;
    private final CourseSummaryQuery courses;

    public AttemptHistoryQuery(AttemptRepository attempts, QuizRepository quizzes, CourseSummaryQuery courses) {
        this.attempts = attempts;
        this.quizzes = quizzes;
        this.courses = courses;
    }

    @Override
    public PageResult<Item> execute(UUID studentId, PageQuery page) {
        var found = attempts.findSubmittedByStudent(studentId, page);
        var titles = courses.summaries(found.items().stream().map(Attempt::courseId).toList()).stream()
                .collect(Collectors.toMap(CourseSummaryQuery.CourseSummary::courseId, Function.identity()));
        var definitions = found.items().stream().map(Attempt::quizId).distinct()
                .flatMap(id -> quizzes.findById(id).stream())
                .collect(Collectors.toMap(Quiz::id, Function.identity()));
        return new PageResult<>(found.items().stream()
                .map(a -> {
                    var quiz = definitions.get(a.quizId());
                    var course = titles.get(a.courseId());
                    int score = a.scorePercent().orElse(0);
                    return new Item(a.id(), a.courseId(), course == null ? "" : course.title(), quiz.title(),
                            a.number(), a.submittedAt().orElseThrow(), score, score >= quiz.passPercent());
                })
                .toList(), found.page(), found.size(), found.total());
    }
}
