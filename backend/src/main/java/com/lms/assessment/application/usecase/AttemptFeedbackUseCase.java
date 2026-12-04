package com.lms.assessment.application.usecase;

import com.lms.assessment.application.port.AttemptRepository;
import com.lms.assessment.application.port.QuizRepository;
import com.lms.assessment.domain.Answer;
import com.lms.assessment.domain.Attempt;
import com.lms.assessment.domain.PaperQuestion;
import com.lms.assessment.domain.ScoringStrategy;
import com.lms.shared.application.TextGenerator;
import com.lms.shared.application.UnitOfWork;
import com.lms.shared.kernel.DomainException;
import com.lms.shared.kernel.ForbiddenException;
import com.lms.shared.kernel.NotFoundException;

import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Gợi ý ôn tập sau khi nộp. Không gửi đáp án đúng: câu hỏi còn dùng cho lượt sau, và AI không
 * có đáp án thì không thể lỡ lộ ra.
 */
public class AttemptFeedbackUseCase implements GiveAttemptFeedback {

    private static final String INSTRUCTIONS = "Bạn là trợ giảng. Dựa vào kết quả từng câu, viết nhận xét "
            + "ngắn bằng tiếng Việt (tối đa 150 chữ): phần nào học viên đã nắm, phần nào cần ôn lại. "
            + "Không đưa ra đáp án của bất kỳ câu nào.";

    private final AttemptRepository attempts;
    private final QuizRepository quizzes;
    private final UnitOfWork unitOfWork;
    private final TextGenerator ai;

    public AttemptFeedbackUseCase(AttemptRepository attempts, QuizRepository quizzes, UnitOfWork unitOfWork,
                                  TextGenerator ai) {
        this.attempts = attempts;
        this.quizzes = quizzes;
        this.unitOfWork = unitOfWork;
        this.ai = ai;
    }

    @Override
    public String execute(UUID studentId, UUID attemptId) {
        // Đọc xong rồi mới gọi AI, để không giữ khóa dòng và kết nối CSDL trong lúc chờ
        var material = unitOfWork.execute(() -> describe(studentId, attemptId));
        return ai.generate(new TextGenerator.Request(studentId, INSTRUCTIONS, material));
    }

    private String describe(UUID studentId, UUID attemptId) {
        var attempt = attempts.findForUpdate(attemptId)
                .orElseThrow(() -> new NotFoundException("attempt_not_found", "Không tìm thấy lượt làm bài"));
        if (!attempt.studentId().equals(studentId)) {
            throw new ForbiddenException("not_your_attempt", "Đây không phải lượt làm bài của bạn");
        }
        if (attempt.submittedAt().isEmpty()) {
            throw new DomainException("attempt_not_submitted", "Nộp bài rồi mới xem được nhận xét");
        }
        var scoring = quizzes.findById(attempt.quizId())
                .orElseThrow(() -> new NotFoundException("quiz_not_found", "Không tìm thấy bài kiểm tra"))
                .scoringMode().strategy();
        return attempt.paper().stream()
                .map(question -> line(attempt, question, scoring))
                .collect(Collectors.joining("\n"));
    }

    private static String line(Attempt attempt, PaperQuestion question, ScoringStrategy scoring) {
        var answer = attempt.answers().get(question.questionId());
        var result = answer == null ? "bỏ trống"
                : scoring.score(question, answer) >= 1 ? "đúng" : "chưa đúng hoàn toàn";
        return "Câu: " + question.text() + " | Học viên trả lời: " + chosen(question, answer)
                + " | Kết quả: " + result;
    }

    private static String chosen(PaperQuestion question, Answer answer) {
        if (answer == null) {
            return "";
        }
        if (answer.text() != null) {
            return answer.text();
        }
        return answer.selected().stream().sorted()
                .map(index -> question.options().get(index).text())
                .collect(Collectors.joining("; "));
    }
}
