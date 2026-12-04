// Hook PreToolUse của Claude Code cho Bash và PowerShell.
// Chặn (exit 2): push lên main, --force, --no-verify, push commit chưa qua /lms-review,
// commit có dòng ghi công AI, npm/yarn trong web. Lỗi bất ngờ cũng chặn.
import { execFileSync } from 'node:child_process'
import { existsSync } from 'node:fs'
import { join } from 'node:path'

const block = (reason) => {
  process.stderr.write(`${reason}\n`)
  process.exit(2)
}
process.on('uncaughtException', (error) => block(`Hook kiểm tra git gặp lỗi: ${error.message}`))

let input = ''
for await (const chunk of process.stdin) input += chunk
let command
try {
  command = String(JSON.parse(input || '{}')?.tool_input?.command ?? '')
} catch {
  block('Hook kiểm tra git không đọc được đầu vào.')
}
const git = (...args) => execFileSync('git', args, { encoding: 'utf8' }).trim()

/** Tách dòng lệnh thành từng lệnh, mỗi lệnh là danh sách từ; chữ trong nháy giữ nguyên một từ. */
function split(line) {
  const commands = [[]]
  for (const [token] of line.matchAll(/(?:"(?:\\.|[^"\\])*"|'[^']*'|[^\s;&|"']+)+|&&|\|\||[;|&\n]/g)) {
    if (/^(&&|\|\||[;|&\n])$/.test(token)) commands.push([])
    else commands.at(-1).push(token.replace(/["']/g, ''))
  }
  return commands.filter((words) => words.length)
}

/** Lệnh con của git và đối số của nó, bỏ qua tùy chọn như -c k=v, -C dir. */
function gitCall(words) {
  if (words[0] !== 'git') return null
  let i = 1
  while (words[i]?.startsWith('-')) i += words[i] === '-c' || words[i] === '-C' ? 2 : 1
  return { name: words[i], args: words.slice(i + 1) }
}

function requireStamp(ref) {
  const sha = git('rev-parse', '--verify', `${ref}^{commit}`)
  const stamp = join(git('rev-parse', '--git-common-dir'), 'lms-review', sha)
  if (!existsSync(stamp)) block(`${ref} (${sha.slice(0, 8)}) chưa qua /lms-review. Chạy /lms-review trước khi push.`)
}

function checkPush(args) {
  if (args.includes('--no-verify')) block('Không dùng --no-verify. Chạy /lms-review rồi push.')
  const refs = args.filter((a) => !a.startsWith('-')).slice(1)
  if (args.some((a) => /^--(force|mirror)/.test(a) || /^-[a-zA-Z]*f/.test(a)) || refs.some((r) => r.startsWith('+'))) {
    block('Không force push. Nếu cần viết lại lịch sử nhánh của mình, hỏi người dùng trước.')
  }
  const targets = refs.map((r) => r.split(':').at(-1).replace(/^refs\/heads\//, ''))
  if (targets.some((t) => t === 'main' || t === 'master')) block('Không push lên main. Push nhánh việc và mở pull request.')
  if (args.includes('--delete') || (args.includes('--tags') && refs.length === 0)) return
  if (refs.length === 0) {
    const branch = git('rev-parse', '--abbrev-ref', 'HEAD')
    if (branch === 'main' || branch === 'master') block('Đang ở main. Tạo nhánh việc trước (/start-task).')
    requireStamp('HEAD')
    return
  }
  // Nguồn rỗng (":nhánh") là xóa nhánh trên remote
  refs.map((r) => r.split(':')[0]).filter(Boolean).forEach(requireStamp)
}

for (const words of split(command)) {
  if (/^(npm|yarn)$/.test(words[0]) && /^(i|install|add|run|ci|exec)$/.test(words[1] ?? '')) {
    block('Web chỉ dùng pnpm. Không chạy npm hay yarn.')
  }
  const call = gitCall(words)
  if (call?.name === 'commit' && call.args.includes('--no-verify')) block('Không dùng --no-verify khi commit.')
  if (call?.name === 'push') checkPush(call.args)
}

if (/\bgit\b[^\n]*\bcommit\b/.test(command) && /(Co-Authored-By:\s*Claude|Generated with \[?Claude)/i.test(command)) {
  block('Commit không kèm dòng ghi công AI (luật dự án). Bỏ dòng Co-Authored-By / Generated with.')
}

process.exit(0)
