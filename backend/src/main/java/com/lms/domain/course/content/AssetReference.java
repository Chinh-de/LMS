package com.lms.domain.course.content;

import java.util.UUID;

/** File mà một bài học dùng. {@code video} cho biết file phải là video đã chuyển mã. */
public record AssetReference(UUID assetId, boolean video) {
}
