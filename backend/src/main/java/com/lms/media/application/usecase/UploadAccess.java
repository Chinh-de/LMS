package com.lms.media.application.usecase;

import com.lms.media.application.port.MediaAssetRepository;
import com.lms.media.contracts.MediaUploadPolicy;
import com.lms.media.domain.MediaAsset;
import com.lms.shared.kernel.ForbiddenException;
import com.lms.shared.kernel.NotFoundException;

import java.util.UUID;

/** Quy tắc quyền dùng chung cho các thao tác quản lý file. */
final class UploadAccess {

    private UploadAccess() {
    }

    static void require(MediaUploadPolicy policy, UUID actorId, UUID courseId) {
        if (!policy.canUpload(actorId, courseId)) {
            throw new ForbiddenException("not_allowed_to_upload", "Bạn không được quản lý file của khóa này");
        }
    }

    static MediaAsset load(MediaAssetRepository assets, MediaUploadPolicy policy, UUID actorId, UUID assetId) {
        var asset = assets.findById(assetId)
                .orElseThrow(() -> new NotFoundException("asset_not_found", "Không tìm thấy file"));
        require(policy, actorId, asset.courseId());
        return asset;
    }
}
