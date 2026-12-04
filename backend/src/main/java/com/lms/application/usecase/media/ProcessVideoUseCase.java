package com.lms.application.usecase.media;

import com.lms.application.port.media.MediaAssetRepository;
import com.lms.application.port.media.MediaStorage;
import com.lms.application.port.media.ProcessingQueue;
import com.lms.application.port.media.VideoTranscoder;
import com.lms.application.event.media.MediaReady;
import com.lms.domain.media.MediaAsset;
import com.lms.application.shared.EventPublisher;
import com.lms.application.shared.UnitOfWork;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Chuyển một video sang HLS. An toàn khi chạy lại: đường dẫn đầu ra cố định, playlist được
 * tải lên sau cùng, và video chỉ thành READY khi mọi file đã có.
 */
public class ProcessVideoUseCase implements ProcessVideo {

    static final int MAX_ATTEMPTS = 3;
    /** Phải dài hơn thời hạn chuyển mã, để video đang chạy không bị worker khác nhận. */
    public static final Duration LEASE = Duration.ofHours(2);
    private static final Duration RETRY_DELAY = Duration.ofMinutes(1);
    private static final String PLAYLIST = "index.m3u8";

    private static final System.Logger LOG = System.getLogger(ProcessVideoUseCase.class.getName());

    private final ProcessingQueue queue;
    private final MediaAssetRepository assets;
    private final MediaStorage storage;
    private final VideoTranscoder transcoder;
    private final UnitOfWork unitOfWork;
    private final EventPublisher publisher;
    private final Clock clock;

    public ProcessVideoUseCase(ProcessingQueue queue, MediaAssetRepository assets, MediaStorage storage,
                               VideoTranscoder transcoder, UnitOfWork unitOfWork, EventPublisher publisher,
                               Clock clock) {
        this.queue = queue;
        this.assets = assets;
        this.storage = storage;
        this.transcoder = transcoder;
        this.unitOfWork = unitOfWork;
        this.publisher = publisher;
        this.clock = clock;
    }

    @Override
    public boolean processNext() {
        queue.findAbandoned(MAX_ATTEMPTS).forEach(this::markFailed);
        var job = queue.claimNext(LEASE, MAX_ATTEMPTS);
        job.ifPresent(this::process);
        return job.isPresent();
    }

    private void process(ProcessingQueue.Job job) {
        var asset = assets.findById(job.assetId()).orElseThrow();
        try {
            produceHls(asset);
        } catch (RuntimeException failure) {
            LOG.log(System.Logger.Level.WARNING,
                    "Xử lý video " + asset.id() + " lỗi ở lần " + job.attempt(), failure);
            if (job.attempt() >= MAX_ATTEMPTS) {
                markFailed(asset.id());
            } else {
                queue.release(asset.id(), RETRY_DELAY);
            }
            return;
        }
        markReady(asset.id());
    }

    private void produceHls(MediaAsset asset) {
        Path work = null;
        try {
            work = Files.createTempDirectory("lms-video-");
            var input = work.resolve("source.mp4");
            var output = Files.createDirectory(work.resolve("hls"));
            storage.download(asset.storageKey(), input);
            transcoder.transcode(input, output);
            upload(asset, output);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            deleteRecursively(work);
        }
    }

    private void upload(MediaAsset asset, Path output) throws IOException {
        try (var files = Files.list(output)) {
            // Playlist sau cùng: ai đọc được playlist thì mọi segment đã có
            var ordered = files.sorted(Comparator
                    .<Path, Boolean>comparing(file -> file.getFileName().toString().equals(PLAYLIST))
                    .thenComparing(Path::getFileName)).toList();
            for (var file : ordered) {
                var name = file.getFileName().toString();
                storage.upload(asset.hlsPrefix() + name, file,
                        name.endsWith(".m3u8") ? "application/vnd.apple.mpegurl" : "video/mp2t");
            }
        }
    }

    private void markReady(UUID assetId) {
        unitOfWork.execute(() -> {
            var asset = assets.findById(assetId).orElseThrow();
            if (asset.isProcessing()) {
                asset.processingSucceeded();
                assets.save(asset);
                publisher.publish(List.of(new MediaReady(
                        UUID.randomUUID(), clock.instant(), asset.id(), asset.courseId())));
            }
            return null;
        });
    }

    private void markFailed(UUID assetId) {
        unitOfWork.execute(() -> {
            var asset = assets.findById(assetId).orElseThrow();
            if (asset.isProcessing()) {
                asset.processingFailed();
                assets.save(asset);
            }
            return null;
        });
    }

    private static void deleteRecursively(Path directory) {
        if (directory == null) {
            return;
        }
        try (var paths = Files.walk(directory)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
        } catch (IOException e) {
            LOG.log(System.Logger.Level.WARNING, "Không xóa được thư mục tạm " + directory, e);
        }
    }
}
