package com.lms.application.port.media;

import java.nio.file.Path;

/** Đọc chữ trong file tài liệu. Thư viện đọc PDF nằm ở tầng infrastructure. */
public interface DocumentTextExtractor {

    /** Ném {@link com.lms.kernel.DomainException} mã {@code document_unreadable} khi file hỏng. */
    String extractText(Path file);
}
