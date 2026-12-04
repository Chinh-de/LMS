package com.lms.media.domain;

import com.lms.shared.kernel.DomainException;

import java.util.Arrays;

/** Loại file được nhận, kèm giới hạn cỡ và chữ ký đầu file để không tin vào lời khai của client. */
public enum FileKind {

    PDF("application/pdf", 50L * 1024 * 1024, 0, new int[]{'%', 'P', 'D', 'F', '-'}),
    PNG("image/png", 10L * 1024 * 1024, 0, new int[]{0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A}),
    JPEG("image/jpeg", 10L * 1024 * 1024, 0, new int[]{0xFF, 0xD8, 0xFF}),
    MP4("video/mp4", 2L * 1024 * 1024 * 1024, 4, new int[]{'f', 't', 'y', 'p'});

    /** Số byte đầu file cần đọc để nhận dạng. */
    public static final int HEADER_LENGTH = 16;

    private final String contentType;
    private final long maxSize;
    private final int signatureOffset;
    private final int[] signature;

    FileKind(String contentType, long maxSize, int signatureOffset, int[] signature) {
        this.contentType = contentType;
        this.maxSize = maxSize;
        this.signatureOffset = signatureOffset;
        this.signature = signature;
    }

    public static FileKind of(String contentType) {
        return Arrays.stream(values()).filter(k -> k.contentType.equals(contentType)).findFirst()
                .orElseThrow(() -> new DomainException("unsupported_file_type",
                        "Chỉ nhận video MP4, ảnh PNG, JPEG và tài liệu PDF"));
    }

    public void requireAllowedSize(long size) {
        if (size <= 0 || size > maxSize) {
            throw new DomainException("invalid_file_size",
                    "Dung lượng file phải từ 1 byte đến " + maxSize / (1024 * 1024) + " MB");
        }
    }

    public boolean matches(byte[] header) {
        if (header.length < signatureOffset + signature.length) {
            return false;
        }
        for (int i = 0; i < signature.length; i++) {
            if ((header[signatureOffset + i] & 0xFF) != signature[i]) {
                return false;
            }
        }
        return true;
    }

    public boolean isImage() {
        return this == PNG || this == JPEG;
    }

    public boolean needsProcessing() {
        return this == MP4;
    }

    public String contentType() {
        return contentType;
    }
}
