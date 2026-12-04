package com.lms.application.usecase.media;

import com.lms.application.api.media.MediaContributorPolicy;
import com.lms.application.port.media.MediaAssetRepository;
import com.lms.application.port.media.MediaStorage;
import com.lms.application.event.media.MediaReady;
import com.lms.application.api.media.MediaUploadPolicy;
import com.lms.domain.media.FileKind;
import com.lms.domain.media.MediaAsset;
import com.lms.domain.media.MediaStatus;
import com.lms.application.shared.EventPublisher;
import com.lms.application.shared.UnitOfWork;
import com.lms.kernel.DomainException;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

/** Xác nhận client đã tải xong: chuyển file ra khỏi vùng upload rồi kiểm tra chính bản đã chuyển. */
public class CompleteUploadUseCase implements CompleteUpload {

    private final MediaAssetRepository assets;
    private final MediaStorage storage;
    private final MediaUploadPolicy policy;
    private final MediaContributorPolicy contributors;
    private final UnitOfWork unitOfWork;
    private final EventPublisher publisher;
    private final Clock clock;

    public CompleteUploadUseCase(MediaAssetRepository assets, MediaStorage storage, MediaUploadPolicy policy,
                                 MediaContributorPolicy contributors, UnitOfWork unitOfWork,
                                 EventPublisher publisher, Clock clock) {
        this.contributors = contributors;
        this.assets = assets;
        this.storage = storage;
        this.policy = policy;
        this.unitOfWork = unitOfWork;
        this.publisher = publisher;
        this.clock = clock;
    }

    @Override
    public Result execute(Command command) {
        return new Result(complete(command.actorId(), command.assetId()).name());
    }

    private MediaStatus complete(UUID actorId, UUID assetId) {
        var asset = UploadAccess.loadOwnOrManaged(assets, policy, contributors, actorId, assetId);
        if (!asset.awaitsUpload()) {
            return asset.status();
        }
        if (storage.size(asset.uploadKey()).isEmpty()) {
            storage.completeMultipart(asset.uploadKey(), asset.size());
        }
        if (storage.size(asset.uploadKey()).isEmpty()) {
            throw new DomainException("file_not_uploaded", "Chưa nhận được file");
        }
        // Thao tác storage nằm ngoài transaction để không giữ kết nối CSDL trong lúc chép file lớn
        storage.copy(asset.uploadKey(), asset.storageKey());
        boolean valid = matchesDeclaration(asset);
        var status = unitOfWork.execute(() -> record(assetId, valid));
        storage.delete(asset.uploadKey());
        if (status == MediaStatus.FAILED) {
            storage.delete(asset.storageKey());
        }
        return status;
    }

    private boolean matchesDeclaration(MediaAsset asset) {
        return storage.size(asset.storageKey()).orElse(-1) == asset.size()
                && asset.kind().matches(storage.readHead(asset.storageKey(), FileKind.HEADER_LENGTH));
    }

    private MediaStatus record(UUID assetId, boolean valid) {
        // Đọc lại trong transaction: nếu request khác vừa xác nhận thì giữ kết quả của họ
        var asset = assets.findById(assetId).orElseThrow();
        if (!asset.awaitsUpload()) {
            return asset.status();
        }
        if (valid) {
            asset.accept();
        } else {
            asset.reject();
        }
        assets.save(asset);
        if (asset.status() == MediaStatus.READY) {
            publisher.publish(List.of(new MediaReady(
                    UUID.randomUUID(), clock.instant(), asset.id(), asset.courseId())));
        }
        return asset.status();
    }
}
