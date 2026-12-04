package com.lms.infrastructure.storage.media;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;

/**
 * @param endpoint       địa chỉ backend dùng để gọi storage
 * @param publicEndpoint địa chỉ trình duyệt dùng, ghi vào link có chữ ký
 */
@ConfigurationProperties("lms.storage")
record StorageProperties(URI endpoint, URI publicEndpoint, String accessKey, String secretKey,
                         String bucket, String region) {
}
