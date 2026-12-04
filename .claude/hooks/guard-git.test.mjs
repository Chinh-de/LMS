// Chạy: node --test .claude/hooks/guard-git.test.mjs
import { test } from 'node:test'
import assert from 'node:assert/strict'
import { spawnSync } from 'node:child_process'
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
