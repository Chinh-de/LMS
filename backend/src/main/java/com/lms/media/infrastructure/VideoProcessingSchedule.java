package com.lms.media.infrastructure;

import com.lms.media.application.usecase.ProcessVideoUseCase;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Chỉ worker xử lý video, mỗi lúc một video: lần chạy sau bắt đầu khi lần trước đã xong. */
@Component
@Profile("worker")
class VideoProcessingSchedule {

    private final ProcessVideoUseCase processVideo;

    VideoProcessingSchedule(ProcessVideoUseCase processVideo) {
        this.processVideo = processVideo;
    }

    @Scheduled(fixedDelay = 5_000)
    void run() {
        processVideo.processNext();
    }
}
