package com.lms.application.port.media;

import com.lms.domain.media.MediaAsset;

import java.util.Optional;
import java.util.UUID;

public interface MediaAssetRepository {

    Optional<MediaAsset> findById(UUID id);

    void save(MediaAsset asset);
}
