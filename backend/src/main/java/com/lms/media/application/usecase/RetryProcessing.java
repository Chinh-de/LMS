package com.lms.media.application.usecase;

import java.util.UUID;

/** Xử lý lại một video bị lỗi. */
public interface RetryProcessing {

    record Command(UUID actorId, UUID assetId) {}

    void execute(Command command);
}
