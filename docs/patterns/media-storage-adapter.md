# Adapter: đang dùng

**Vấn đề:** AWS SDK có kiểu, lỗi và cách gọi riêng. Use case upload chỉ cần: cấp link ghi, hỏi cỡ,
đọc đầu file, chép, xóa.

**Cách áp dụng:** port `MediaStorage` (target), `S3MediaStorage` (adapter) bọc `S3Client` và
`S3Presigner` (adaptee).

**Nếu không dùng:** use case phụ thuộc SDK, không test được bằng storage giả, đổi nơi lưu phải sửa
nghiệp vụ.

**Bằng chứng:** `UploadUseCasesTest` chạy với storage giả; `MediaUploadApiIT` chạy với MinIO thật.

**Chỉ có một adapter thật.** Không viết thêm `LocalStorage` chỉ để minh họa.
