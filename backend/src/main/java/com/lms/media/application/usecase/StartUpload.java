package com.lms.media.application.usecase;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/** Người soạn khóa xin link tải file lên. */
public interface StartUpload {

    record Command(UUID actorId, UUID courseId, String fileName, String contentType, long size) {}

    /**
     * File nhỏ: một {@code uploadUrl}. File lớn hơn một phần: {@code uploadUrl} null, client cắt file
     * theo {@code partSize} và PUT từng phần vào {@code partUrls} theo thứ tự.
     */
    record Result(UUID assetId, URI uploadUrl, String contentType, long partSize, List<URI> partUrls) {}

    Result execute(Command command);
}
