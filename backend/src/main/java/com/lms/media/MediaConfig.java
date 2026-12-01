package com.lms.media;

import com.lms.media.application.port.MediaAssetRepository;
import com.lms.media.application.port.MediaStorage;
import com.lms.media.application.query.GetAssetQuery;
import com.lms.media.application.usecase.CompleteUploadUseCase;
import com.lms.media.application.usecase.StartUploadUseCase;
import com.lms.media.contracts.MediaUploadPolicy;
import com.lms.shared.application.EventPublisher;
import com.lms.shared.application.UnitOfWork;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration(proxyBeanMethods = false)
class MediaConfig {

    @Bean
    StartUploadUseCase startUploadUseCase(MediaAssetRepository assets, MediaStorage storage,
                                          MediaUploadPolicy policy, UnitOfWork unitOfWork) {
        return new StartUploadUseCase(assets, storage, policy, unitOfWork);
    }

    @Bean
    CompleteUploadUseCase completeUploadUseCase(MediaAssetRepository assets, MediaStorage storage,
                                                MediaUploadPolicy policy, UnitOfWork unitOfWork,
                                                EventPublisher publisher, Clock clock) {
        return new CompleteUploadUseCase(assets, storage, policy, unitOfWork, publisher, clock);
    }

    @Bean
    GetAssetQuery getAssetQuery(MediaAssetRepository assets, MediaUploadPolicy policy) {
        return new GetAssetQuery(assets, policy);
    }
}
