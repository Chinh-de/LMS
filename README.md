# Nền tảng học trực tuyến

Đặc tả: `Đặc tả đề tài Nền tảng học trực tuyến.md`. Kế hoạch: `docs/superpowers/plans/`.

## Cần cài
Java 21, Node 24, pnpm 9, Docker Desktop (đang chạy). Maven dùng wrapper có sẵn. FFmpeg dùng cho phần video.

## Chạy lần đầu
Tạo `.env` từ `.env.example` và đổi mật khẩu. Các lệnh dưới dùng Git Bash, chạy ở thư mục gốc.

    docker compose --env-file .env -f infra/docker-compose.yml up -d --wait
    (set -a; . ./.env; set +a; cd backend && ./mvnw spring-boot:run)
    (cd web && pnpm install && pnpm dev)

- API: http://localhost:8080/actuator/health
- Web: http://localhost:5173

## Kiểm tra
    (cd backend && ./mvnw verify)    # cần Docker (Testcontainers)
    (cd web && pnpm check)
