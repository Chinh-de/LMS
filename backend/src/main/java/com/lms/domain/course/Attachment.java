package com.lms.domain.course;

import com.lms.kernel.DomainException;

import java.util.UUID;

public record Attachment(UUID assetId, String name) {

    public Attachment {
        if (assetId == null || name == null || name.isBlank() || name.length() > 200) {
            throw new DomainException("invalid_attachment", "Tài liệu đính kèm cần mã file và tên hợp lệ");
        }
    }
}
