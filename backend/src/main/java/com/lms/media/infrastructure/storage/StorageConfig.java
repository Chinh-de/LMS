package com.lms.media.infrastructure.storage;

import com.lms.media.application.port.MediaStorage;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(StorageProperties.class)
class StorageConfig {

    // MinIO dùng đường dẫn /bucket/key, không dùng bucket làm tên miền con
    private static final S3Configuration PATH_STYLE =
            S3Configuration.builder().pathStyleAccessEnabled(true).build();

    @Bean
    S3Client s3Client(StorageProperties properties) {
        return S3Client.builder()
                .endpointOverride(properties.endpoint())
                .region(Region.of(properties.region()))
                .credentialsProvider(credentials(properties))
                .serviceConfiguration(PATH_STYLE)
                .httpClientBuilder(UrlConnectionHttpClient.builder())
                .build();
    }

    @Bean
    S3Presigner s3Presigner(StorageProperties properties) {
        return S3Presigner.builder()
                .endpointOverride(properties.publicEndpoint())
                .region(Region.of(properties.region()))
                .credentialsProvider(credentials(properties))
                .serviceConfiguration(PATH_STYLE)
                .build();
    }

    @Bean
    MediaStorage mediaStorage(S3Client client, S3Presigner presigner, StorageProperties properties) {
        return new S3MediaStorage(client, presigner, properties.bucket());
    }

    /** Tạo bucket (riêng tư) nếu chưa có. Storage chưa sẵn sàng thì ứng dụng không khởi động. */
    @Bean
    ApplicationRunner ensureBucket(S3Client client, StorageProperties properties) {
        return args -> {
            try {
                client.headBucket(r -> r.bucket(properties.bucket()));
            } catch (NoSuchBucketException missing) {
                client.createBucket(r -> r.bucket(properties.bucket()));
            }
        };
    }

    private static StaticCredentialsProvider credentials(StorageProperties properties) {
        return StaticCredentialsProvider.create(
                AwsBasicCredentials.create(properties.accessKey(), properties.secretKey()));
    }
}
