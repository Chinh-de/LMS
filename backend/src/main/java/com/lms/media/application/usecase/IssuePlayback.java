package com.lms.media.application.usecase;

import java.net.URI;
import java.time.Instant;
import java.util.UUID;

/** Người xem xin quyền phát video hoặc link tải tài liệu. */
public interface IssuePlayback {

    record Command(UUID actorId, UUID assetId) {}

    record Result(String token, Instant expiresAt) {}

    /** Quyền phát video. */
    Result execute(Command command);

    /** Link tải file không phải video. */
    URI download(Command command);
}
