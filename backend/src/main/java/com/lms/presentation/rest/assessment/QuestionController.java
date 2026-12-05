package com.lms.presentation.rest.assessment;

import com.lms.application.usecase.assessment.ManageQuestionBank;
import com.lms.application.api.identity.CurrentUserProvider;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/courses/{courseId}/questions")
class QuestionController {

    record CreatedResponse(UUID id) {}

    record OptionRequest(String text, boolean correct) {}

    record QuestionRequest(String topic, ManageQuestionBank.Difficulty difficulty,
                           ManageQuestionBank.QuestionType type, String text,
                           List<OptionRequest> options, List<String> acceptedAnswers) {

        ManageQuestionBank.Draft toDraft() {
            var choices = options == null ? null : options.stream()
                    .map(o -> o == null ? null : new ManageQuestionBank.Option(o.text(), o.correct()))
                    .toList();
            return new ManageQuestionBank.Draft(topic, difficulty, type, text, choices, acceptedAnswers);
        }
    }

    record OptionResponse(String text, boolean correct) {

        static List<OptionResponse> of(List<ManageQuestionBank.Option> options) {
            return options.stream().map(o -> new OptionResponse(o.text(), o.correct())).toList();
        }
    }

    record QuestionResponse(UUID id, UUID courseId, String topic, ManageQuestionBank.Difficulty difficulty,
                            ManageQuestionBank.QuestionType type, String text,
                            List<OptionResponse> options, List<String> acceptedAnswers) {

        static QuestionResponse of(ManageQuestionBank.Item q) {
            return new QuestionResponse(q.id(), q.courseId(), q.topic(), q.difficulty(), q.type(), q.text(),
                    OptionResponse.of(q.options()), q.acceptedAnswers());
        }
    }

    private final ManageQuestionBank bank;
    private final CurrentUserProvider currentUser;

    QuestionController(ManageQuestionBank bank, CurrentUserProvider currentUser) {
        this.bank = bank;
        this.currentUser = currentUser;
    }

    record TopicCountResponse(String topic, ManageQuestionBank.Difficulty difficulty, long available) {}

    @GetMapping("/topics")
    List<TopicCountResponse> topics(@PathVariable UUID courseId) {
        return bank.topics(actor(), courseId).stream()
                .map(c -> new TopicCountResponse(c.topic(), c.difficulty(), c.available())).toList();
    }

    @GetMapping
    PageResult<QuestionResponse> list(@PathVariable UUID courseId,
                              @RequestParam(required = false) String topic,
                              @RequestParam(required = false) ManageQuestionBank.Difficulty difficulty,
                              @RequestParam(defaultValue = "0") int page,
                              @RequestParam(defaultValue = "20") int size) {
        var found = bank.list(actor(), courseId, topic, difficulty, new PageQuery(page, size));
        return new PageResult<>(found.items().stream().map(QuestionResponse::of).toList(),
                found.page(), found.size(), found.total());
    }

    // Quy tắc dữ liệu của câu hỏi nằm trong domain, use case kiểm
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    CreatedResponse add(@PathVariable UUID courseId, @RequestBody QuestionRequest request) {
        return new CreatedResponse(bank.add(actor(), courseId, request.toDraft()));
    }

    @PutMapping("/{questionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void update(@PathVariable UUID courseId, @PathVariable UUID questionId,
                @RequestBody QuestionRequest request) {
        bank.update(actor(), courseId, questionId, request.toDraft());
    }

    @DeleteMapping("/{questionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID courseId, @PathVariable UUID questionId) {
        bank.delete(actor(), courseId, questionId);
    }

    private UUID actor() {
        return currentUser.require().id();
    }
}
