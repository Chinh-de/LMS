package com.lms.application.usecase.media;

import java.util.UUID;

/** Client báo đã tải file lên xong. */
public interface CompleteUpload {

    record Command(UUID actorId, UUID assetId) {}

    /** {@code status} là tên trạng thái của file sau khi kiểm tra. */
    record Result(String status) {}

    Result execute(Command command);
}
