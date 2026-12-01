package com.lms.shared.infrastructure.ai;

import java.util.Map;

/** Một lượt gọi tới một nhà cung cấp. Mỗi nhà cung cấp có một adapter. */
interface ModelClient {

    /**
     * Trả về văn bản; khi {@code jsonSchema} khác null thì văn bản là JSON đúng schema đó. Ném
     * DomainException mã ai_refused, ai_incomplete hoặc ai_failed.
     */
    String complete(String instructions, String input, Map<String, Object> jsonSchema);
}
