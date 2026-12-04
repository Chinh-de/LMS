package com.lms.infrastructure.persistence.media;

import com.lms.application.port.media.MediaAssetRepository;
import com.lms.domain.media.MediaAsset;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
class JpaMediaAssetRepository implements MediaAssetRepository {

    private final MediaAssetSpringDataRepository jpa;

    JpaMediaAssetRepository(MediaAssetSpringDataRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<MediaAsset> findById(UUID id) {
        return jpa.findById(id).map(MediaAssetJpaEntity::toDomain);
    }

    @Override
    public void save(MediaAsset asset) {
        jpa.save(MediaAssetJpaEntity.from(asset));
    }
}
