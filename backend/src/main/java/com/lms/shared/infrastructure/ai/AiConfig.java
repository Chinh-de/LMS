package com.lms.shared.infrastructure.ai;

import com.lms.shared.application.TextGenerator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.Duration;
import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

/** Chọn nhà cung cấp theo cấu hình. Không có khóa thì mọi tính năng AI tắt. */
@Configuration(proxyBeanMethods = false)
class AiConfig {

    static final long MAX_OUTPUT_TOKENS = 16_000;
    // Người dùng đang chờ trên trình duyệt nên không đợi lâu hơn mức này
    static final Duration TIMEOUT = Duration.ofSeconds(90);

    enum Provider {
        CLAUDE("https://api.anthropic.com", "claude-opus-5-5"),
        GEMINI("https://generativelanguage.googleapis.com", "gemini-3.1-flash-lite");

        private final String baseUrl;
        private final String model;

        Provider(String baseUrl, String model) {
            this.baseUrl = baseUrl;
            this.model = model;
        }

        static Provider of(String name) {
            return Arrays.stream(values()).filter(p -> p.name().equalsIgnoreCase(name.strip())).findFirst()
                    .orElseThrow(() -> new IllegalStateException("lms.ai.provider phải là một trong: "
                            + Arrays.stream(values()).map(p -> p.name().toLowerCase(Locale.ROOT))
                                    .collect(Collectors.joining(", "))));
        }

        /** Để trống model hoặc địa chỉ thì dùng giá trị mặc định của nhà cung cấp. */
        ModelClient connect(String apiKey, String baseUrl, String model) {
            var url = baseUrl.isBlank() ? this.baseUrl : baseUrl.strip();
            var chosen = model.isBlank() ? this.model : model.strip();
            return switch (this) {
                case CLAUDE -> new ClaudeClient(apiKey, url, chosen, TIMEOUT);
                case GEMINI -> new GeminiClient(apiKey, url, chosen);
            };
        }
    }

    @Bean
    TextGenerator textGenerator(@Value("${lms.ai.provider}") String provider,
                                @Value("${lms.ai.api-key}") String apiKey,
                                @Value("${lms.ai.base-url}") String baseUrl,
                                @Value("${lms.ai.model}") String model,
                                @Value("${lms.ai.requests-per-hour}") int requestsPerHour, Clock clock) {
        // Kiểm tên nhà cung cấp cả khi chưa có khóa, để gõ sai là biết ngay lúc khởi động
        var chosen = Provider.of(provider);
        var client = apiKey.isBlank() ? null : chosen.connect(apiKey.strip(), baseUrl, model);
        return new GuardedTextGenerator(client, new HourlyQuota(requestsPerHour, clock));
    }
}
