package com.lms.media;

import org.springframework.beans.factory.annotation.Value;
import com.lms.media.contracts.MediaContributorPolicy;
import com.lms.media.application.port.MediaAssetRepository;
import com.lms.media.application.port.MediaStorage;
import com.lms.media.application.port.PlaybackTokens;
import com.lms.media.application.port.ProcessingQueue;
import com.lms.media.application.port.VideoTranscoder;
import com.lms.media.application.query.GetAsset;
import com.lms.media.application.query.GetAssetQuery;
import com.lms.media.application.query.MediaAssetQueries;
import com.lms.media.application.usecase.CompleteUpload;
import com.lms.media.application.usecase.CompleteUploadUseCase;
import com.lms.media.application.usecase.IssuePlayback;
import com.lms.media.application.usecase.IssuePlaybackUseCase;
import com.lms.media.application.usecase.ReadPlaylist;
import com.lms.media.application.usecase.ReadPlaylistUseCase;
import com.lms.media.application.usecase.ViewAccess;
import com.lms.media.contracts.MediaAudience;
import com.lms.media.application.usecase.ProcessVideo;
import com.lms.media.application.usecase.ProcessVideoUseCase;
import com.lms.media.application.usecase.RetryProcessing;
import com.lms.media.application.usecase.RetryProcessingUseCase;
import com.lms.media.application.usecase.StartUpload;
import com.lms.media.application.usecase.StartUploadUseCase;
import com.lms.media.contracts.MediaUploadPolicy;
import com.lms.shared.application.EventPublisher;
import com.lms.shared.application.UnitOfWork;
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
