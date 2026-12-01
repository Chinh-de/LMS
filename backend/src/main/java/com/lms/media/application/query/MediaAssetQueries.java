package com.lms.media.application.query;

import com.lms.media.application.port.MediaAssetRepository;
import com.lms.media.contracts.MediaAssetQuery;
import com.lms.media.contracts.PublicImageLinks;
import com.lms.media.application.port.MediaStorage;

import java.net.URI;
import java.time.Duration;
import com.lms.media.domain.MediaStatus;

import java.util.Optional;
import java.util.UUID;

public class MediaAssetQueries implements MediaAssetQuery, PublicImageLinks {

    private static final Duration IMAGE_TTL = Duration.ofHours(4);

    private final MediaStorage storage;

    private final MediaAssetRepository assets;

    public MediaAssetQueries(MediaAssetRepository assets, MediaStorage storage) {
        this.storage = storage;
        this.assets = assets;
    }

    @Override
    public Optional<URI> linkTo(UUID assetId) {
        return assets.findById(assetId)
                .filter(asset -> asset.kind().isImage() && asset.status() == MediaStatus.READY)
                .map(asset -> storage.presignDownload(asset.storageKey(), IMAGE_TTL, null));
    }

    @Override
    public Optional<AssetInfo> find(UUID assetId) {
        return assets.findById(assetId).map(asset -> new AssetInfo(
                asset.courseId(),
                asset.kind().needsProcessing(),
                asset.kind().isImage(),
                asset.status() == MediaStatus.PROCESSING || asset.status() == MediaStatus.READY,
                asset.ownerId()));
    }
}
