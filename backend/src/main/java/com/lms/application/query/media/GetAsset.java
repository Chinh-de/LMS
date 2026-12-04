package com.lms.application.query.media;

import java.util.UUID;

/** Thông tin file cho người soạn khóa theo dõi trạng thái xử lý. */
public interface GetAsset {

    record Command(UUID actorId, UUID assetId) {}

    record Result(UUID id, UUID courseId, String fileName, String contentType, long size, String status) {}

    Result execute(Command command);
}
