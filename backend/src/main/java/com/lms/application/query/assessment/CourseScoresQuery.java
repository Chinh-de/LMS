package com.lms.application.query.assessment;

import com.lms.application.port.assessment.AssignmentRepository;
import com.lms.application.port.assessment.AttemptRepository;
import com.lms.application.port.assessment.QuizRepository;
import com.lms.application.api.assessment.CourseScores;
import com.lms.domain.assessment.Assignment;
import com.lms.domain.assessment.Attempt;
import com.lms.domain.assessment.Quiz;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

public class CourseScoresQuery implements CourseScores {

    private record StudentQuiz(UUID studentId, UUID quizId) {}

    private final QuizRepository quizzes;
    private final AttemptRepository attempts;
    private final AssignmentRepository assignments;

    public CourseScoresQuery(QuizRepository quizzes, AttemptRepository attempts,
                             AssignmentRepository assignments) {
        this.quizzes = quizzes;
        this.attempts = attempts;
        this.assignments = assignments;
    }

    @Override
    public Map<UUID, Integer> averagePercentByStudent(UUID courseId) {
        var grades = new HashMap<UUID, List<Integer>>();
        addQuizGrades(courseId, grades);
        addAssignmentGrades(courseId, grades);
        return grades.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey,
                e -> (int) e.getValue().stream().mapToInt(Integer::intValue).average().orElse(0)));
    }

    private void addQuizGrades(UUID courseId, Map<UUID, List<Integer>> grades) {
        var attemptsByStudentQuiz = attempts.findSubmittedInCourse(courseId).stream()
                .collect(Collectors.groupingBy(a -> new StudentQuiz(a.studentId(), a.quizId()),
                        LinkedHashMap::new, Collectors.toList()));
        var definitions = new HashMap<UUID, Quiz>();
        attemptsByStudentQuiz.forEach((key, taken) -> {
            // Khóa nhân bản dùng lại bài kiểm tra của khóa gốc nên phải tra theo mã, không theo khóa
            var quiz = definitions.computeIfAbsent(key.quizId(), id -> quizzes.findById(id).orElseThrow());
            var scores = taken.stream().map(Attempt::scorePercent).flatMap(java.util.Optional::stream).toList();
            grades.computeIfAbsent(key.studentId(), id -> new ArrayList<>())
                    .add(quiz.gradePolicy().gradeOf(scores));
        });
    }

    private void addAssignmentGrades(UUID courseId, Map<UUID, List<Integer>> grades) {
        var byId = assignments.findByCourse(courseId).stream()
                .collect(Collectors.toMap(Assignment::id, Function.identity()));
        for (var submission : assignments.findSubmissionsInCourse(courseId)) {
            submission.grade().ifPresent(grade -> grades
                    .computeIfAbsent(submission.studentId(), id -> new ArrayList<>())
                    .add(grade.score() * 100 / byId.get(submission.assignmentId()).maxScore()));
        }
    }
}
