package com.lms.application.usecase.assessment;

import com.lms.application.usecase.assessment.ManageQuestionBank.QuestionType;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Học viên làm bài: bắt đầu, tự lưu, nộp; và tự nộp khi hết giờ. */
public interface TakeQuiz {

    /** {@code selected}: vị trí lựa chọn trong bản chụp đề. {@code text}: câu trả lời điền ngắn. */
    record Answer(List<Integer> selected, String text) {

        public Answer {
            selected = new com.lms.domain.assessment.Answer(selected, text).selected();
        }
    }

    record Question(UUID questionId, QuestionType type, String text, List<String> options) {}

    /** Những gì học viên được thấy. Không có trường nào mang đáp án đúng, kể cả sau khi nộp. */
    record View(UUID attemptId, UUID quizId, String title, int number, Instant startedAt,
                Instant deadline, long revision, List<Question> questions, Map<UUID, Answer> answers,
                Instant submittedAt, Integer scorePercent) {}

    View start(UUID studentId, UUID courseId, UUID quizId);

    View view(UUID studentId, UUID attemptId);

    View save(UUID studentId, UUID attemptId, long revision, Map<UUID, Answer> answers);

    /** {@code revision} và {@code answers} null nghĩa là nộp bản đã tự lưu. */
    View submit(UUID studentId, UUID attemptId, Long revision, Map<UUID, Answer> answers);

    /** Nộp các lượt đã quá hạn. Trả về số lượt vừa nộp. */
    int submitExpired();
}
