package com.lms.application.usecase.assessment;

import java.util.UUID;

/** Gợi ý ôn tập cho một lượt đã nộp. */
public interface GiveAttemptFeedback {

    String execute(UUID studentId, UUID attemptId);
}
