package com.lms.application.query.media;

import com.lms.application.api.media.MediaContributorPolicy;
import com.lms.application.port.media.MediaAssetRepository;
import com.lms.application.api.media.MediaUploadPolicy;
import com.lms.kernel.ForbiddenException;
import com.lms.kernel.NotFoundException;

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
