package com.lms.media.application.usecase;

import com.lms.shared.kernel.NotFoundException;
import com.lms.media.application.port.MediaAssetRepository;
import com.lms.media.application.port.PlaybackTokens;
import com.lms.media.contracts.MediaAudience;
import com.lms.media.domain.FileKind;
import com.lms.media.domain.MediaAsset;
import com.lms.shared.kernel.DomainException;
import com.lms.shared.kernel.ForbiddenException;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlaybackUseCasesTest {

    private final Map<UUID, MediaAsset> saved = new HashMap<>();
    private final MediaAssetRepository assets = new MediaAssetRepository() {
        public Optional<MediaAsset> findById(UUID id) {
            return Optional.ofNullable(saved.get(id));
        }

        public void save(MediaAsset asset) {
            saved.put(asset.id(), asset);
        }
    };
    private final InMemoryStorage storage = new InMemoryStorage();
    private final UUID viewer = UUID.randomUUID();
    // Hai bên trả lời độc lập: chỉ cần một bên cho phép
    private final MediaAudience nobody = (user, asset, course) -> false;
    private final MediaAudience onlyViewer = (user, asset, course) -> user.equals(viewer);
    private final PlaybackTokens tokens = new PlaybackTokens() {
        public String issue(UUID assetId, Instant expiresAt) {
            return assetId + "~" + expiresAt.getEpochSecond();
        }

        public Optional<Grant> verify(String token) {
            var parts = token.split("~");
            return parts.length == 2
                    ? Optional.of(new Grant(UUID.fromString(parts[0]), Instant.ofEpochSecond(Long.parseLong(parts[1]))))
                    : Optional.empty();
        }
    };
    private final Instant now = Instant.parse("2026-12-01T00:00:00Z");
    private final ViewAccess access = new ViewAccess(assets, List.of(nobody, onlyViewer));

    private IssuePlaybackUseCase issueAt(Instant time) {
        return new IssuePlaybackUseCase(access, storage, tokens, Clock.fixed(time, ZoneOffset.UTC));
    }

    private ReadPlaylistUseCase readAt(Instant time) {
        return new ReadPlaylistUseCase(assets, storage, tokens, Clock.fixed(time, ZoneOffset.UTC));
    }

    private MediaAsset video(boolean ready) {
        var asset = MediaAsset.pending(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                "a.mp4", FileKind.MP4, 10);
        asset.accept();
        if (ready) {
            asset.processingSucceeded();
        }
        saved.put(asset.id(), asset);
        storage.objects.put(asset.hlsPrefix() + "index.m3u8",
                "#EXTM3U\n#EXTINF:6.0,\nseg_00000.ts\n#EXT-X-ENDLIST\n".getBytes(StandardCharsets.UTF_8));
        return asset;
    }

    private static void assertCode(Runnable action, String code) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(DomainException.class,
                e -> assertThat(e.code()).isEqualTo(code));
    }

    @Test
    void outsidersGetNoLink() {
        var asset = video(true);

        assertThatThrownBy(() -> issueAt(now).execute(
                new IssuePlayback.Command(UUID.randomUUID(), asset.id())))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void videoStillProcessingCannotBePlayed() {
        var asset = video(false);

        assertCode(() -> issueAt(now).execute(new IssuePlayback.Command(viewer, asset.id())), "asset_not_ready");
    }

    @Test
    void playlistSegmentsBecomeSignedStorageLinks() {
        var asset = video(true);
        var playback = issueAt(now).execute(new IssuePlayback.Command(viewer, asset.id()));

        var playlist = readAt(now).execute(new ReadPlaylist.Command(playback.token(), "index"));

        assertThat(playlist.lines()).contains("#EXTM3U", "#EXT-X-ENDLIST",
                "http://storage.test/" + asset.hlsPrefix() + "seg_00000.ts?signed");
        assertThat(playlist.lines()).doesNotContain("seg_00000.ts");
    }

    @Test
    void theMasterPlaylistPointsToVariantsServedUnderTheSameToken() {
        var asset = video(true);
        storage.objects.put(asset.hlsPrefix() + "index.m3u8",
                "#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=900000\nv360.m3u8\n".getBytes(StandardCharsets.UTF_8));
        storage.objects.put(asset.hlsPrefix() + "v360.m3u8",
                "#EXTM3U\nv360_00000.ts\n".getBytes(StandardCharsets.UTF_8));
        var token = issueAt(now).execute(new IssuePlayback.Command(viewer, asset.id())).token();

        assertThat(readAt(now).execute(new ReadPlaylist.Command(token, "index")).lines()).contains("v360.m3u8");
        assertThat(readAt(now).execute(new ReadPlaylist.Command(token, "v360")).lines())
                .contains("http://storage.test/" + asset.hlsPrefix() + "v360_00000.ts?signed");
        assertThatThrownBy(() -> readAt(now).execute(new ReadPlaylist.Command(token, "secret")))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void expiredOrUnknownTokenIsRejected() {
        var asset = video(true);
        var playback = issueAt(now).execute(new IssuePlayback.Command(viewer, asset.id()));

        assertThatThrownBy(() -> readAt(playback.expiresAt().plusSeconds(1))
                .execute(new ReadPlaylist.Command(playback.token(), "index")))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> readAt(now).execute(new ReadPlaylist.Command("garbage", "index")))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void playlistPointingOutsideItsFolderIsRefused() {
        var asset = video(true);
        storage.objects.put(asset.hlsPrefix() + "index.m3u8",
                "#EXTM3U\n../../assets/other\n".getBytes(StandardCharsets.UTF_8));
        var token = issueAt(now).execute(new IssuePlayback.Command(viewer, asset.id())).token();

        assertThatThrownBy(() -> readAt(now).execute(new ReadPlaylist.Command(token, "index")))
                .isInstanceOf(IllegalStateException.class);
    }
}
