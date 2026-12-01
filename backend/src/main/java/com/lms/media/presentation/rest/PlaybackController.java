package com.lms.media.presentation.rest;

import com.lms.identity.contracts.CurrentUserProvider;
import com.lms.media.application.usecase.IssuePlaybackUseCase;
import com.lms.media.application.usecase.ReadPlaylistUseCase;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
class PlaybackController {

    record PlaybackResponse(String playlistUrl, Instant expiresAt) {}

    record DownloadResponse(URI url) {}

    private final IssuePlaybackUseCase issue;
    private final ReadPlaylistUseCase readPlaylist;
    private final CurrentUserProvider currentUser;

    PlaybackController(IssuePlaybackUseCase issue, ReadPlaylistUseCase readPlaylist,
                       CurrentUserProvider currentUser) {
        this.issue = issue;
        this.readPlaylist = readPlaylist;
        this.currentUser = currentUser;
    }

    @PostMapping("/media/{assetId}/playback")
    PlaybackResponse playback(@PathVariable UUID assetId) {
        var playback = issue.execute(currentUser.require().id(), assetId);
        return new PlaybackResponse("/api/v1/playback/" + playback.token() + "/index.m3u8", playback.expiresAt());
    }

    @PostMapping("/media/{assetId}/download")
    DownloadResponse download(@PathVariable UUID assetId) {
        return new DownloadResponse(issue.download(currentUser.require().id(), assetId));
    }

    /** Không yêu cầu đăng nhập: token đã ký trong đường dẫn là quyền truy cập. */
    @GetMapping("/playback/{token}/{name}.m3u8")
    ResponseEntity<String> playlist(@PathVariable String token, @PathVariable String name) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/vnd.apple.mpegurl"))
                .cacheControl(CacheControl.noStore())
                .body(readPlaylist.execute(token, name));
    }
}
