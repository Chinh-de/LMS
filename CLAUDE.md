@AGENTS.md

## Riêng cho Claude Code
- Skill dự án ở `.claude/skills/`: `/start-task`, `/new-usecase`, `/contract-change`, `/lms-review`.
- `.claude/settings.json` có hook chặn `git push` khi HEAD chưa qua `/lms-review`, và chặn `--no-verify`, `--force`,
  push lên `main`. Đừng tìm cách vòng qua hook; nếu bị chặn, chạy `/lms-review`.
- Frontend: Tailwind v4 và shadcn/ui theo `design-system/lms/MASTER.md`; không emoji.
- Khi cần xem cách bản tham chiếu làm, đọc bằng `git show reference-v1:<đường dẫn>` thay vì đoán.
