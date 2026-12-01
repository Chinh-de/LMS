package com.lms.assessment.application.query;

import com.lms.assessment.application.port.AttemptRepository;
import com.lms.assessment.application.port.QuizRepository;
import com.lms.assessment.domain.Attempt;
import com.lms.assessment.domain.Quiz;
import com.lms.course.contracts.CourseSummaryQuery;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;

import java.time.Instant;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Điểm các lượt đã nộp của chính người hỏi. Không kèm đề hay đáp án vì câu hỏi còn dùng lại. */
public class AttemptHistoryQuery {

    public record Item(UUID attemptId, UUID courseId, String courseTitle, String quizTitle, int number,
                       Instant submittedAt, int scorePercent, boolean passed) {}

    private final AttemptRepository attempts;
    private final QuizRepository quizzes;
    private final CourseSummaryQuery courses;

    public AttemptHistoryQuery(AttemptRepository attempts, QuizRepository quizzes, CourseSummaryQuery courses) {
        this.attempts = attempts;
        this.quizzes = quizzes;
        this.courses = courses;
    }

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
