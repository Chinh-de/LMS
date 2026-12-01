package com.lms.shared.infrastructure.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Gemini generateContent, gọi REST bằng HttpClient của JDK. */
final class GeminiClient implements ModelClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiClient.class);
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final Set<String> BLOCKED =
            Set.of("SAFETY", "RECITATION", "BLOCKLIST", "PROHIBITED_CONTENT", "SPII");

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final String apiKey;
    private final URI endpoint;
    private final Duration timeout;

    GeminiClient(String apiKey, String baseUrl, String model) {
        this(apiKey, baseUrl, model, AiConfig.TIMEOUT);
    }

    GeminiClient(String apiKey, String baseUrl, String model, Duration timeout) {
        this.apiKey = apiKey;
        this.endpoint = URI.create(baseUrl + "/v1beta/models/" + model + ":generateContent");
        this.timeout = timeout;
    }

    @Override
    public String complete(String instructions, String input, Map<String, Object> jsonSchema) {
        var generation = new LinkedHashMap<String, Object>();
        generation.put("maxOutputTokens", AiConfig.MAX_OUTPUT_TOKENS);
        if (jsonSchema != null) {
            generation.put("responseMimeType", "application/json");
            generation.put("responseJsonSchema", jsonSchema);
        }
        var body = Map.of(
                "systemInstruction", content(instructions),
                "contents", List.of(content(input)),
                "generationConfig", generation);
        return read(send(JSON.writeValueAsString(body)));
    }

    private static Map<String, Object> content(String text) {
        return Map.of("parts", List.of(Map.of("text", text)));
    }

    private String send(String body) {
        // Khóa đi trong header, không đặt vào URL để không lọt vào log
        var request = HttpRequest.newBuilder(endpoint)
                .timeout(timeout)
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        try {
            var response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.warn("Gemini call failed with status {}", response.statusCode());
                throw AiErrors.failed();
            }
            return response.body();
        } catch (IOException failure) {
            log.warn("Gemini call failed", failure);
            throw AiErrors.failed();
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw AiErrors.failed();
        }
    }

    private static String read(String body) {
        JsonNode root;
        try {
            root = JSON.readTree(body);
        } catch (JacksonException malformed) {
            throw AiErrors.failed();
        }
        // Lời nhắc bị chặn thì không có candidate nào
        if (!root.at("/promptFeedback/blockReason").isMissingNode()) {
            throw AiErrors.refused();
        }
        var candidate = root.at("/candidates/0");
        var finish = candidate.path("finishReason").asString("");
        if (BLOCKED.contains(finish)) {
            throw AiErrors.refused();
        }
        if ("MAX_TOKENS".equals(finish)) {
            throw AiErrors.incomplete();
        }
        var text = new StringBuilder();
        for (var part : candidate.at("/content/parts")) {
            if (!part.path("thought").asBoolean(false)) {
                text.append(part.path("text").asString(""));
            }
        }
        if (text.isEmpty()) {
            throw AiErrors.failed();
        }
        return text.toString();
    }
}
