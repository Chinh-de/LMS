package com.lms.media.application.query;

import com.lms.media.application.port.MediaAssetRepository;
import com.lms.media.contracts.MediaUploadPolicy;
import com.lms.shared.kernel.ForbiddenException;
import com.lms.shared.kernel.NotFoundException;

import java.util.UUID;

/** Thông tin file cho người soạn khóa theo dõi trạng thái xử lý. */
public class GetAssetQuery {

    public record AssetView(UUID id, UUID courseId, String fileName, String contentType, long size,
                            String status) {}

    private final MediaAssetRepository assets;
    private final MediaUploadPolicy policy;

    public GetAssetQuery(MediaAssetRepository assets, MediaUploadPolicy policy) {
        this.assets = assets;
        this.policy = policy;
    }

    public AssetView execute(UUID actorId, UUID assetId) {
        var asset = assets.findById(assetId)
                .orElseThrow(() -> new NotFoundException("asset_not_found", "Không tìm thấy file"));
        if (!policy.canUpload(actorId, asset.courseId())) {
            throw new ForbiddenException("not_allowed_to_upload", "Bạn không được quản lý file của khóa này");
        }
        return new AssetView(asset.id(), asset.courseId(), asset.fileName(), asset.kind().contentType(),
                asset.size(), asset.status().name());
    }
}
