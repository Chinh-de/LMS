package com.lms.media.infrastructure.storage;

import software.amazon.awssdk.services.s3.model.Part;
import software.amazon.awssdk.services.s3.model.CompletedPart;
import com.lms.media.application.port.MediaStorage;
import org.springframework.http.ContentDisposition;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.core.sync.ResponseTransformer;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.net.URI;
import java.nio.charset.StandardCharsets;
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
    public String startMultipart(String key, String contentType) {
        return client.createMultipartUpload(r -> r.bucket(bucket).key(key).contentType(contentType)).uploadId();
    }

    @Override
    public URI presignPart(String key, String uploadId, int partNumber, long size, Duration ttl) {
        var request = presigner.presignUploadPart(p -> p
                .signatureDuration(ttl)
                .uploadPartRequest(u -> u.bucket(bucket).key(key).uploadId(uploadId)
                        .partNumber(partNumber).contentLength(size)));
        return URI.create(request.url().toString());
    }

    @Override
    public void completeMultipart(String key, long expectedSize) {
        // Server tự liệt kê phần đã nhận nên trình duyệt không cần đọc ETag
        for (var upload : client.listMultipartUploads(r -> r.bucket(bucket).prefix(key)).uploads()) {
            if (!upload.key().equals(key)) {
                continue;
            }
            var parts = client.listPartsPaginator(r -> r.bucket(bucket).key(key).uploadId(upload.uploadId()))
                    .parts().stream().toList();
            if (parts.stream().mapToLong(Part::size).sum() != expectedSize) {
                continue;
            }
            var completed = parts.stream()
                    .map(part -> CompletedPart.builder()
                            .partNumber(part.partNumber()).eTag(part.eTag()).build())
                    .toList();
            client.completeMultipartUpload(r -> r.bucket(bucket).key(key).uploadId(upload.uploadId())
                    .multipartUpload(m -> m.parts(completed)));
            return;
        }
    }

    @Override
    public URI presignDownload(String key, Duration ttl, String downloadName) {
        var request = presigner.presignGetObject(p -> p
                .signatureDuration(ttl)
                .getObjectRequest(o -> {
                    o.bucket(bucket).key(key);
                    if (downloadName != null) {
                        o.responseContentDisposition(ContentDisposition.attachment()
                                .filename(downloadName, StandardCharsets.UTF_8).build().toString());
                    }
                }));
        return URI.create(request.url().toString());
    }

    @Override
    public String readText(String key) {
        return client.getObjectAsBytes(r -> r.bucket(bucket).key(key)).asUtf8String();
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
