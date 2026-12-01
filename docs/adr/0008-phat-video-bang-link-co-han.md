# ADR-0008: Phát video bằng playlist ký sẵn

**Trạng thái:** chấp nhận (01/12/2026). Thay cho phương án Nginx `secure_link` trong đặc tả.

**Bối cảnh:** bucket phải riêng tư; byte video không đi qua API; trình duyệt đã cần truy cập MinIO để upload.

**Quyết định:** sau khi kiểm tra quyền, API cấp token HMAC (hạn 4 giờ) nằm trong đường dẫn playlist.
API đọc playlist, thay mỗi segment bằng link đọc có chữ ký của S3, cùng hạn với token.

**Phương án khác:** Nginx `secure_link` đứng trước MinIO. Nginx phải tự xác thực với MinIO (thêm module
hoặc gateway), hoặc phải mở quyền đọc ẩn danh cho thư mục HLS, khi đó người ta bỏ qua Nginx được.

**Hệ quả:** bớt một thành phần và dùng được với storage S3 khác. API phục vụ playlist một lần cho mỗi
lượt xem (playlist VOD). Người có link còn hạn vẫn chia sẻ hoặc tải được video. Thu hồi quyền không
vô hiệu link đã cấp trước khi hết hạn. Phát ở tải cao dồn lên MinIO, cần đo ở bước load test.

## Bổ sung: hai chất lượng

`index.m3u8` là playlist tổng, trỏ tới `v720.m3u8` và `v360.m3u8` bằng đường dẫn tương đối nên cả ba dùng chung token; API chỉ viết lại các dòng segment. Video xử lý trước thay đổi này chỉ có `index.m3u8` trỏ thẳng tới segment và vẫn phát được.
