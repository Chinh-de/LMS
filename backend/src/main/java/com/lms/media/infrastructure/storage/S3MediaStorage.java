package com.lms.media.infrastructure.storage;

import com.lms.media.application.port.MediaStorage;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.core.sync.ResponseTransformer;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.util.OptionalLong;

/** Adapter: đưa API của AWS SDK về port {@link MediaStorage}; dùng được với mọi storage tương thích S3. */
class S3MediaStorage implements MediaStorage {

    private final S3Client client;
    private final S3Presigner presigner;
    private final String bucket;

    S3MediaStorage(S3Client client, S3Presigner presigner, String bucket) {
        this.client = client;
        this.presigner = presigner;
        this.bucket = bucket;
    }

    @Override
    public URI presignUpload(String key, String contentType, long size, Duration ttl) {
        var request = presigner.presignPutObject(p -> p
                .signatureDuration(ttl)
                .putObjectRequest(o -> o.bucket(bucket).key(key).contentType(contentType).contentLength(size)));
        return URI.create(request.url().toString());
    }

    @Override
    public OptionalLong size(String key) {
        try {
            return OptionalLong.of(client.headObject(r -> r.bucket(bucket).key(key)).contentLength());
        } catch (NoSuchKeyException missing) {
            return OptionalLong.empty();
        }
    }

    @Override
    public byte[] readHead(String key, int length) {
        return client.getObjectAsBytes(r -> r.bucket(bucket).key(key).range("bytes=0-" + (length - 1)))
                .asByteArray();
    }

    @Override
    public void copy(String fromKey, String toKey) {
        client.copyObject(r -> r.sourceBucket(bucket).sourceKey(fromKey)
                .destinationBucket(bucket).destinationKey(toKey));
    }

    @Override
    public void download(String key, Path target) {
        client.getObject(r -> r.bucket(bucket).key(key), ResponseTransformer.toFile(target));
    }

    @Override
    public void upload(String key, Path source, String contentType) {
        client.putObject(r -> r.bucket(bucket).key(key).contentType(contentType),
                RequestBody.fromFile(source));
    }

    @Override
    public void delete(String key) {
        client.deleteObject(r -> r.bucket(bucket).key(key));
    }
}
