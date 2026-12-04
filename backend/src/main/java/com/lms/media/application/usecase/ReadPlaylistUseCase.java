package com.lms.media.application.usecase;

import com.lms.shared.kernel.NotFoundException;
import java.util.Set;
import com.lms.media.application.port.MediaAssetRepository;
import com.lms.media.application.port.MediaStorage;
import com.lms.media.application.port.PlaybackTokens;
import com.lms.shared.kernel.ForbiddenException;

import java.time.Clock;
import java.time.Duration;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Viết lại playlist: mỗi segment thành link đọc có chữ ký của storage, hết hạn cùng lúc với token.
 * Bucket luôn riêng tư và byte video không đi qua API.
 */
public class ReadPlaylistUseCase implements ReadPlaylist {

    /** {@code index} là playlist tổng; video xử lý từ trước chỉ có nó và nó trỏ thẳng tới segment. */
    private static final Set<String> PLAYLISTS = Set.of("index", "v720", "v360");
    private static final Pattern SEGMENT = Pattern.compile("[A-Za-z0-9_]+\\.ts");

    private final MediaAssetRepository assets;
    private final MediaStorage storage;
    private final PlaybackTokens tokens;
    private final Clock clock;

    public ReadPlaylistUseCase(MediaAssetRepository assets, MediaStorage storage, PlaybackTokens tokens,
                               Clock clock) {
        this.assets = assets;
        this.storage = storage;
        this.tokens = tokens;
        this.clock = clock;
    }

    @Override
    public String execute(Command command) {
        var name = command.name();
        var now = clock.instant();
        var grant = tokens.verify(command.token())
                .filter(g -> g.expiresAt().isAfter(now))
                .orElseThrow(() -> new ForbiddenException("invalid_playback_link",
                        "Link xem không hợp lệ hoặc đã hết hạn"));
        if (!PLAYLISTS.contains(name)) {
            throw new NotFoundException("playlist_not_found", "Không tìm thấy playlist");
        }
        var asset = assets.findById(grant.assetId()).orElseThrow();
        var remaining = Duration.between(now, grant.expiresAt());
        return storage.readText(asset.hlsPrefix() + name + ".m3u8").lines()
                // Dòng trỏ tới playlist con giữ nguyên: đường dẫn tương đối vẫn mang token
                .map(line -> line.isBlank() || line.startsWith("#") || isVariant(line)
                        ? line
                        : signed(asset.hlsPrefix(), line, remaining))
                .collect(Collectors.joining("\n", "", "\n"));
    }

    private static boolean isVariant(String line) {
        return line.endsWith(".m3u8") && PLAYLISTS.contains(line.substring(0, line.length() - 5));
    }

    private String signed(String prefix, String segment, Duration ttl) {
        if (!SEGMENT.matcher(segment).matches()) {
            throw new IllegalStateException("Unexpected playlist entry: " + segment);
        }
        return storage.presignDownload(prefix + segment, ttl, null).toString();
    }
}
