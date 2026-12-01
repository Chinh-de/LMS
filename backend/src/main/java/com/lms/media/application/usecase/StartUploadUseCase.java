package com.lms.media.application.usecase;

import java.util.stream.IntStream;
import java.util.List;
import com.lms.media.contracts.MediaContributorPolicy;
import com.lms.media.application.port.MediaAssetRepository;
import com.lms.media.application.port.MediaStorage;
import com.lms.media.contracts.MediaUploadPolicy;
import com.lms.media.domain.FileKind;
import com.lms.media.domain.MediaAsset;
import com.lms.shared.application.UnitOfWork;

import java.net.URI;
import java.time.Duration;
import java.util.UUID;

public class StartUploadUseCase {

    // Đủ dài để tải file lớn qua mạng chậm
    private static final Duration UPLOAD_TTL = Duration.ofHours(1);

    public record Command(UUID actorId, UUID courseId, String fileName, String contentType, long size) {}

    /**
     * File nhỏ: một {@code uploadUrl}. File lớn hơn một phần: {@code uploadUrl} null, client cắt file
     * theo {@code partSize} và PUT từng phần vào {@code partUrls} theo thứ tự.
     */
    public record Ticket(UUID assetId, URI uploadUrl, String contentType, long partSize,
                         List<URI> partUrls) {}

    private final MediaAssetRepository assets;
    private final MediaStorage storage;
    private final MediaUploadPolicy policy;
    private final MediaContributorPolicy contributors;
    private final UnitOfWork unitOfWork;
    private final long partSize;

    public StartUploadUseCase(MediaAssetRepository assets, MediaStorage storage, MediaUploadPolicy policy,
                              MediaContributorPolicy contributors, UnitOfWork unitOfWork,
                              long partSize) {
        this.partSize = partSize;
        this.contributors = contributors;
        this.assets = assets;
        this.storage = storage;
        this.policy = policy;
        this.unitOfWork = unitOfWork;
    }

    public Ticket execute(Command command) {
        var kind = FileKind.of(command.contentType());
        UploadAccess.requireStart(policy, contributors, command.actorId(), command.courseId(),
                kind.needsProcessing());
        var asset = MediaAsset.pending(UUID.randomUUID(), command.courseId(), command.actorId(),
                command.fileName().strip(), kind, command.size());
        unitOfWork.execute(() -> {
            assets.save(asset);
            return null;
        });
        return ticket(asset, command.contentType());
    }

    private Ticket ticket(MediaAsset asset, String contentType) {
        if (asset.size() <= partSize) {
            var url = storage.presignUpload(asset.uploadKey(), contentType, asset.size(), UPLOAD_TTL);
            return new Ticket(asset.id(), url, contentType, asset.size(), List.of());
        }
        var uploadId = storage.startMultipart(asset.uploadKey(), contentType);
        int parts = (int) ((asset.size() + partSize - 1) / partSize);
        var urls = IntStream.rangeClosed(1, parts)
                .mapToObj(number -> storage.presignPart(asset.uploadKey(), uploadId, number,
                        Math.min(partSize, asset.size() - (number - 1) * partSize), UPLOAD_TTL))
                .toList();
        return new Ticket(asset.id(), null, contentType, partSize, urls);
    }
}
