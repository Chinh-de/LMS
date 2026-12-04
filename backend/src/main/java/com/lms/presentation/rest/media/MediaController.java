package com.lms.presentation.rest.media;

import com.lms.application.api.identity.CurrentUserProvider;
import com.lms.application.query.media.GetAsset;
import com.lms.application.usecase.media.CompleteUpload;
import com.lms.application.usecase.media.RetryProcessing;
import com.lms.application.usecase.media.StartUpload;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
class MediaController {

    record UploadRequest(@NotBlank @Size(max = 200) String fileName, @NotBlank String contentType, long size) {}

    record UploadTicketResponse(UUID assetId, URI uploadUrl, String contentType, long partSize,
                                List<URI> partUrls) {}

    record StatusResponse(String status) {}

    record AssetResponse(UUID id, UUID courseId, String fileName, String contentType, long size,
                         String status) {}

    private final StartUpload startUpload;
    private final CompleteUpload completeUpload;
    private final GetAsset getAsset;
    private final RetryProcessing retryProcessing;
    private final CurrentUserProvider currentUser;

    MediaController(StartUpload startUpload, CompleteUpload completeUpload,
                    GetAsset getAsset, RetryProcessing retryProcessing,
                    CurrentUserProvider currentUser) {
        this.retryProcessing = retryProcessing;
        this.startUpload = startUpload;
        this.completeUpload = completeUpload;
        this.getAsset = getAsset;
        this.currentUser = currentUser;
    }

    @PostMapping("/courses/{courseId}/media")
    @ResponseStatus(HttpStatus.CREATED)
    UploadTicketResponse start(@PathVariable UUID courseId, @Valid @RequestBody UploadRequest request) {
        var ticket = startUpload.execute(new StartUpload.Command(currentUser.require().id(), courseId,
                request.fileName(), request.contentType(), request.size()));
        return new UploadTicketResponse(ticket.assetId(), ticket.uploadUrl(), ticket.contentType(),
                ticket.partSize(), ticket.partUrls());
    }

    @PostMapping("/media/{assetId}/complete")
    StatusResponse complete(@PathVariable UUID assetId) {
        var result = completeUpload.execute(new CompleteUpload.Command(currentUser.require().id(), assetId));
        return new StatusResponse(result.status());
    }

    @PostMapping("/media/{assetId}/retry")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void retry(@PathVariable UUID assetId) {
        retryProcessing.execute(new RetryProcessing.Command(currentUser.require().id(), assetId));
    }

    @GetMapping("/media/{assetId}")
    AssetResponse get(@PathVariable UUID assetId) {
        var asset = getAsset.execute(new GetAsset.Command(currentUser.require().id(), assetId));
        return new AssetResponse(asset.id(), asset.courseId(), asset.fileName(), asset.contentType(),
                asset.size(), asset.status());
    }
}
