import assert from 'node:assert/strict';
import { execFileSync, spawnSync } from 'node:child_process';
import {
  copyFileSync, existsSync, mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync,
} from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import test from 'node:test';
import { fileURLToPath } from 'node:url';

const root = fileURLToPath(new URL('../', import.meta.url));

function checkout(t) {
  const cwd = mkdtempSync(join(tmpdir(), 'movieptit context '));
  t.after(() => rmSync(cwd, { recursive: true, force: true }));
  const git = (...args) => execFileSync('git', args, { cwd, stdio: 'pipe' });
  // Use only Git objects from the local project. No network, user files or new commits.
  git('clone', '--quiet', '--shared', '--single-branch', '--no-checkout', root, '.');
  git('switch', '--quiet', '-c', 'test/context');
  mkdirSync(join(cwd, '.codex'), { recursive: true });
  mkdirSync(join(cwd, 'backend'), { recursive: true });
  for (const file of ['.codex/context.mjs', '.gitignore']) {
    copyFileSync(join(root, file), join(cwd, file));
  }
  const run = (...args) => spawnSync(process.execPath, ['../.codex/context.mjs', ...args], {
    cwd: join(cwd, 'backend'), encoding: 'utf8', input: 'PRIVATE_CHAT_CONTENT',
  });
  return { cwd, git, run, note: join(cwd, '.ai/context-test--context.md') };
}

test('startup stays read-only and does not expose file names, notes or chat text', (t) => {
  const { cwd, run, note } = checkout(t);
  writeFileSync(join(cwd, 'PRIVATE_FILENAME'), 'PRIVATE_CONTENT');
  const start = run();
  assert.equal(start.status, 0);
  assert.match(start.stdout, /test\/context @ [0-9a-f]{12}/);
  assert.equal(existsSync(join(cwd, '.ai')), false);
  assert.equal(run('--init').status, 0);
  assert.match(readFileSync(note, 'utf8'), /test\/context/);
  writeFileSync(note, 'PRIVATE_NOTE');
  for (const result of [start, run(), run('--init')]) {
    assert.equal(result.status, 0);
    assert.doesNotMatch(result.stdout + result.stderr, /PRIVATE_/);
  }
  assert.equal(readFileSync(note, 'utf8'), 'PRIVATE_NOTE');
});

test('the note belongs to one branch and detached HEAD cannot initialize it', (t) => {
  const { git, run } = checkout(t);
  assert.equal(run('--init').status, 0);
  assert.match(run().stdout, /context-test--context\.md/);
  git('switch', '--quiet', '-c', 'test-context');
  assert.doesNotMatch(run().stdout, /context-test--context\.md/);
  git('switch', '--quiet', '--detach');
  assert.notEqual(run('--init').status, 0);
  assert.doesNotMatch(run().stdout, /\.ai\//);
});

test('refuses to save notes when Git would track them', (t) => {
  const { cwd, git, run, note } = checkout(t);
  writeFileSync(join(cwd, '.gitignore'), '!.ai/\n!.ai/*.md\n');
  git('config', '--local', 'core.excludesFile', join(cwd, 'empty-excludes'));
  assert.notEqual(run('--init').status, 0);
  assert.equal(existsSync(note), false);
});
