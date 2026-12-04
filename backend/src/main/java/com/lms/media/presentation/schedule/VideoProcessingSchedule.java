package com.lms.media.presentation.schedule;

import com.lms.media.application.usecase.ProcessVideo;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Chỉ worker xử lý video, mỗi lúc một video: lần chạy sau bắt đầu khi lần trước đã xong. */
@Component
@Profile("worker")
class VideoProcessingSchedule {

    private final ProcessVideo processVideo;

    VideoProcessingSchedule(ProcessVideo processVideo) {
        this.processVideo = processVideo;
    }

    @Scheduled(fixedDelay = 5_000)
    void run() {
        processVideo.processNext();
    }
}
