package com.lms.presentation.rest.assessment;

import com.lms.application.usecase.assessment.GiveAttemptFeedback;
import com.lms.application.usecase.assessment.DraftQuestions;
import com.lms.application.usecase.assessment.ManageQuestionBank;
import com.lms.application.api.identity.CurrentUserProvider;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
class AssessmentAiController {

    record DraftRequest(@NotBlank @Size(max = 100) String topic,
                        @NotNull ManageQuestionBank.Difficulty difficulty, int count,
                        @Size(max = 20_000) String sourceText, @Size(max = 5) List<UUID> assetIds) {}

    record FeedbackResponse(String text) {}

    record DraftResponse(String topic, ManageQuestionBank.Difficulty difficulty,
                         ManageQuestionBank.QuestionType type, String text,
                         List<QuestionController.OptionResponse> options, List<String> acceptedAnswers) {

        static DraftResponse of(DraftQuestions.Draft d) {
            return new DraftResponse(d.topic(), d.difficulty(), d.type(), d.text(),
                    QuestionController.OptionResponse.of(d.options()), d.acceptedAnswers());
        }
    }

    private final DraftQuestions drafts;
    private final GiveAttemptFeedback feedback;
    private final CurrentUserProvider currentUser;

    AssessmentAiController(DraftQuestions drafts, GiveAttemptFeedback feedback,
                           CurrentUserProvider currentUser) {
        this.drafts = drafts;
        this.feedback = feedback;
        this.currentUser = currentUser;
    }

    @PostMapping("/courses/{courseId}/question-drafts")
    List<DraftResponse> draft(@PathVariable UUID courseId, @Valid @RequestBody DraftRequest request) {
        return drafts.execute(new DraftQuestions.Command(currentUser.require().id(), courseId,
                request.topic().strip(), request.difficulty(), request.count(), request.sourceText(),
                request.assetIds() == null ? List.of() : request.assetIds()))
                .stream().map(DraftResponse::of).toList();
    }

    @PostMapping("/attempts/{attemptId}/feedback")
    FeedbackResponse feedback(@PathVariable UUID attemptId) {
        return new FeedbackResponse(feedback.execute(currentUser.require().id(), attemptId));
    }
}
