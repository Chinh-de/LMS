package com.lms.application.api.media;

import java.util.UUID;

/** File đã xử lý xong, học viên mở được. Video đang chuyển mã hay chuyển mã lỗi thì chưa. */
@FunctionalInterface
public interface MediaReadiness {

    boolean isReady(UUID assetId);
}
