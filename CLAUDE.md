@AGENTS.md

## Riêng cho Claude Code
- Skill dự án ở `.claude/skills/`: `/start-task`, `/new-usecase`, `/contract-change`, `/lms-review`.
- `.claude/settings.json` có hook chặn `--no-verify`, `--force` và push lên `main`. Đừng tìm cách vòng qua hook.
- Frontend: Tailwind v4 và shadcn/ui theo `design-system/lms/MASTER.md`; không emoji.
- Module mới làm theo cách tổ chức của module cũ; đọc code mẫu thay vì đoán.
