package com.lms.application.usecase.media;

import com.lms.application.port.media.MediaAssetRepository;
import com.lms.application.port.media.ProcessingQueue;
import com.lms.application.port.media.TranscodingFailedException;
import com.lms.application.port.media.VideoTranscoder;
import com.lms.application.event.media.MediaReady;
import com.lms.domain.media.FileKind;
import com.lms.domain.media.MediaAsset;
import com.lms.domain.media.MediaStatus;
import com.lms.application.shared.UnitOfWork;
import com.lms.kernel.IntegrationEvent;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

class ProcessVideoUseCaseTest {

    private final Map<UUID, MediaAsset> saved = new HashMap<>();
    private final MediaAssetRepository assets = new MediaAssetRepository() {
        public Optional<MediaAsset> findById(UUID id) {
            return Optional.ofNullable(saved.get(id));
        }

        public void save(MediaAsset asset) {
            saved.put(asset.id(), asset);
        }
    };

    private static final class FakeQueue implements ProcessingQueue {
        Job next;
        final List<UUID> abandoned = new ArrayList<>();
        final List<UUID> released = new ArrayList<>();

        public Optional<Job> claimNext(Duration lease, int maxAttempts) {
            var job = Optional.ofNullable(next);
            next = null;
            return job;
        }

        public List<UUID> findAbandoned(int maxAttempts) {
            return List.copyOf(abandoned);
        }

        public void release(UUID assetId, Duration delay) {
            released.add(assetId);
        }

        public void reset(UUID assetId) {
        }
    }

    private final FakeQueue queue = new FakeQueue();
    private final InMemoryStorage storage = new InMemoryStorage();
    private final List<IntegrationEvent> published = new ArrayList<>();
    private boolean transcoderFails;
    private final VideoTranscoder transcoder = (input, output) -> {
        if (transcoderFails) {
            throw new TranscodingFailedException("hỏng");
        }
        try {
            Files.writeString(output.resolve("index.m3u8"), "#EXTM3U");
            Files.writeString(output.resolve("seg_00000.ts"), "segment");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    };
    private final UnitOfWork unitOfWork = new UnitOfWork() {
        public <T> T execute(Supplier<T> work) {
            return work.get();
        }
    };
    private final ProcessVideoUseCase process = new ProcessVideoUseCase(
            queue, assets, storage, transcoder, unitOfWork, published::addAll, Clock.systemUTC());

    private MediaAsset video(int attempt) {
        var asset = MediaAsset.pending(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                "a.mp4", FileKind.MP4, 10);
        asset.accept();
        saved.put(asset.id(), asset);
        storage.objects.put(asset.storageKey(), new byte[]{1});
        queue.next = new ProcessingQueue.Job(asset.id(), attempt);
        return asset;
    }

    @Test
    void nothingToDoReturnsFalse() {
        assertThat(process.processNext()).isFalse();
    }

    @Test
    void successUploadsPlaylistLastThenMarksReady() {
        var asset = video(1);

        assertThat(process.processNext()).isTrue();

        assertThat(asset.status()).isEqualTo(MediaStatus.READY);
        assertThat(storage.uploads).containsExactly(
                asset.hlsPrefix() + "seg_00000.ts", asset.hlsPrefix() + "index.m3u8");
        assertThat(published).singleElement().isInstanceOf(MediaReady.class);
    }

    @Test
    void earlyFailureIsRetriedLater() {
        transcoderFails = true;
        var asset = video(1);

        process.processNext();

        assertThat(asset.status()).isEqualTo(MediaStatus.PROCESSING);
        assertThat(queue.released).containsExactly(asset.id());
        assertThat(published).isEmpty();
    }

    @Test
    void lastFailureMarksTheVideoFailed() {
        transcoderFails = true;
        var asset = video(ProcessVideoUseCase.MAX_ATTEMPTS);

        process.processNext();

        assertThat(asset.status()).isEqualTo(MediaStatus.FAILED);
        assertThat(queue.released).isEmpty();
    }

    @Test
    void videoAbandonedOnItsLastAttemptDoesNotStayProcessing() {
        var asset = video(1);
        queue.next = null;
        queue.abandoned.add(asset.id());

        process.processNext();

        assertThat(asset.status()).isEqualTo(MediaStatus.FAILED);
    }
}
