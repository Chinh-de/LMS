package com.lms.assessment.application.port;

import com.lms.assessment.domain.Difficulty;
import com.lms.assessment.domain.Question;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface QuestionRepository {

    Optional<Question> findById(UUID id);

    /** Toàn bộ ngân hàng của khóa, dùng để sinh đề. */
    List<Question> findAll(UUID courseId);

    void add(Question question);

    void update(Question question);

    void delete(UUID id);

    /** {@code topic} và {@code difficulty} bằng null nghĩa là không lọc. */
    PageResult<Question> find(UUID courseId, String topic, Difficulty difficulty, PageQuery page);
}
