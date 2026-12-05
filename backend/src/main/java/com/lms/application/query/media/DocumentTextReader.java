package com.lms.application.query.media;

import com.lms.application.api.media.DocumentTextQuery;
import com.lms.application.port.media.DocumentTextExtractor;
import com.lms.application.port.media.MediaAssetRepository;
import com.lms.application.port.media.MediaStorage;
import com.lms.domain.media.FileKind;
import com.lms.domain.media.MediaStatus;
import com.lms.kernel.DomainException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.UUID;

/** Tải PDF từ kho về file tạm, đọc chữ, rồi xóa file tạm. */
public class DocumentTextReader implements DocumentTextQuery {

    /** File quá lớn thường là sách scan, đọc lâu mà ít chữ. */
    private static final long MAX_SIZE = 20L * 1024 * 1024;

    private final MediaAssetRepository assets;
    private final MediaStorage storage;
    private final DocumentTextExtractor extractor;

    public DocumentTextReader(MediaAssetRepository assets, MediaStorage storage, DocumentTextExtractor extractor) {
        this.assets = assets;
        this.storage = storage;
        this.extractor = extractor;
    }

    @Override
    public String textOf(UUID assetId) {
        var asset = assets.findById(assetId)
                .filter(a -> a.status() == MediaStatus.READY && a.kind() == FileKind.PDF)
                .orElseThrow(() -> new DomainException("unsupported_document", "Chỉ đọc được tài liệu PDF đã tải lên"));
        if (asset.size() > MAX_SIZE) {
            throw new DomainException("document_too_large", "Tài liệu \"" + asset.fileName() + "\" lớn hơn 20 MB");
        }
        var text = download(asset.storageKey()).strip();
        if (text.isEmpty()) {
            throw new DomainException("document_without_text",
                    "Tài liệu \"" + asset.fileName() + "\" không có chữ, có thể là bản scan");
        }
        return text;
    }

    private String download(String key) {
        try {
            var file = Files.createTempFile("lms-document-", ".pdf");
            try {
                storage.download(key, file);
                return extractor.extractText(file);
            } finally {
                Files.deleteIfExists(file);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
