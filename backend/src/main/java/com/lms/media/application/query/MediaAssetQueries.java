package com.lms.media.application.query;

import com.lms.media.application.port.MediaAssetRepository;
import com.lms.media.contracts.MediaAssetQuery;
import com.lms.media.domain.MediaStatus;

import java.util.Optional;
import java.util.UUID;

public class MediaAssetQueries implements MediaAssetQuery {

    private final MediaAssetRepository assets;

    public MediaAssetQueries(MediaAssetRepository assets) {
        this.assets = assets;
    }

    @Override
    public Optional<AssetInfo> find(UUID assetId) {
        return assets.findById(assetId).map(asset -> new AssetInfo(
                asset.courseId(),
                asset.kind().needsProcessing(),
                asset.status() == MediaStatus.PROCESSING || asset.status() == MediaStatus.READY,
                asset.ownerId()));
    }
}
