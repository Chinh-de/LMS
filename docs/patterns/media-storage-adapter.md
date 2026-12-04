# Adapter: object storage

## Vấn đề
AWS SDK có kiểu, lỗi và cách gọi riêng. Use case chỉ cần cấp link ghi, hỏi cỡ, đọc đầu file, chép, xóa.

## Vai trò
| Vai trò GoF | Trong dự án |
| --- | --- |
| Target | port `MediaStorage` |
| Adapter | `S3MediaStorage` |
| Adaptee | `S3Client`, `S3Presigner` của AWS SDK |
| Client | các use case upload và phát |

## Mã

### 1. Giao diện ứng dụng cần
`backend/src/main/java/com/lms/application/port/media/MediaStorage.java`

```java
/** Nơi lưu file, độc lập với nhà cung cấp. */
public interface MediaStorage {

    /** Link cho client ghi thẳng một file đúng loại và đúng kích thước. */
    URI presignUpload(String key, String contentType, long size, Duration ttl);

    /** Bắt đầu tải một file theo nhiều phần, trả về mã phiên. */
    String startMultipart(String key, String contentType);

    /** Link cho client ghi một phần, đánh số từ 1. */
    URI presignPart(String key, String uploadId, int partNumber, long size, Duration ttl);

    /**
     * Ghép các phần đã nhận thành file khi tổng cỡ đúng bằng {@code expectedSize}. Chưa đủ phần
     * hoặc không có phiên nào thì không làm gì.
     */
    void completeMultipart(String key, long expectedSize);

    /** Link đọc có hạn. {@code downloadName} khác null thì trình duyệt tải về với tên đó. */
    URI presignDownload(String key, Duration ttl, String downloadName);

    String readText(String key);

    /** Rỗng nếu file chưa tồn tại. */
    OptionalLong size(String key);

    byte[] readHead(String key, int length);

    void copy(String fromKey, String toKey);

    /** {@code target} chưa được tồn tại. */
    void download(String key, Path target);

    void upload(String key, Path source, String contentType);

    /** Xóa file không tồn tại không phải là lỗi. */
    void delete(String key);
}
```

### 2. Adapter chuyển lời gọi sang SDK
`backend/src/main/java/com/lms/infrastructure/storage/media/S3MediaStorage.java`

```java
@Override
public URI presignUpload(String key, String contentType, long size, Duration ttl) {
    var request = presigner.presignPutObject(p -> p
            .signatureDuration(ttl)
            .putObjectRequest(o -> o.bucket(bucket).key(key).contentType(contentType).contentLength(size)));
    return URI.create(request.url().toString());
}
```

`backend/src/main/java/com/lms/infrastructure/storage/media/S3MediaStorage.java`

```java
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
```

## Lợi ích
Use case không phụ thuộc SDK, test được bằng storage giả; đổi nơi lưu không sửa nghiệp vụ.

**Bằng chứng:** `UploadUseCasesTest` (storage giả), `MediaUploadApiIT` (MinIO thật).
