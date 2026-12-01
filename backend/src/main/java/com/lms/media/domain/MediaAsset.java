package com.lms.media.domain;

import java.util.UUID;

/**
 * Aggregate root của một file. Client chỉ ghi được vào {@link #uploadKey()}; file đã kiểm tra
 * nằm ở {@link #storageKey()}, nên link upload còn hạn không ghi đè được.
 */
public class MediaAsset {

    private final UUID id;
    private final UUID courseId;
    private final UUID ownerId;
    private final String fileName;
    private final FileKind kind;
    private final long size;
    private final Long version;
    private MediaStatus status;

    private MediaAsset(UUID id, UUID courseId, UUID ownerId, String fileName, FileKind kind, long size,
                       MediaStatus status, Long version) {
        this.id = id;
        this.courseId = courseId;
        this.ownerId = ownerId;
        this.fileName = fileName;
        this.kind = kind;
        this.size = size;
        this.status = status;
        this.version = version;
    }

    public static MediaAsset pending(UUID id, UUID courseId, UUID ownerId, String fileName,
                                     FileKind kind, long size) {
        kind.requireAllowedSize(size);
        return new MediaAsset(id, courseId, ownerId, fileName, kind, size, MediaStatus.PENDING_UPLOAD, null);
    }

    public static MediaAsset restore(UUID id, UUID courseId, UUID ownerId, String fileName,
                                     FileKind kind, long size, MediaStatus status, Long version) {
        return new MediaAsset(id, courseId, ownerId, fileName, kind, size, status, version);
    }

    public boolean awaitsUpload() {
        return status == MediaStatus.PENDING_UPLOAD;
    }

    public void accept() {
        requireAwaitingUpload();
        status = kind.needsProcessing() ? MediaStatus.PROCESSING : MediaStatus.READY;
    }

    public void reject() {
        requireAwaitingUpload();
        status = MediaStatus.FAILED;
    }

    private void requireAwaitingUpload() {
        if (!awaitsUpload()) {
            throw new IllegalStateException("Asset " + id + " is already " + status);
        }
    }

    public String uploadKey() {
        return "uploads/" + id;
    }

    public String storageKey() {
        return "assets/" + id;
    }

    public UUID id() {
        return id;
    }

    public UUID courseId() {
        return courseId;
    }

    public UUID ownerId() {
        return ownerId;
    }

    public String fileName() {
        return fileName;
    }

    public FileKind kind() {
        return kind;
    }

    public long size() {
        return size;
    }

    public MediaStatus status() {
        return status;
    }

    public Long version() {
        return version;
    }
}
