package com.lms.learning.application.query;

import com.lms.learning.domain.enrollment.LockReason;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Enum khai báo lại cho presentation phải khớp domain, kể cả thứ tự: code đổi giữa hai bên theo tên. */
class LearningEnumsTest {

    @Test
    void lockReasonsMatchDomain() {
        assertThat(names(ViewLearning.LockReason.values())).isEqualTo(names(LockReason.values()));
    }

    private static List<String> names(Enum<?>[] values) {
        return Arrays.stream(values).map(Enum::name).toList();
    }
}
