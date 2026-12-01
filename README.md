# Nền tảng học trực tuyến

Đặc tả: `Đặc tả đề tài Nền tảng học trực tuyến.md`. Kế hoạch: `docs/superpowers/plans/`.

## Cần cài
Java 21, Node 24, pnpm 9, Docker Desktop (đang chạy). Maven dùng wrapper có sẵn. FFmpeg (gồm ffprobe) phải có trong PATH để chạy test và worker trên máy.

## Chạy lần đầu
Tạo `backend/.env` từ `backend/.env.example` và điền các giá trị bí mật; tạo `web/.env` từ `web/.env.example`. Các lệnh dưới dùng Git Bash, chạy ở thư mục gốc.

    docker compose --env-file backend/.env -f infra/docker-compose.yml up -d --wait
    (cd backend && set -a && . ./.env && set +a && ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev)
    (cd web && pnpm install && pnpm dev)

- API: http://localhost:8080/actuator/health
- Web: http://localhost:5173
- MinIO console: http://localhost:9001 (tài khoản trong `backend/.env`)

## Kiểm tra
    (cd backend && ./mvnw verify)    # cần Docker (Testcontainers)
    (cd web && pnpm check)
