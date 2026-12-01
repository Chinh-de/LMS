package com.lms.shared.application;

import java.util.Map;
import java.util.UUID;

/**
 * Sinh văn bản bằng mô hình ngôn ngữ, độc lập với nhà cung cấp. Dữ liệu trong {@link Request} được
 * gửi ra dịch vụ bên ngoài: không đưa tên, email hay đáp án vào đó (ADR-0011).
 */
public interface TextGenerator {

    /** {@code requestedBy} chỉ dùng để giới hạn tần suất, không được gửi đi. */
    record Request(UUID requestedBy, String instructions, String material) {}

    boolean available();

    String generate(Request request);

    /** Kết quả là một đối tượng JSON đúng theo {@code jsonSchema}. */
    Map<String, Object> generateObject(Request request, Map<String, Object> jsonSchema);
}
