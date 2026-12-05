package com.lms.application.api.media;

import java.util.UUID;

/** Chữ trong một tài liệu PDF đã tải lên, làm nguồn cho AI soạn câu hỏi. Bên gọi tự kiểm tra quyền. */
@FunctionalInterface
public interface DocumentTextQuery {

    String textOf(UUID assetId);
}
