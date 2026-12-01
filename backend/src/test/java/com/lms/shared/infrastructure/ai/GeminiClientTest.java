package com.lms.shared.infrastructure.ai;

import com.lms.shared.kernel.DomainException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GeminiClientTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private HttpServer server;
    private volatile int status = 200;
    private volatile String response;
    private volatile String path;
    private volatile String key;
    private volatile JsonNode sent;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            path = exchange.getRequestURI().toString();
            key = exchange.getRequestHeaders().getFirst("x-goog-api-key");
            sent = JSON.readTree(exchange.getRequestBody().readAllBytes());
            var body = response.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        response = candidate("STOP", "{\"text\":\"suy nghĩ\",\"thought\":true},{\"text\":\"Xin \"},{\"text\":\"chào\"}");
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private static String candidate(String finishReason, String parts) {
        return "{\"candidates\":[{\"content\":{\"parts\":[" + parts + "]},\"finishReason\":\"" + finishReason + "\"}]}";
    }

    private ModelClient client() {
        return new GeminiClient("khoa-thu", "http://127.0.0.1:" + server.getAddress().getPort(),
                "gemini-3.1-flash-lite");
    }

    @Test
    void sendsTheKeyInAHeaderAndJoinsVisibleParts() {
        assertThat(client().complete("chỉ dẫn", "dữ liệu", null)).isEqualTo("Xin chào");

        assertThat(path).isEqualTo("/v1beta/models/gemini-3.1-flash-lite:generateContent");
        assertThat(key).isEqualTo("khoa-thu");
        assertThat(sent.at("/systemInstruction/parts/0/text").asString()).isEqualTo("chỉ dẫn");
        assertThat(sent.at("/contents/0/parts/0/text").asString()).isEqualTo("dữ liệu");
        assertThat(sent.at("/generationConfig/responseMimeType").isMissingNode()).isTrue();
    }

    @Test
    void asksForJsonMatchingTheSchema() {
        client().complete("a", "b", Map.of("type", "object", "required", List.of("questions")));

        assertThat(sent.at("/generationConfig/responseMimeType").asString()).isEqualTo("application/json");
        assertThat(sent.at("/generationConfig/responseJsonSchema/required/0").asString()).isEqualTo("questions");
    }

    @Test
    void mapsBlockedTruncatedAndFailedResponsesToDomainErrors() {
        for (var expected : Map.of(
                candidate("SAFETY", ""), "ai_refused",
                "{\"promptFeedback\":{\"blockReason\":\"PROHIBITED_CONTENT\"}}", "ai_refused",
                candidate("MAX_TOKENS", "{\"text\":\"dở dang\"}"), "ai_incomplete",
                candidate("STOP", ""), "ai_failed",
                "khong phai json", "ai_failed").entrySet()) {
            response = expected.getKey();
            assertCode(expected.getValue());
        }
        status = 429;
        response = "{\"error\":{\"message\":\"quota\"}}";
        assertCode("ai_failed");
    }

    private void assertCode(String code) {
        assertThatThrownBy(() -> client().complete("a", "b", null))
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.code()).isEqualTo(code));
    }
}
