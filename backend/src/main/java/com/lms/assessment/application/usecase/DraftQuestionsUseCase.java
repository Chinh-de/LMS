package com.lms.assessment.application.usecase;

import com.lms.assessment.domain.Difficulty;
import com.lms.assessment.domain.Option;
import com.lms.assessment.domain.Question;
import com.lms.assessment.domain.QuestionType;
import com.lms.course.contracts.CourseMembershipQuery;
import com.lms.shared.application.TextGenerator;
import com.lms.shared.kernel.DomainException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Nhờ AI soạn câu hỏi nháp. Không lưu gì: giảng viên xem lại rồi mới thêm vào ngân hàng.
 * Mọi câu phải qua đúng quy tắc của {@link Question} như câu soạn tay.
 */
public class DraftQuestionsUseCase {

    private static final int MAX_COUNT = 10;

    public record Command(UUID actorId, UUID courseId, String topic, Difficulty difficulty, int count,
                          String sourceText) {}

    public record Draft(String topic, Difficulty difficulty, QuestionType type, String text,
                        List<Option> options, List<String> acceptedAnswers) {}

    private final CourseStaff staff;
    private final TextGenerator ai;

    public DraftQuestionsUseCase(CourseMembershipQuery memberships, TextGenerator ai) {
        this.staff = new CourseStaff(memberships);
        this.ai = ai;
    }

    public List<Draft> execute(Command command) {
        staff.requireInstructor(command.actorId(), command.courseId());
        if (command.count() < 1 || command.count() > MAX_COUNT) {
            throw new DomainException("invalid_count", "Mỗi lần soạn từ 1 đến " + MAX_COUNT + " câu");
        }
        var instructions = "Bạn soạn câu hỏi kiểm tra bằng tiếng Việt cho giảng viên đại học. Soạn "
                + command.count() + " câu mức " + command.difficulty() + " về chủ đề \"" + command.topic()
                + "\", chỉ dựa trên tài liệu được đưa. Câu chọn một có đúng một đáp án đúng. Câu chọn "
                + "nhiều có ít nhất một đáp án đúng. Câu đúng sai có hai lựa chọn Đúng và Sai. Câu điền "
                + "ngắn để options rỗng và liệt kê các đáp án chấp nhận. Các loại còn lại để "
                + "acceptedAnswers rỗng.";
        var result = ai.generateObject(
                new TextGenerator.Request(command.actorId(), instructions, command.sourceText()), schema());
        var drafts = new ArrayList<Draft>();
        for (var item : list(result.get("questions"))) {
            toDraft(command, item).ifPresent(drafts::add);
        }
        if (drafts.isEmpty()) {
            throw new DomainException("ai_no_usable_question", "AI không soạn được câu nào hợp lệ, hãy thử lại");
        }
        return drafts.stream().limit(command.count()).toList();
    }

    private static java.util.Optional<Draft> toDraft(Command command, Object raw) {
        try {
            var map = (Map<?, ?>) raw;
            var options = list(map.get("options")).stream()
                    .map(o -> (Map<?, ?>) o)
                    .map(o -> new Option((String) o.get("text"), Boolean.TRUE.equals(o.get("correct"))))
                    .toList();
            var accepted = list(map.get("acceptedAnswers")).stream().map(Objects::toString).toList();
            var question = new Question(UUID.randomUUID(), command.courseId(), command.topic(),
                    command.difficulty(), QuestionType.valueOf((String) map.get("type")),
                    (String) map.get("text"), options, accepted);
            return java.util.Optional.of(new Draft(question.topic(), question.difficulty(), question.type(),
                    question.text(), question.options(), question.acceptedAnswers()));
        } catch (DomainException | IllegalArgumentException | ClassCastException | NullPointerException invalid) {
            return java.util.Optional.empty();
        }
    }

    private static List<?> list(Object value) {
        return value instanceof List<?> items ? items : List.of();
    }

    private static Map<String, Object> schema() {
        var option = object(Map.of("text", type("string"), "correct", type("boolean")));
        var question = object(Map.of(
                "type", Map.of("type", "string", "enum",
                        Arrays.stream(QuestionType.values()).map(Enum::name).toList()),
                "text", type("string"),
                "options", Map.of("type", "array", "items", option),
                "acceptedAnswers", Map.of("type", "array", "items", type("string"))));
        return object(Map.of("questions", Map.of("type", "array", "items", question)));
    }

    private static Map<String, Object> type(String name) {
        return Map.of("type", name);
    }

    private static Map<String, Object> object(Map<String, Object> properties) {
        return Map.of("type", "object", "properties", properties,
                "required", properties.keySet().stream().sorted().toList(), "additionalProperties", false);
    }
}
