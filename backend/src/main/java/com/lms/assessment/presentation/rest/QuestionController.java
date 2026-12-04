package com.lms.assessment.presentation.rest;

import com.lms.assessment.application.usecase.ManageQuestionBank;
import com.lms.identity.contracts.CurrentUserProvider;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;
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

    record QuestionResponse(UUID id, UUID courseId, String topic, ManageQuestionBank.Difficulty difficulty,
                            ManageQuestionBank.QuestionType type, String text,
                            List<ManageQuestionBank.Option> options, List<String> acceptedAnswers) {

        static QuestionResponse of(ManageQuestionBank.Item q) {
            return new QuestionResponse(q.id(), q.courseId(), q.topic(), q.difficulty(), q.type(), q.text(),
                    q.options(), q.acceptedAnswers());
        }
    }

    private final ManageQuestionBank bank;
    private final CurrentUserProvider currentUser;

    QuestionController(ManageQuestionBank bank, CurrentUserProvider currentUser) {
        this.bank = bank;
        this.currentUser = currentUser;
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

    // Quy tắc dữ liệu nằm trong Question, nên request dùng thẳng Draft của use case
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    CreatedResponse add(@PathVariable UUID courseId, @RequestBody ManageQuestionBank.Draft draft) {
        return new CreatedResponse(bank.add(actor(), courseId, draft));
    }

    @PutMapping("/{questionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void update(@PathVariable UUID courseId, @PathVariable UUID questionId,
                @RequestBody ManageQuestionBank.Draft draft) {
        bank.update(actor(), courseId, questionId, draft);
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
