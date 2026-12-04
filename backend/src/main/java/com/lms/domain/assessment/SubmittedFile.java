package com.lms.domain.assessment;

import com.lms.kernel.DomainException;

import java.util.UUID;

public record SubmittedFile(UUID assetId, String name) {

    public SubmittedFile {
        if (assetId == null || name == null || name.isBlank() || name.length() > 200) {
            throw new DomainException("invalid_file", "File nộp cần mã file và tên hợp lệ");
        }
    }
}
