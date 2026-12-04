package com.lms.media.application.port;

import com.lms.media.domain.MediaAsset;

import java.util.Optional;
import java.util.UUID;

public interface MediaAssetRepository {

    Optional<MediaAsset> findById(UUID id);

    void save(MediaAsset asset);
}
