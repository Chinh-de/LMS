package com.lms.media.application.usecase;

import com.lms.media.application.port.MediaAssetRepository;
import com.lms.media.contracts.MediaAudience;
import com.lms.media.domain.MediaAsset;
import com.lms.media.domain.MediaStatus;
import com.lms.shared.kernel.DomainException;
import com.lms.shared.kernel.ForbiddenException;
import com.lms.shared.kernel.NotFoundException;

import java.util.List;
import java.util.UUID;

/** Quy tắc xem file, dùng chung cho phát video và tải tài liệu. */
public class ViewAccess {

    private final MediaAssetRepository assets;
    private final List<MediaAudience> audiences;

    public ViewAccess(MediaAssetRepository assets, List<MediaAudience> audiences) {
        this.assets = assets;
        this.audiences = List.copyOf(audiences);
    }

    MediaAsset requireReady(UUID actorId, UUID assetId) {
        var asset = assets.findById(assetId)
                .orElseThrow(() -> new NotFoundException("asset_not_found", "Không tìm thấy file"));
        if (audiences.stream().noneMatch(a -> a.canWatch(actorId, assetId, asset.courseId()))) {
            throw new ForbiddenException("not_allowed_to_view", "Bạn chưa được xem file này");
        }
        if (asset.status() != MediaStatus.READY) {
            throw new DomainException("asset_not_ready", "File chưa sẵn sàng");
        }
        return asset;
    }
}
