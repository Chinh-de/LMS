# Kết quả đo tải (02/12/2026)

Kịch bản: `lms.js` (k6 1.4.0). Cách chạy ở đầu file kịch bản.

**Máy đo:** AMD Ryzen 5 5600H (6 nhân, 12 luồng), 15 GB RAM, Windows 11, Docker Desktop (12 CPU, 8 GB cho VM).
Cả API, worker (giới hạn 2 CPU), PostgreSQL, Redis, MinIO và k6 cùng chạy trên một máy, k6 gọi qua loopback.

## 1. API khi worker đang chuyển mã

50 người dùng ảo trong 2 phút, trộn bốn loại yêu cầu (danh sách khóa công khai, khóa của tôi, danh sách đăng ký, trang giới thiệu khóa).
Trong lúc đó chạy 2 lượt upload và chuyển mã video 90 giây (106 MB) nối tiếp nhau.

| Chỉ số | Kết quả | Ngưỡng |
| --- | --- | --- |
| p95 thời gian trả lời | 20 ms (trung bình 11 ms, lớn nhất 587 ms) | dưới 300 ms: đạt |
| Tỉ lệ lỗi | 0 trên 5955 yêu cầu | dưới 1%: đạt |
| Thông lượng | 49 yêu cầu/giây | |

Hai lượt chuyển mã (65 và 69 giây) trùng khoảng đầu của lần đo; phần cuối lần đo worker đã rảnh. Chưa đo riêng giai đoạn nặng nhất.

## 2. 200 luồng phát HLS

Tăng dần tới 200 người xem trong 30 giây, giữ 90 giây. Mỗi người xin link phát, lấy playlist rồi tải lần lượt từng segment 720p đúng nhịp phát (6 giây một segment).
Một segment tải lâu hơn thời lượng của nó thì tính là giật.

| Chỉ số | Kết quả | Ngưỡng |
| --- | --- | --- |
| Link phát cấp thành công | 400/400 | |
| Số lần giật | 0 | 0: đạt |
| p95 tải một segment | 16 ms (lớn nhất 105 ms) | dưới 2 giây: đạt |
| Dữ liệu nhận | 5,1 GB trong 160 giây, khoảng 2,3 Mbit/s mỗi luồng | |

## Giới hạn của phép đo

- Máy khách và máy chủ cùng một máy, qua loopback, nên băng thông mạng không bị thử. Với 200 luồng 3 Mbit/s (khoảng 600 Mbit/s) cần mạng thật để kết luận.
- Video thử là video tổng hợp (`testsrc2`), nội dung khác video thật sẽ cho dung lượng segment khác.
- Mọi người xem cùng một video nên MinIO và bộ nhớ đệm hệ điều hành có lợi hơn so với nhiều video khác nhau.
- Một lần chạy, chưa lặp lại để lấy phương sai.
