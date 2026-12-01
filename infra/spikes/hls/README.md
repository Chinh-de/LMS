# Thử nghiệm: HLS với link có hạn (code thử, không dùng cho sản phẩm)

Chạy: `bash run.sh`

## Công thức ký (dùng cho plan 04)

    token = base64url( md5( "{expires}/{assetId} {secret}" ) )   # bỏ dấu "="
    URL   = /hls/{token}/{expires}/{assetId}/index.m3u8

`expires` là Unix time tính bằng giây. Cấu hình Nginx: `nginx.conf.template`.

## Kết quả ngày 01/12/2026

| Trường hợp | Mã trả về |
| --- | --- |
| Playlist và segment với link đúng | 200 |
| Token sai, đổi assetId, kéo dài thời hạn | 403 |
| Link hết hạn | 410 |
| Truy cập thẳng file, không qua `/hls/` | 404 |

Chuyển clip 60 giây từ 1080p sang 720p (`-preset veryfast`) trên Ryzen 5 5600H, FFmpeg 9.0.1 chạy trên máy chủ (không trong container):
tự động chọn số luồng 5,9 giây; `-threads 2` 9,2 giây.

**Không dùng số này để ước lượng video thật:** clip là hình mẫu tổng hợp, và `-threads 2` không giống giới hạn 2 CPU của container. Cần đo lại với video bài giảng thật.

## Điều rút ra

- Segment dùng đường dẫn tương đối nên không cần viết lại playlist.
- Đặt keyframe đều (`-g 180 -keyint_min 180` với 30 fps cho segment 6 giây). Plan 04 phải tính theo fps của video đầu vào.
- `secure_link` dùng MD5 ghép secret: đủ cho đồ án, nên nói rõ khi bảo vệ.
- Người có link còn hạn vẫn chia sẻ hoặc tải được video.
- Thời hạn phải dài hơn thời gian xem, hoặc có cơ chế cấp lại.
