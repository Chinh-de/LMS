package com.lms.media.infrastructure.stub;

import com.lms.media.contracts.MediaAssetQuery;
import com.lms.media.contracts.MediaUploadPolicy;
import com.lms.media.contracts.PublicImageLinks;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Optional;

/**
 * STUB tạm thời cho contract của media: không có asset nào, upload được cho phép. Viết bản thật thì xóa @Bean
 * tương ứng. Thay bởi các issue #26 đến #30.
 */
@Configuration(proxyBeanMethods = false)
class MediaStubs {

    @Bean
    MediaAssetQuery stubMediaAssetQuery() {
        return assetId -> Optional.empty();
    }

    @Bean
    PublicImageLinks stubPublicImageLinks() {
        return assetId -> Optional.empty();
    }

    @Bean
    MediaUploadPolicy stubMediaUploadPolicy() {
        return (userId, courseId) -> true;
    }
}
