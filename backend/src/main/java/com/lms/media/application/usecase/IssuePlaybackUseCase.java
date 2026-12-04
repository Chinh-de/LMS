package com.lms.media.application.usecase;

import com.lms.media.application.port.MediaStorage;
import com.lms.media.application.port.PlaybackTokens;
import com.lms.shared.kernel.DomainException;

import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/** Cấp quyền phát video hoặc link tải tài liệu sau khi kiểm tra người xem. */
public class IssuePlaybackUseCase {

    // Đủ dài cho một bài giảng, kể cả khi tạm dừng lâu
    static final Duration PLAYBACK_TTL = Duration.ofHours(4);
    private static final Duration DOWNLOAD_TTL = Duration.ofMinutes(5);

    public record Playback(String token, Instant expiresAt) {}

    private final ViewAccess access;
    private final MediaStorage storage;
    private final PlaybackTokens tokens;
    private final Clock clock;

    public IssuePlaybackUseCase(ViewAccess access, MediaStorage storage, PlaybackTokens tokens, Clock clock) {
        this.access = access;
        this.storage = storage;
        this.tokens = tokens;
        this.clock = clock;
    }

    public Playback execute(UUID actorId, UUID assetId) {
        var asset = access.requireReady(actorId, assetId);
        if (!asset.kind().needsProcessing()) {
            throw new DomainException("not_a_video", "File này không phải video");
        }
        var expiresAt = clock.instant().plus(PLAYBACK_TTL).truncatedTo(ChronoUnit.SECONDS);
        return new Playback(tokens.issue(assetId, expiresAt), expiresAt);
    }

    public URI download(UUID actorId, UUID assetId) {
        var asset = access.requireReady(actorId, assetId);
        if (asset.kind().needsProcessing()) {
            throw new DomainException("video_not_downloadable", "Video chỉ xem trực tuyến");
        }
        return storage.presignDownload(asset.storageKey(), DOWNLOAD_TTL, asset.fileName());
    }
}
