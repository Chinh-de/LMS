package com.lms.media.application.query;

import com.lms.media.contracts.MediaContributorPolicy;
import com.lms.media.application.port.MediaAssetRepository;
import com.lms.media.contracts.MediaUploadPolicy;
import com.lms.shared.kernel.ForbiddenException;
import com.lms.shared.kernel.NotFoundException;

import java.util.UUID;

public class GetAssetQuery implements GetAsset {

    private final MediaAssetRepository assets;
    private final MediaUploadPolicy policy;

    private final MediaContributorPolicy contributors;

    public GetAssetQuery(MediaAssetRepository assets, MediaUploadPolicy policy,
                         MediaContributorPolicy contributors) {
        this.contributors = contributors;
        this.assets = assets;
        this.policy = policy;
    }

    @Override
    public Result execute(Command command) {
        var actorId = command.actorId();
        var assetId = command.assetId();
        var asset = assets.findById(assetId)
                .orElseThrow(() -> new NotFoundException("asset_not_found", "Không tìm thấy file"));
        boolean ownContribution = asset.ownerId().equals(actorId)
                && contributors.canContribute(actorId, asset.courseId());
        if (!ownContribution && !policy.canUpload(actorId, asset.courseId())) {
            throw new ForbiddenException("not_allowed_to_upload", "Bạn không được quản lý file của khóa này");
        }
        return new Result(asset.id(), asset.courseId(), asset.fileName(), asset.kind().contentType(),
                asset.size(), asset.status().name());
    }
}
