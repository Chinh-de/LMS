package com.lms.assessment.application.usecase;

import com.lms.assessment.domain.Difficulty;
import com.lms.assessment.domain.GradePolicy;
import com.lms.assessment.domain.QuestionType;
import com.lms.assessment.domain.ScoringMode;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Enum khai báo lại cho presentation phải khớp domain, kể cả thứ tự: code đổi giữa hai bên theo tên. */
class AssessmentEnumsTest {

    @Test
    void difficultiesMatchDomain() {
        assertThat(names(ManageQuestionBank.Difficulty.values())).isEqualTo(names(Difficulty.values()));
    }

    @Test
    void questionTypesMatchDomain() {
        assertThat(names(ManageQuestionBank.QuestionType.values())).isEqualTo(names(QuestionType.values()));
    }

    @Test
    void scoringModesMatchDomain() {
        assertThat(names(ManageQuizzes.ScoringMode.values())).isEqualTo(names(ScoringMode.values()));
    }

    @Test
    void gradePoliciesMatchDomain() {
        assertThat(names(ManageQuizzes.GradePolicy.values())).isEqualTo(names(GradePolicy.values()));
    }

    private static List<String> names(Enum<?>[] values) {
        return Arrays.stream(values).map(Enum::name).toList();
    }
}
