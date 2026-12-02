# Adapter: nhà cung cấp AI

## Vấn đề
Claude (SDK Java) và Gemini (REST) khác nhau về định dạng yêu cầu, cách gửi khóa, cách báo bị chặn hay bị cắt.

## Vai trò
| Vai trò GoF | Trong dự án |
| --- | --- |
| Target | `ModelClient` |
| Adapter | `ClaudeClient`, `GeminiClient` |
| Adaptee | SDK Anthropic; REST `generateContent` |
| Client | `GuardedTextGenerator`, cài port `TextGenerator` |

## Mã

### 1. Giao diện chung
`backend/src/main/java/com/lms/shared/infrastructure/ai/ModelClient.java`

```java
/** Một lượt gọi tới một nhà cung cấp. Mỗi nhà cung cấp có một adapter. */
interface ModelClient {

    /**
     * Trả về văn bản; khi {@code jsonSchema} khác null thì văn bản là JSON đúng schema đó. Ném
     * DomainException mã ai_refused, ai_incomplete hoặc ai_failed.
     */
    String complete(String instructions, String input, Map<String, Object> jsonSchema);
}
```

### 2. Adapter Claude
`backend/src/main/java/com/lms/shared/infrastructure/ai/ClaudeClient.java`

```java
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
```

### 3. Adapter Gemini
`backend/src/main/java/com/lms/shared/infrastructure/ai/GeminiClient.java`

```java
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
```

`backend/src/main/java/com/lms/shared/infrastructure/ai/GeminiClient.java`

```java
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
```

### 4. Chọn adapter theo cấu hình
`backend/src/main/java/com/lms/shared/infrastructure/ai/AiConfig.java`

```java
/** Để trống model hoặc địa chỉ thì dùng giá trị mặc định của nhà cung cấp. */
ModelClient connect(String apiKey, String baseUrl, String model) {
    var url = baseUrl.isBlank() ? this.baseUrl : baseUrl.strip();
    var chosen = model.isBlank() ? this.model : model.strip();
    return switch (this) {
        case CLAUDE -> new ClaudeClient(apiKey, url, chosen, TIMEOUT);
        case GEMINI -> new GeminiClient(apiKey, url, chosen);
    };
}
```

## Lợi ích
Hai bên đổi lỗi về cùng ba mã `ai_refused`, `ai_incomplete`, `ai_failed`; module nghiệp vụ không biết đang dùng
nhà cung cấp nào.

**Bằng chứng:** `AiFeaturesIT`, `GeminiClientTest` (máy chủ giả).
