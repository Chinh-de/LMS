// Chạy: node --test .claude/hooks/guard-git.test.mjs
import { test } from 'node:test'
import assert from 'node:assert/strict'
import { execFileSync, spawnSync } from 'node:child_process'
import { mkdirSync, mkdtempSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { fileURLToPath } from 'node:url'

const hook = fileURLToPath(new URL('./guard-git.mjs', import.meta.url))
const run = (command, input = JSON.stringify({ tool_input: { command } })) =>
  spawnSync('node', [hook], { input, encoding: 'utf8' })

const blocked = [
  'git push origin main',
  'git push origin HEAD:refs/heads/main',
  'git push origin "main"',
  'git push -uf origin feat/1-x',
  'git push --force origin feat/1-x',
  'git push --mirror origin',
  'git push origin +feat/1-x',
  'git push --tags origin main',
  'git push --no-verify origin feat/1-x',
  'git commit --no-verify -m x',
  'git commit -m "x" -m "Co-Authored-By: Claude <a@b>"',
  'cd web && npm install',
]
for (const command of blocked) {
  test(`chặn: ${command}`, () => assert.equal(run(command).status, 2))
}

const allowed = [
  'git status',
  'git commit -m "docs: giải thích --no-verify và push lên main"',
  'git push --tags',
  'gh pr create --base main --title x',
  'echo "npm install"',
]
for (const command of allowed) {
  test(`cho qua: ${command}`, () => assert.equal(run(command).status, 0))
}

test('--base main cùng dòng với git push không bị coi là push lên main', () => {
  const result = run('git push -u origin feat/1-x && gh pr create --base main')
  assert.doesNotMatch(result.stderr, /Không push lên main/)
})

for (const command of ['git push origin HEAD:refs/heads/main', 'git push origin "main"', 'git push --tags origin main']) {
  test(`chặn vì main: ${command}`, () => assert.match(run(command).stderr, /Không push lên main/))
}
for (const command of ['git push -uf origin feat/1-x', 'git push --mirror origin']) {
  test(`chặn vì force: ${command}`, () => assert.match(run(command).stderr, /Không force push/))
}

test('đầu vào hỏng thì chặn', () => assert.equal(run('', 'không phải json').status, 2))

// Repo tạm đang ở main, HEAD đã có dấu review
const repo = mkdtempSync(join(tmpdir(), 'guard-'))
const inRepo = (...args) => execFileSync('git', args, { cwd: repo, encoding: 'utf8' }).trim()
inRepo('init', '-q', '-b', 'main')
inRepo('-c', 'user.name=t', '-c', 'user.email=t@t', 'commit', '-q', '--allow-empty', '-m', 'x')
inRepo('branch', 'feat/1-x')
mkdirSync(join(repo, '.git', 'lms-review'))
writeFileSync(join(repo, '.git', 'lms-review', inRepo('rev-parse', 'HEAD')), '')
const runInRepo = (command) =>
  spawnSync('node', [hook], { cwd: repo, input: JSON.stringify({ tool_input: { command } }), encoding: 'utf8' })

for (const command of [
  'git push -u origin feat/1-x 2>&1',
  'git push origin feat/1-x > /dev/null',
  'git push origin feat/1-x # ghi chú',
  'git push -o ci.skip origin feat/1-x',
  'git push -d origin feat/9-cu',
  "cat > a.txt <<'EOF'\ngit push origin main\nnpm install\nEOF",
]) {
  test(`đã review thì cho qua: ${command}`, () => assert.equal(runInRepo(command).status, 0, runInRepo(command).stderr))
}

for (const command of [
  'git push origin HEAD',
  'git push -u origin @',
  'git push',
  'git push --all origin',
  'FOO=1 git push origin main',
  '(git push origin main)',
  'bash -c "git push origin main"',
  'if true; then git push origin main; fi',
  'git.exe push origin main',
  'git --git-dir .git push origin main',
  'git push \\\n  origin main',
]) {
  test(`đang ở main thì chặn: ${command}`, () => assert.equal(runInRepo(command).status, 2))
}

for (const command of [
  'git commit -m x && git push origin feat/1-x',
  'git switch feat/1-x; git push',
  'git push origin :',
  'git push origin feat/1-x:heads/main',
]) {
  test(`đã review vẫn chặn: ${command}`, () => assert.equal(runInRepo(command).status, 2))
}

test('git commit -n bị chặn', () => assert.equal(runInRepo('git commit -nm x').status, 2))
