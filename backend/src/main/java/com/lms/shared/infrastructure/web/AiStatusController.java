package com.lms.shared.infrastructure.web;

import com.lms.shared.application.TextGenerator;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Để web chỉ hiện nút AI khi máy chủ đã cấu hình. */
@RestController
class AiStatusController {

    record Status(boolean available) {}

    private final TextGenerator ai;

    AiStatusController(TextGenerator ai) {
        this.ai = ai;
    }

    @GetMapping("/api/v1/ai/status")
    Status status() {
        return new Status(ai.available());
    }
}
