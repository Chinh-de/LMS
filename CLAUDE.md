@AGENTS.md

## Riêng cho Claude Code
- Skill dự án ở `.claude/skills/`: `/start-task`, `/new-usecase`, `/contract-change`, `/lms-review`.
- `.claude/settings.json` có hook chặn `git push` khi HEAD chưa qua `/lms-review`, và chặn `--no-verify`, `--force`,
  push lên `main`. Đừng tìm cách vòng qua hook; nếu bị chặn, chạy `/lms-review`.
- Frontend: Tailwind v4 và shadcn/ui theo `design-system/lms/MASTER.md`; không emoji.
- Module mới làm theo cách tổ chức của module cũ; đọc code mẫu thay vì đoán.
