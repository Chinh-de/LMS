package com.lms.assessment.presentation.schedule;

import com.lms.assessment.application.usecase.TakeQuiz;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Chạy ở worker. Nếu worker tắt, lượt quá hạn vẫn được chấm khi học viên mở lại bài. */
@Component
@Profile("worker")
class AutoSubmitSchedule {

    private final TakeQuiz attempts;

    AutoSubmitSchedule(TakeQuiz attempts) {
        this.attempts = attempts;
    }

    @Scheduled(fixedDelayString = "${lms.assessment.auto-submit-delay:PT10S}")
    void run() {
        attempts.submitExpired();
    }
}
