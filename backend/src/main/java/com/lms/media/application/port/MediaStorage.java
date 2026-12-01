package com.lms.media.application.port;

import java.net.URI;
import java.time.Duration;
import java.util.OptionalLong;

/** Nơi lưu file, độc lập với nhà cung cấp. */
public interface MediaStorage {

    /** Link cho client ghi thẳng một file đúng loại và đúng kích thước. */
    URI presignUpload(String key, String contentType, long size, Duration ttl);

    /** Rỗng nếu file chưa tồn tại. */
    OptionalLong size(String key);

    byte[] readHead(String key, int length);

    void copy(String fromKey, String toKey);

    /** Xóa file không tồn tại không phải là lỗi. */
    void delete(String key);
}
