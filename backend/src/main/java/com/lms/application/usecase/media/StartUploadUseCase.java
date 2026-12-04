package com.lms.application.usecase.media;

import java.util.stream.IntStream;
import java.util.List;
import com.lms.application.api.media.MediaContributorPolicy;
import com.lms.application.port.media.MediaAssetRepository;
import com.lms.application.port.media.MediaStorage;
import com.lms.application.api.media.MediaUploadPolicy;
import com.lms.domain.media.FileKind;
import com.lms.domain.media.MediaAsset;
import com.lms.application.shared.UnitOfWork;

import java.net.URI;
import java.time.Duration;
import java.util.UUID;

public class StartUploadUseCase implements StartUpload {

    // Đủ dài để tải file lớn qua mạng chậm
    private static final Duration UPLOAD_TTL = Duration.ofHours(1);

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

    @Override
    public Result execute(Command command) {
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

    private Result ticket(MediaAsset asset, String contentType) {
        if (asset.size() <= partSize) {
            var url = storage.presignUpload(asset.uploadKey(), contentType, asset.size(), UPLOAD_TTL);
            return new Result(asset.id(), url, contentType, asset.size(), List.of());
        }
        var uploadId = storage.startMultipart(asset.uploadKey(), contentType);
        int parts = (int) ((asset.size() + partSize - 1) / partSize);
        var urls = IntStream.rangeClosed(1, parts)
                .mapToObj(number -> storage.presignPart(asset.uploadKey(), uploadId, number,
                        Math.min(partSize, asset.size() - (number - 1) * partSize), UPLOAD_TTL))
                .toList();
        return new Result(asset.id(), null, contentType, partSize, urls);
    }
}
