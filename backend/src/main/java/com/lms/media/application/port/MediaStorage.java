package com.lms.media.application.port;

import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.util.OptionalLong;

/** Nơi lưu file, độc lập với nhà cung cấp. */
public interface MediaStorage {

    /** Link cho client ghi thẳng một file đúng loại và đúng kích thước. */
    URI presignUpload(String key, String contentType, long size, Duration ttl);

    /** Link đọc có hạn. {@code downloadName} khác null thì trình duyệt tải về với tên đó. */
    URI presignDownload(String key, Duration ttl, String downloadName);

    String readText(String key);

    /** Rỗng nếu file chưa tồn tại. */
    OptionalLong size(String key);

    byte[] readHead(String key, int length);

    void copy(String fromKey, String toKey);

    /** {@code target} chưa được tồn tại. */
    void download(String key, Path target);

    void upload(String key, Path source, String contentType);

    /** Xóa file không tồn tại không phải là lỗi. */
    void delete(String key);
}
