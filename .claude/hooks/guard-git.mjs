// Hook PreToolUse của Claude Code cho Bash và PowerShell.
// Chặn (exit 2): push lên main, --force, --no-verify, push khi HEAD chưa qua /lms-review,
// commit có dòng ghi công AI, npm/yarn trong web.
import { execFileSync } from 'node:child_process'
import { existsSync } from 'node:fs'
import { join } from 'node:path'

let input = ''
for await (const chunk of process.stdin) input += chunk
const command = String(JSON.parse(input || '{}')?.tool_input?.command ?? '')

const block = (reason) => {
  process.stderr.write(`${reason}\n`)
  process.exit(2)
}
const git = (...args) => execFileSync('git', args, { encoding: 'utf8' }).trim()

if (/\b(npm|yarn)\s+(i|install|add|run|ci|exec)\b/.test(command)) {
  block('Web chỉ dùng pnpm. Không chạy npm hay yarn.')
}

if (/\bgit\s+(?:-[cC]\s+\S+\s+|--?[\w-]+(?:=\S+)?\s+)*commit\b/.test(command) &&/(Co-Authored-By:\s*Claude|Generated with \[?Claude)/i.test(command)) {
  block('Commit không kèm dòng ghi công AI (luật dự án). Bỏ dòng Co-Authored-By / Generated with.')
}

// "push" phải là lệnh con của git (cho phép tùy chọn như -c k=v, -C dir), không phải chữ trong commit message
const isPush = /\bgit\s+(?:-[cC]\s+\S+\s+|--?[\w-]+(?:=\S+)?\s+)*push\b/.test(command)

if (isPush) {
  if (/--no-verify/.test(command)) block('Không dùng --no-verify. Chạy /lms-review rồi push.')
  if (/(--force\b|--force-with-lease|\s-f\b|\s\+\S)/.test(command)) {
    block('Không force push. Nếu cần viết lại lịch sử nhánh của mình, hỏi người dùng trước.')
  }
  if (/(^|\s|:)(main|master)(\s|$)/.test(command.replace(/^.*?\bpush\b/s, ''))) {
    block('Không push lên main. Push nhánh việc và mở pull request.')
  }
  const branch = git('rev-parse', '--abbrev-ref', 'HEAD')
  if (branch === 'main' || branch === 'master') block('Đang ở main. Tạo nhánh việc trước (/start-task).')
  if (!/--tags\b/.test(command)) {
    const sha = git('rev-parse', 'HEAD')
    const stamp = join(git('rev-parse', '--git-common-dir'), 'lms-review', sha)
    if (!existsSync(stamp)) block(`HEAD ${sha.slice(0, 8)} chưa qua /lms-review. Chạy /lms-review trước khi push.`)
  }
}

process.exit(0)
