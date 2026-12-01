package com.lms.media.application.usecase;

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

    public record Ticket(UUID assetId, URI uploadUrl, String contentType) {}

    private final MediaAssetRepository assets;
    private final MediaStorage storage;
    private final MediaUploadPolicy policy;
    private final UnitOfWork unitOfWork;

    public StartUploadUseCase(MediaAssetRepository assets, MediaStorage storage, MediaUploadPolicy policy,
                              UnitOfWork unitOfWork) {
        this.assets = assets;
        this.storage = storage;
        this.policy = policy;
        this.unitOfWork = unitOfWork;
    }

    public Ticket execute(Command command) {
        UploadAccess.require(policy, command.actorId(), command.courseId());
        var asset = MediaAsset.pending(UUID.randomUUID(), command.courseId(), command.actorId(),
                command.fileName().strip(), FileKind.of(command.contentType()), command.size());
        unitOfWork.execute(() -> {
            assets.save(asset);
            return null;
        });
        var url = storage.presignUpload(asset.uploadKey(), command.contentType(), command.size(), UPLOAD_TTL);
        return new Ticket(asset.id(), url, command.contentType());
    }
}
