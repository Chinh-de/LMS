package com.lms.assessment.presentation.rest;

import com.lms.assessment.application.usecase.QuestionBankUseCases;
import com.lms.assessment.domain.Difficulty;
import com.lms.assessment.domain.Question;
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

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/courses/{courseId}/questions")
class QuestionController {

    record CreatedResponse(UUID id) {}

    private final QuestionBankUseCases bank;
    private final CurrentUserProvider currentUser;

    QuestionController(QuestionBankUseCases bank, CurrentUserProvider currentUser) {
        this.bank = bank;
        this.currentUser = currentUser;
    }

    @GetMapping
    PageResult<Question> list(@PathVariable UUID courseId,
                              @RequestParam(required = false) String topic,
                              @RequestParam(required = false) Difficulty difficulty,
                              @RequestParam(defaultValue = "0") int page,
                              @RequestParam(defaultValue = "20") int size) {
        return bank.list(actor(), courseId, topic, difficulty, new PageQuery(page, size));
    }

    // Quy tắc dữ liệu nằm trong Question, nên request dùng thẳng Draft của use case
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    CreatedResponse add(@PathVariable UUID courseId, @RequestBody QuestionBankUseCases.Draft draft) {
        return new CreatedResponse(bank.add(actor(), courseId, draft));
    }

    @PutMapping("/{questionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void update(@PathVariable UUID courseId, @PathVariable UUID questionId,
                @RequestBody QuestionBankUseCases.Draft draft) {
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
