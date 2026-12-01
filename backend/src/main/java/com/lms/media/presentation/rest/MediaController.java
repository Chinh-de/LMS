package com.lms.media.presentation.rest;

import com.lms.identity.contracts.CurrentUserProvider;
import com.lms.media.application.query.GetAssetQuery;
import com.lms.media.application.usecase.CompleteUploadUseCase;
import com.lms.media.application.usecase.RetryProcessingUseCase;
import com.lms.media.application.usecase.StartUploadUseCase;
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

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
class MediaController {

    record UploadRequest(@NotBlank @Size(max = 200) String fileName, @NotBlank String contentType, long size) {}

    record StatusResponse(String status) {}

    private final StartUploadUseCase startUpload;
    private final CompleteUploadUseCase completeUpload;
    private final GetAssetQuery getAsset;
    private final RetryProcessingUseCase retryProcessing;
    private final CurrentUserProvider currentUser;

    MediaController(StartUploadUseCase startUpload, CompleteUploadUseCase completeUpload,
                    GetAssetQuery getAsset, RetryProcessingUseCase retryProcessing,
                    CurrentUserProvider currentUser) {
        this.retryProcessing = retryProcessing;
        this.startUpload = startUpload;
        this.completeUpload = completeUpload;
        this.getAsset = getAsset;
        this.currentUser = currentUser;
    }

    @PostMapping("/courses/{courseId}/media")
    @ResponseStatus(HttpStatus.CREATED)
    StartUploadUseCase.Ticket start(@PathVariable UUID courseId, @Valid @RequestBody UploadRequest request) {
        return startUpload.execute(new StartUploadUseCase.Command(currentUser.require().id(), courseId,
                request.fileName(), request.contentType(), request.size()));
    }

    @PostMapping("/media/{assetId}/complete")
    StatusResponse complete(@PathVariable UUID assetId) {
        return new StatusResponse(completeUpload.execute(currentUser.require().id(), assetId).name());
    }

    @PostMapping("/media/{assetId}/retry")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void retry(@PathVariable UUID assetId) {
        retryProcessing.execute(currentUser.require().id(), assetId);
    }

    @GetMapping("/media/{assetId}")
    GetAssetQuery.AssetView get(@PathVariable UUID assetId) {
        return getAsset.execute(currentUser.require().id(), assetId);
    }
}
