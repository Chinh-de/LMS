# Nền tảng học trực tuyến

> **Đang làm lại (03–10/12/2026).** Nhóm viết lại phần ruột từng module; `main` hiện chỉ có nền móng, `contracts/`
> và stub. Hệ thống đầy đủ ở tag `reference-v1`. Kế hoạch: `docs/team/KE-HOACH.md`; quy trình: `CONTRIBUTING.md`.
> Trong lúc identity còn là stub: không có đăng nhập, gửi header `X-User-Id: <uuid>` để giả làm người dùng.
> CSDL dev cũ phải xóa (`docker compose ... down -v`) vì migration của module đã được gỡ.
> Phần dưới mô tả hệ thống ở `reference-v1`.

Hệ thống học trực tuyến cỡ nhỏ cho đồ án môn Kiến trúc phần mềm: Modular Monolith, bên trong mỗi module theo
Clean Architecture. Backend Java 21 và Spring Boot, web React.

## Tính năng

| Đối tượng | Làm được gì |
| --- | --- |
| Khách | Trang giới thiệu; tìm khóa theo tên, lọc theo lớp và môn; xem mục lục trước khi đăng ký |
| Học viên | Học video (upload hoặc YouTube), bài đọc, tài liệu; làm bài kiểm tra có giờ; nộp bài tập; hỏi đáp; chứng chỉ; lịch sử và biểu đồ tiến độ |
| Giảng viên | Soạn khóa, ngân hàng câu hỏi, đề, bài tập; trang Chấm bài và Hỏi đáp gộp mọi khóa; báo cáo kèm biểu đồ, xuất PDF/Excel |
| Trợ giảng | Chấm bài và trả lời hỏi đáp trong khóa được phân công |
| Quản trị | Tổng quan, tài khoản (lọc, khóa, đổi vai trò, đặt lại mật khẩu), phân quyền, danh mục, nhật ký |
| Tùy chọn | AI (Claude hoặc Gemini): soạn câu hỏi nháp, tóm tắt bài, nhận xét; tắt khi không có API key |

## Cần cài
- Docker Desktop (đang chạy)
- Node 24 và pnpm 9. Web **chỉ dùng pnpm** (phiên bản ghim ở `packageManager` trong `web/package.json`).
- Chỉ khi chạy backend ngoài Docker hoặc chạy test: Java 21, FFmpeg và ffprobe trong PATH. Maven dùng wrapper có sẵn.
- Chỉ khi chạy script mẫu: Python 3.

## Chạy
Các lệnh dùng Git Bash, ở thư mục gốc. Lần đầu: tạo `backend/.env` từ `backend/.env.example` và điền giá trị
bí mật; tạo `web/.env` từ `web/.env.example`.

    docker compose --env-file backend/.env -f infra/docker-compose.yml -f infra/docker-compose.dev.yml --profile app up -d --build
    (cd web && pnpm install && pnpm dev)

| Địa chỉ | Là gì |
| --- | --- |
| http://localhost:5173 | Web |
| http://localhost:8080/actuator/health | API |
| http://localhost:8025 | Mailpit, xem email thông báo |
| http://localhost:9001 | MinIO console |

Sửa mã backend thì chạy lại lệnh `up -d --build`.

### Chạy backend ngoài Docker
Chỉ dựng hạ tầng bằng Docker, rồi chạy API và worker ở hai cửa sổ. Thiếu worker thì không chuyển mã video,
không gửi email, không tự nộp bài và không nhắc hạn.

    docker compose --env-file backend/.env -f infra/docker-compose.yml up -d --wait
    (cd backend && set -a && . ./.env && set +a && ./mvnw spring-boot:run -Dspring-boot.run.profiles=api,dev)
    (cd backend && set -a && . ./.env && set +a && ./mvnw spring-boot:run -Dspring-boot.run.profiles=worker)

### Tài khoản mẫu (profile dev)
Mật khẩu chung là `SEED_PASSWORD` trong `backend/.env`.

| Email | Vai trò |
| --- | --- |
| admin@lms.test | Quản trị |
| giangvien@lms.test | Giảng viên |
| trogiang@lms.test | Học viên, được gán trợ giảng trong khóa mẫu |
| hocvien@lms.test | Học viên |

### Dữ liệu mẫu
Chạy trên CSDL trống, hệ thống đang chạy. Cần biến môi trường `SEED_PASSWORD` và `DB_USER` (lấy từ `backend/.env`).

    python infra/demo/seed_school.py   # 20 khóa lớp 1 đến 12, 40 học sinh giả; video YouTube, ảnh bìa Wikimedia
    python infra/demo/seed_demo.py     # một khóa có video upload; cần FFmpeg; dùng cho Postman và e2e AI

Nguồn ảnh bìa: `infra/demo/covers/NGUON.md`.

### Bật AI
Điền `LMS_AI_PROVIDER` (`claude` hoặc `gemini`) và `LMS_AI_API_KEY` trong `backend/.env`; `LMS_AI_MODEL` để trống
thì dùng mặc định. Gọi API có thể tính phí.

## Kiểm tra
    (cd backend && ./mvnw verify)      # kiến trúc, unit, tích hợp (cần Docker), độ phủ
    (cd web && pnpm check)             # kiểu, lint, test, build
    (cd web && pnpm e2e)               # Playwright với Chrome; hệ thống phải đang chạy, đặt SEED_PASSWORD

CI (`.github/workflows/ci.yml`) chạy hai lệnh đầu khi push lên `main` và khi mở pull request.

## Cấu trúc
    backend/        mã Java; mỗi module: contracts, domain, application, infrastructure, presentation
    web/            React, Vite, Tailwind, shadcn/ui
    infra/          docker-compose, dữ liệu mẫu (demo), đo tải (loadtest), kịch bản thử (smoke)
    docs/           adr, architecture, patterns, kế hoạch
    design-system/  quy ước giao diện

## Tài liệu
| Tài liệu | Ở đâu |
| --- | --- |
| Tài liệu kiến trúc tổng hợp | `docs/KIEN-TRUC.md` |
| Đặc tả đề tài | `Đặc tả đề tài Nền tảng học trực tuyến.md` |
| Quyết định kiến trúc | `docs/adr/` (0001 đến 0012) |
| Sơ đồ C4, triển khai, sequence | `docs/architecture/` (nguồn PlantUML, ảnh trong `out/`) |
| Design pattern dùng và bỏ | `docs/patterns/` |
| Kết quả đo tải | `infra/loadtest/KET-QUA.md` |
| Postman | `infra/demo/lms.postman_collection.json` |
| REST Client | `infra/demo/demo.http` (sinh bởi `seed_demo.py`) |
| Quy tắc viết mã | `CLAUDE.md` |

## Giới hạn đã biết
- Đăng ký không xác minh email; không có quên mật khẩu (quản trị viên đặt lại).
- Hạn mức AI tính trong bộ nhớ từng tiến trình.
- Đổi vai trò hoặc thu quyền tạo khóa không gỡ người đó khỏi các khóa đang dạy.
- Đo tải thực hiện trên một máy, chưa qua mạng thật.
