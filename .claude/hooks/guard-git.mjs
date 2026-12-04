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

const TOKEN = /\d*>&\d+|&>>?|\d*>>?|<+|&&|\|\||[;|&\n()]|(?:"(?:\\.|[^"\\])*"|'[^']*'|[^\s;&|"'()<>])+/g

/** Tách dòng lệnh thành từng lệnh, mỗi lệnh là danh sách từ. Bỏ thân heredoc, chú thích và chuyển hướng. */
function split(line) {
  const text = line
    .replace(/\\\r?\n/g, ' ')
    .replace(/(<<-?[ \t]*(['"]?)(\w+)\2[^\n]*)\n[\s\S]*?\n[ \t]*\3(?=\r?\n|$)/g, '$1')
  const commands = [[]]
  let comment = false
  let redirect = false
  for (const [token] of text.matchAll(TOKEN)) {
    if (/^(&&|\|\||[;|&\n()])$/.test(token)) {
      if (comment && token !== '\n') continue
      comment = redirect = false
      commands.push([])
    } else if (comment || token.startsWith('#')) comment = true
    else if (/^\d*>&\d+$/.test(token)) continue
    else if (/^(&>>?|\d*>>?|<+)$/.test(token)) redirect = true
    else if (redirect) redirect = false
    else commands.at(-1).push(token.replace(/^(["'])([\s\S]*)\1$/, '$2'))
  }
  return commands.filter((words) => words.length).flatMap(unwrap)
}

/** Bỏ phần đứng trước lệnh thật (biến môi trường, từ khóa shell) và mở `bash -c "..."`. */
function unwrap(words) {
  const start = words.findIndex((w) => !/^(\w+=.*|if|then|else|elif|do|while|until|!|\{|time|command|env|exec)$/.test(w))
  const rest = start < 0 ? [] : words.slice(start)
  const flag = rest.findIndex((w) => /^-[a-z]*c$/.test(w))
  if (/(^|\/)(ba|z)?sh(\.exe)?$/.test(rest[0] ?? '') && flag > 0) return split(rest[flag + 1] ?? '')
  return [rest]
}

/** Lệnh con của git và đối số của nó, bỏ qua tùy chọn đứng trước lệnh con. */
function gitCall(words) {
  if (!/(^|\/)git(\.exe)?$/.test(words[0] ?? '')) return null
  let i = 1
  while (words[i]?.startsWith('-')) i += /^(-c|-C|--git-dir|--work-tree|--namespace)$/.test(words[i]) ? 2 : 1
  return { name: words[i], args: words.slice(i + 1) }
}

function requireStamp(ref) {
  const sha = git('rev-parse', '--verify', `${ref}^{commit}`)
  const stamp = join(git('rev-parse', '--git-common-dir'), 'lms-review', sha)
  if (!existsSync(stamp)) block(`${ref} (${sha.slice(0, 8)}) chưa qua /lms-review. Chạy /lms-review trước khi push.`)
}

function checkPush(args) {
  if (args.includes('--no-verify')) block('Không dùng --no-verify. Chạy /lms-review rồi push.')
  if (args.some((a) => a === '--all' || a === '--branches')) block('Không push mọi nhánh một lượt. Ghi rõ tên nhánh.')
  // -o và --push-option nhận giá trị ở từ kế tiếp
  const positional = args.filter((a, i) => !a.startsWith('-') && !/^(-o|--push-option)$/.test(args[i - 1] ?? ''))
  const refs = positional.slice(1)
  if (args.some((a) => /^--(force|mirror)/.test(a) || /^-[a-zA-Z]*f/.test(a)) || refs.some((r) => r.startsWith('+'))) {
    block('Không force push. Nếu cần viết lại lịch sử nhánh của mình, hỏi người dùng trước.')
  }
  if (refs.includes(':')) block('Refspec ":" đẩy mọi nhánh trùng tên, gồm cả main. Ghi rõ tên nhánh.')
  const current = () => git('rev-parse', '--abbrev-ref', 'HEAD')
  const targets = refs.map((r) => {
    const target = r.split(':').at(-1).replace(/^(refs\/)?heads\//, '')
    return target === 'HEAD' || target === '@' ? current() : target
  })
  if (refs.length === 0 && !args.includes('--tags')) targets.push(current())
  if (targets.some((t) => t === 'main' || t === 'master')) block('Không push lên main. Push nhánh việc và mở pull request.')
  const deletes = args.includes('--delete') || args.includes('-d')
  if (deletes || (args.includes('--tags') && refs.length === 0)) return
  // Nguồn rỗng (":nhánh") là xóa nhánh trên remote
  const sources = refs.length ? refs.map((r) => r.split(':')[0]).filter(Boolean) : ['HEAD']
  sources.forEach(requireStamp)
}

// Dấu review được kiểm trước khi dòng lệnh chạy, nên lệnh đổi HEAD đứng trước push làm phép kiểm vô nghĩa
const MOVES_HEAD = /^(commit|merge|rebase|cherry-pick|revert|pull|reset|am|checkout|switch)$/
let moved = false
for (const words of split(command)) {
  if (/^(npm|yarn)$/.test(words[0]) && /^(i|install|add|run|ci|exec)$/.test(words[1] ?? '')) {
    block('Web chỉ dùng pnpm. Không chạy npm hay yarn.')
  }
  const call = gitCall(words)
  if (call?.name === 'commit' && call.args.some((a) => a === '--no-verify' || /^-[a-ln-z]*n/.test(a))) {
    block('Không dùng --no-verify khi commit.')
  }
  if (call?.name === 'push') {
    if (moved) block('Không push chung dòng với lệnh đổi HEAD (commit, merge, switch...). Chạy push thành lệnh riêng.')
    checkPush(call.args)
  }
  moved ||= MOVES_HEAD.test(call?.name ?? '')
}

if (/\bgit\b[^\n]*\bcommit\b/.test(command) && /(Co-Authored-By:\s*Claude|Generated with \[?Claude)/i.test(command)) {
  block('Commit không kèm dòng ghi công AI (luật dự án). Bỏ dòng Co-Authored-By / Generated with.')
}

process.exit(0)
