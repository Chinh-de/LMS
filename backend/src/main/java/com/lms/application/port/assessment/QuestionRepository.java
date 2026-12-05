package com.lms.application.port.assessment;

import com.lms.domain.assessment.Difficulty;
import com.lms.domain.assessment.Question;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;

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

    record TopicCount(String topic, Difficulty difficulty, long available) {}

    /** Số câu theo chủ đề và độ khó, sắp theo chủ đề. */
    List<TopicCount> countByTopic(UUID courseId);
}
