package com.lms.shared.infrastructure.ai;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.core.JsonValue;
import com.anthropic.errors.AnthropicException;
import com.anthropic.models.messages.JsonOutputFormat;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.StopReason;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.Map;
import java.util.stream.Collectors;

/** Claude Messages API, qua SDK Java chính thức. */
final class ClaudeClient implements ModelClient {

    private static final Logger log = LoggerFactory.getLogger(ClaudeClient.class);

    private final AnthropicClient client;
    private final String model;

    ClaudeClient(String apiKey, String baseUrl, String model, Duration timeout) {
        this.client = AnthropicOkHttpClient.builder()
                .apiKey(apiKey).baseUrl(baseUrl).timeout(timeout).maxRetries(1).build();
        this.model = model;
    }

    @Override
    public String complete(String instructions, String input, Map<String, Object> jsonSchema) {
        var params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(AiConfig.MAX_OUTPUT_TOKENS)
                .system(instructions)
                .addUserMessage(input);
        if (jsonSchema != null) {
            var schema = JsonOutputFormat.Schema.builder();
            jsonSchema.forEach((key, value) -> schema.putAdditionalProperty(key, JsonValue.from(value)));
            params.outputConfig(OutputConfig.builder()
                    .format(JsonOutputFormat.builder().schema(schema.build()).build())
                    .build());
        }
        Message response;
        try {
            response = client.messages().create(params.build());
        } catch (AnthropicException failure) {
            log.warn("Claude call failed", failure);
            throw AiErrors.failed();
        }
        var stop = response.stopReason().orElse(null);
        if (StopReason.REFUSAL.equals(stop)) {
            throw AiErrors.refused();
        }
        if (StopReason.MAX_TOKENS.equals(stop)) {
            throw AiErrors.incomplete();
        }
        return response.content().stream()
                .flatMap(block -> block.text().stream())
                .map(block -> block.text())
                .collect(Collectors.joining());
    }
}
