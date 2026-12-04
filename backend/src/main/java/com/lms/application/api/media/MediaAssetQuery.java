package com.lms.application.api.media;

import java.util.Optional;
import java.util.UUID;

public interface MediaAssetQuery {

    /** {@code usable}: đã qua kiểm tra upload, đang xử lý hoặc đã sẵn sàng. */
    record AssetInfo(UUID courseId, boolean video, boolean image, boolean usable, UUID ownerId) {}

    Optional<AssetInfo> find(UUID assetId);
}
