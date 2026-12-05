package com.lms.config;

import org.springframework.beans.factory.annotation.Value;
import com.lms.application.api.media.MediaContributorPolicy;
import com.lms.application.port.media.MediaAssetRepository;
import com.lms.application.port.media.MediaStorage;
import com.lms.application.port.media.PlaybackTokens;
import com.lms.application.port.media.ProcessingQueue;
import com.lms.application.port.media.VideoTranscoder;
import com.lms.application.query.media.GetAsset;
import com.lms.application.query.media.GetAssetQuery;
import com.lms.application.api.media.DocumentTextQuery;
import com.lms.application.query.media.DocumentTextReader;
import com.lms.application.query.media.MediaAssetQueries;
import com.lms.infrastructure.document.media.PdfBoxTextExtractor;
import com.lms.application.usecase.media.CompleteUpload;
import com.lms.application.usecase.media.CompleteUploadUseCase;
import com.lms.application.usecase.media.IssuePlayback;
import com.lms.application.usecase.media.IssuePlaybackUseCase;
import com.lms.application.usecase.media.ReadPlaylist;
import com.lms.application.usecase.media.ReadPlaylistUseCase;
import com.lms.application.usecase.media.ViewAccess;
import com.lms.application.api.media.MediaAudience;
import com.lms.application.usecase.media.ProcessVideo;
import com.lms.application.usecase.media.ProcessVideoUseCase;
import com.lms.application.usecase.media.RetryProcessing;
import com.lms.application.usecase.media.RetryProcessingUseCase;
import com.lms.application.usecase.media.StartUpload;
import com.lms.application.usecase.media.StartUploadUseCase;
import com.lms.application.api.media.MediaUploadPolicy;
import com.lms.application.shared.EventPublisher;
import com.lms.application.shared.UnitOfWork;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.util.List;

@Configuration(proxyBeanMethods = false)
class MediaConfig {

    @Bean
    StartUpload startUploadUseCase(MediaAssetRepository assets, MediaStorage storage,
                                   MediaUploadPolicy policy, MediaContributorPolicy contributors,
                                   UnitOfWork unitOfWork,
                                   @Value("${lms.media.multipart-part-size:67108864}") long partSize) {
        return new StartUploadUseCase(assets, storage, policy, contributors, unitOfWork, partSize);
    }

    @Bean
    CompleteUpload completeUploadUseCase(MediaAssetRepository assets, MediaStorage storage,
                                         MediaUploadPolicy policy, MediaContributorPolicy contributors,
                                         UnitOfWork unitOfWork,
                                         EventPublisher publisher, Clock clock) {
        return new CompleteUploadUseCase(assets, storage, policy, contributors, unitOfWork, publisher, clock);
    }

    @Bean
    ProcessVideo processVideoUseCase(ProcessingQueue queue, MediaAssetRepository assets,
                                     MediaStorage storage, VideoTranscoder transcoder,
                                     UnitOfWork unitOfWork, EventPublisher publisher, Clock clock) {
        return new ProcessVideoUseCase(queue, assets, storage, transcoder, unitOfWork, publisher, clock);
    }

    @Bean
    RetryProcessing retryProcessingUseCase(MediaAssetRepository assets, MediaStorage storage,
                                           ProcessingQueue queue, MediaUploadPolicy policy,
                                           UnitOfWork unitOfWork) {
        return new RetryProcessingUseCase(assets, storage, queue, policy, unitOfWork);
    }

    @Bean
    DocumentTextQuery documentTextQuery(MediaAssetRepository assets, MediaStorage storage) {
        return new DocumentTextReader(assets, storage, new PdfBoxTextExtractor());
    }

    @Bean
    MediaAssetQueries mediaAssetQueries(MediaAssetRepository assets, MediaStorage storage) {
        return new MediaAssetQueries(assets, storage);
    }

    @Bean
    ViewAccess viewAccess(MediaAssetRepository assets, List<MediaAudience> audiences) {
        return new ViewAccess(assets, audiences);
    }

    @Bean
    IssuePlayback issuePlaybackUseCase(ViewAccess access, MediaStorage storage, PlaybackTokens tokens,
                                       Clock clock) {
        return new IssuePlaybackUseCase(access, storage, tokens, clock);
    }

    @Bean
    ReadPlaylist readPlaylistUseCase(MediaAssetRepository assets, MediaStorage storage,
                                     PlaybackTokens tokens, Clock clock) {
        return new ReadPlaylistUseCase(assets, storage, tokens, clock);
    }

    @Bean
    GetAsset getAssetQuery(MediaAssetRepository assets, MediaUploadPolicy policy,
                           MediaContributorPolicy contributors) {
        return new GetAssetQuery(assets, policy, contributors);
    }
}
