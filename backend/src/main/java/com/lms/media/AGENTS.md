# Module media

**Chủ:** Định (@Chinh-de). **Review chéo:** Phong (@LeTrungPhong). Schema: `media`.

## Trách nhiệm
Upload thẳng vào MinIO bằng link ký; hàng đợi chuyển mã trên PostgreSQL (`skip locked`, lease 2 giờ, tối đa 3 lần,
ADR-0007); FFmpeg ra HLS 720p, sau đó 360p; phát bằng playlist ký sẵn có hạn (ADR-0008); ảnh và PDF; bài YouTube.
Việc chuyển mã chạy ở tiến trình `worker`, không ở `api`.

## Contract (đóng băng)
| Contract | Loại | Bên dùng |
| --- | --- | --- |
| `MediaAssetQuery` | query | course, assessment |
| `PublicImageLinks` | query | course |
| `MediaUploadPolicy` | query | course |
| `MediaAudience` | SPI, course/learning/assessment cài đặt | media (ai được xem asset) |
| `MediaContributorPolicy` | SPI, learning cài đặt | media (ai được upload) |
| `MediaReady` | event | (nội bộ, sẵn cho bên nghe sau này) |

## Bất biến
- Byte video không đi qua API; bucket riêng tư.
- Link phát không token, sai token, hết hạn thì bị từ chối; chỉ người có quyền theo `MediaAudience` mới được cấp.
- Worker chạy lại không tạo file trùng; asset hết lượt thử thì `FAILED`.

## Việc chung
Docker Compose (`infra/`), Testcontainers, profile `worker`, k6 (`infra/loadtest`), `infra/smoke/kill_worker.py`,
port AI `TextGenerator` cùng adapter Claude và Gemini (`shared/infrastructure/ai`, ADR-0011).

## Thứ tự làm
Start/complete upload → hàng đợi + lease → FFmpeg 720p (Template Method) → playlist ký → YouTube, ảnh, PDF → thử
lại → 360p + multipart → k6.

Tham chiếu: `git ls-tree -r --name-only reference-v1 -- backend/src/main/java/com/lms/media`.
