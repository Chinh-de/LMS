package com.lms.media.application.usecase;

import com.lms.media.contracts.MediaContributorPolicy;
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

    /** Người quản lý khóa tải được mọi loại; người đóng góp chỉ tải file không phải video. */
    static void requireStart(MediaUploadPolicy managers, MediaContributorPolicy contributors,
                             UUID actorId, UUID courseId, boolean video) {
        if (!managers.canUpload(actorId, courseId)
                && (video || !contributors.canContribute(actorId, courseId))) {
            throw denied();
        }
    }

    static void require(MediaUploadPolicy managers, UUID actorId, UUID courseId) {
        if (!managers.canUpload(actorId, courseId)) {
            throw denied();
        }
    }

    static MediaAsset load(MediaAssetRepository assets, MediaUploadPolicy managers, UUID actorId, UUID assetId) {
        var asset = find(assets, assetId);
        require(managers, actorId, asset.courseId());
        return asset;
    }

    /** Như {@link #load}, nhưng người đóng góp cũng được thao tác trên file của chính mình. */
    static MediaAsset loadOwnOrManaged(MediaAssetRepository assets, MediaUploadPolicy managers,
                                       MediaContributorPolicy contributors, UUID actorId, UUID assetId) {
        var asset = find(assets, assetId);
        boolean ownContribution = asset.ownerId().equals(actorId) && !asset.kind().needsProcessing()
                && contributors.canContribute(actorId, asset.courseId());
        if (!ownContribution) {
            require(managers, actorId, asset.courseId());
        }
        return asset;
    }

    private static MediaAsset find(MediaAssetRepository assets, UUID assetId) {
        return assets.findById(assetId)
                .orElseThrow(() -> new NotFoundException("asset_not_found", "Không tìm thấy file"));
    }

    private static ForbiddenException denied() {
        return new ForbiddenException("not_allowed_to_upload", "Bạn không được quản lý file của khóa này");
    }
}
