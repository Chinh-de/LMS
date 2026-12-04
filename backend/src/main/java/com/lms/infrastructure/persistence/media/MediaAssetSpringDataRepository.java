package com.lms.infrastructure.persistence.media;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface MediaAssetSpringDataRepository extends JpaRepository<MediaAssetJpaEntity, UUID> {
}
