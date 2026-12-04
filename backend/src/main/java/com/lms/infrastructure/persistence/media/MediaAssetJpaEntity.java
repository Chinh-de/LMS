package com.lms.infrastructure.persistence.media;

import com.lms.domain.media.FileKind;
import com.lms.domain.media.MediaAsset;
import com.lms.domain.media.MediaStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.util.UUID;

@Entity
@Table(name = "assets", schema = "media")
class MediaAssetJpaEntity {

    @Id
    private UUID id;
    @Column(name = "course_id")
    private UUID courseId;
    @Column(name = "owner_id")
    private UUID ownerId;
    @Column(name = "file_name")
    private String fileName;
    @Enumerated(EnumType.STRING)
    private FileKind kind;
    @Column(name = "size_bytes")
    private long size;
    @Enumerated(EnumType.STRING)
    private MediaStatus status;
    @Version
    private Long version;

    protected MediaAssetJpaEntity() {
    }

    static MediaAssetJpaEntity from(MediaAsset asset) {
        var entity = new MediaAssetJpaEntity();
        entity.id = asset.id();
        entity.courseId = asset.courseId();
        entity.ownerId = asset.ownerId();
        entity.fileName = asset.fileName();
        entity.kind = asset.kind();
        entity.size = asset.size();
        entity.status = asset.status();
        entity.version = asset.version();
        return entity;
    }

    MediaAsset toDomain() {
        return MediaAsset.restore(id, courseId, ownerId, fileName, kind, size, status, version);
    }
}
