package com.lms.application.query.assessment;

import com.lms.application.api.assessment.QuizResults;
import com.lms.application.port.assessment.AttemptRepository;
import com.lms.application.port.assessment.QuizRepository;
import com.lms.domain.assessment.Attempt;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public class QuizResultsQuery implements QuizResults {

    private final QuizRepository quizzes;
    private final AttemptRepository attempts;

    public QuizResultsQuery(QuizRepository quizzes, AttemptRepository attempts) {
        this.quizzes = quizzes;
        this.attempts = attempts;
    }

    @Override
    public Set<UUID> passedStudents(UUID courseId, UUID quizId) {
        var quiz = quizzes.findById(quizId);
        if (quiz.isEmpty()) {
            return Set.of();
        }
        // Lượt đã theo thứ tự số lượt, nên "lượt gần nhất" là phần tử cuối
        var scoresByStudent = attempts.findSubmittedInCourse(courseId).stream()
                .filter(a -> a.quizId().equals(quizId))
                .collect(Collectors.groupingBy(Attempt::studentId, Collectors.flatMapping(
                        a -> a.scorePercent().stream(), Collectors.toList())));
        return scoresByStudent.entrySet().stream()
                .filter(e -> quiz.get().gradePolicy().gradeOf(e.getValue()) >= quiz.get().passPercent())
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }
}
