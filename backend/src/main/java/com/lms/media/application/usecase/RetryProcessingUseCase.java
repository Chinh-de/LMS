package com.lms.media.application.usecase;

import com.lms.media.application.port.MediaAssetRepository;
import com.lms.media.application.port.MediaStorage;
import com.lms.media.application.port.ProcessingQueue;
import com.lms.media.contracts.MediaUploadPolicy;
import com.lms.shared.application.UnitOfWork;
import com.lms.shared.kernel.DomainException;

import java.util.UUID;

public class RetryProcessingUseCase implements RetryProcessing {

    private final MediaAssetRepository assets;
    private final MediaStorage storage;
    private final ProcessingQueue queue;
    private final MediaUploadPolicy policy;
    private final UnitOfWork unitOfWork;

    public RetryProcessingUseCase(MediaAssetRepository assets, MediaStorage storage, ProcessingQueue queue,
                                  MediaUploadPolicy policy, UnitOfWork unitOfWork) {
        this.assets = assets;
        this.storage = storage;
        this.queue = queue;
        this.policy = policy;
        this.unitOfWork = unitOfWork;
    }

    @Override
    public void execute(Command command) {
        var assetId = command.assetId();
        unitOfWork.execute(() -> {
            var asset = UploadAccess.load(assets, policy, command.actorId(), assetId);
            asset.retryProcessing();
            // Video bị loại lúc kiểm tra upload đã bị xóa nguồn nên không xử lý lại được
            if (storage.size(asset.storageKey()).isEmpty()) {
                throw new DomainException("asset_not_retryable", "File gốc không còn, hãy tải lên lại");
            }
            assets.save(asset);
            queue.reset(assetId);
            return null;
        });
    }
}
