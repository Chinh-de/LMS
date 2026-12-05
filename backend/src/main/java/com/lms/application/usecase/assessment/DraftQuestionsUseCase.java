package com.lms.application.usecase.assessment;

import com.lms.application.usecase.assessment.ManageQuestionBank.Difficulty;
import com.lms.application.usecase.assessment.ManageQuestionBank.QuestionType;
import com.lms.domain.assessment.Question;
import com.lms.application.api.course.CourseMembershipQuery;
import com.lms.application.api.course.CourseRole;
import com.lms.application.api.media.DocumentTextQuery;
import com.lms.application.api.media.MediaAssetQuery;
import com.lms.application.shared.TextGenerator;
import com.lms.kernel.DomainException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Mọi câu AI soạn phải qua đúng quy tắc của {@link Question} như câu soạn tay. */
public class DraftQuestionsUseCase implements DraftQuestions {

    private static final int MAX_COUNT = 10;
    /** Giới hạn tài liệu gửi cho AI, giống ô tự nhập trên web. */
    private static final int MAX_SOURCE = 20_000;

    private final CourseMembershipQuery memberships;
    private final CourseStaff staff;
    private final TextGenerator ai;
    private final MediaAssetQuery assets;
    private final DocumentTextQuery documents;

    public DraftQuestionsUseCase(CourseMembershipQuery memberships, TextGenerator ai, MediaAssetQuery assets,
                                 DocumentTextQuery documents) {
        this.memberships = memberships;
        this.staff = new CourseStaff(memberships);
        this.ai = ai;
        this.assets = assets;
        this.documents = documents;
    }

    @Override
    public List<Draft> execute(Command command) {
        staff.requireInstructor(command.actorId(), command.courseId());
        if (command.count() < 1 || command.count() > MAX_COUNT) {
            throw new DomainException("invalid_count", "Mỗi lần soạn từ 1 đến " + MAX_COUNT + " câu");
        }
        var source = source(command);
        var instructions = "Bạn soạn câu hỏi kiểm tra bằng tiếng Việt cho giảng viên đại học. Soạn "
                + command.count() + " câu mức " + command.difficulty() + " về chủ đề \"" + command.topic()
                + "\", chỉ dựa trên tài liệu được đưa. Câu chọn một có đúng một đáp án đúng. Câu chọn "
                + "nhiều có ít nhất một đáp án đúng. Câu đúng sai có hai lựa chọn Đúng và Sai. Câu điền "
                + "ngắn để options rỗng và liệt kê các đáp án chấp nhận. Các loại còn lại để "
                + "acceptedAnswers rỗng.";
        var result = ai.generateObject(
                new TextGenerator.Request(command.actorId(), instructions, source), schema());
        var drafts = new ArrayList<Draft>();
        for (var item : list(result.get("questions"))) {
            toDraft(command, item).ifPresent(drafts::add);
        }
        if (drafts.isEmpty()) {
            throw new DomainException("ai_no_usable_question", "AI không soạn được câu nào hợp lệ, hãy thử lại");
        }
        return drafts.stream().limit(command.count()).toList();
    }

    /** Ghép văn bản tự nhập với chữ trong tài liệu, sau khi kiểm tra quyền dùng từng tài liệu. */
    private String source(Command command) {
        command.assetIds().forEach(id -> requireUsableDocument(command.actorId(), command.courseId(), id));
        var parts = new ArrayList<String>();
        if (command.sourceText() != null && !command.sourceText().isBlank()) {
            parts.add(command.sourceText().strip());
        }
        command.assetIds().forEach(id -> parts.add(documents.textOf(id)));
        var source = String.join("\n\n", parts);
        if (source.isEmpty()) {
            throw new DomainException("source_required", "Hãy nhập tài liệu hoặc chọn file làm nguồn");
        }
        if (source.length() > MAX_SOURCE) {
            throw new DomainException("source_too_long", "Tài liệu nguồn có " + source.length()
                    + " ký tự, tối đa " + MAX_SOURCE + ". Hãy bớt file hoặc rút gọn đoạn văn");
        }
        return source;
    }

    /**
     * Chỉ dùng tài liệu PDF của khóa này, hoặc của khóa mà người soạn là giảng viên (khóa nhân bản dùng lại
     * file khóa gốc). Cùng một lỗi cho "không có" và "không có quyền", để không dò được mã file.
     */
    private void requireUsableDocument(UUID actorId, UUID courseId, UUID assetId) {
        boolean usable = assets.find(assetId)
                .filter(a -> a.usable() && !a.video() && !a.image())
                .filter(a -> a.courseId().equals(courseId) || memberships.roleOf(actorId, a.courseId())
                        .filter(role -> role == CourseRole.INSTRUCTOR).isPresent())
                .isPresent();
        if (!usable) {
            throw new DomainException("asset_not_usable", "Không dùng được file này làm nguồn");
        }
    }

    private static java.util.Optional<Draft> toDraft(Command command, Object raw) {
        try {
            var map = (Map<?, ?>) raw;
            var options = list(map.get("options")).stream()
                    .map(o -> (Map<?, ?>) o)
                    .map(o -> new com.lms.domain.assessment.Option((String) o.get("text"),
                            Boolean.TRUE.equals(o.get("correct"))))
                    .toList();
            var accepted = list(map.get("acceptedAnswers")).stream().map(Objects::toString).toList();
            var question = new Question(UUID.randomUUID(), command.courseId(), command.topic(),
                    QuestionBankUseCases.domain(command.difficulty()),
                    com.lms.domain.assessment.QuestionType.valueOf((String) map.get("type")),
                    (String) map.get("text"), options, accepted);
            return java.util.Optional.of(new Draft(question.topic(), command.difficulty(),
                    QuestionType.valueOf(question.type().name()), question.text(),
                    QuestionBankUseCases.options(question.options()), question.acceptedAnswers()));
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
