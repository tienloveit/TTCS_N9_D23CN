// SessionStart receives only the text on stdout. Never inject file contents or a transcript.
import { execFileSync } from 'node:child_process';
import { lstatSync, mkdirSync, writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

const root = fileURLToPath(new URL('../', import.meta.url));
process.chdir(root);
const git = (...args) => execFileSync('git', ['--no-optional-locks', ...args], {
  encoding: 'utf8', windowsHide: true, stdio: ['ignore', 'pipe', 'pipe'],
});

function context(init) {
  const status = git('status', '--porcelain=v2', '--branch', '--untracked-files=normal');
  const branch = status.match(/^# branch\.head (.+)$/m)?.[1];
  const head = status.match(/^# branch\.oid ([0-9a-f]+)$/m)?.[1]?.slice(0, 12);
  const changes = status.match(/^[12u?] /gm)?.length ?? 0;

  // Limit paths and hook text to the project's branch naming convention.
  if (!head || !branch || !/^[a-z0-9]+(?:-[a-z0-9]+)*(?:\/[a-z0-9]+(?:[.-][a-z0-9]+)*)?$/.test(branch)) {
    console.log('MoviePTIT · Kiểm tra git status -sb và AGENTS.md. Không chọn ghi chú tự động cho HEAD này.');
    if (init) process.exitCode = 1;
    return;
  }

  // "--" cannot occur in a valid slug, so fix/foo and fix-foo stay distinct.
  const note = `.ai/context-${branch.replace('/', '--')}.md`;
  console.log(`MoviePTIT · ${branch} @ ${head} · ${changes} mục thay đổi. Xem AGENTS.md.`);
  const directory = lstatSync('.ai', { throwIfNoEntry: false });
  if (directory && !directory.isDirectory()) throw new Error('Unsafe notes directory');
  const existing = lstatSync(note, { throwIfNoEntry: false });
  if (existing && !existing.isFile()) throw new Error('Unsafe note');

  if (init || existing) git('check-ignore', '--quiet', '--', note);
  if (init && !existing) {
    if (!directory) mkdirSync('.ai');
    writeFileSync(note, `# Bàn giao MoviePTIT

- Nhánh \`${branch}\` · HEAD \`${head}\` · ${new Date().toISOString()}
- Trạng thái đang làm
- Mục tiêu và tiêu chí hoàn thành
- Phạm vi và file liên quan
- Quyết định và lý do
- Đã làm và phát hiện
- Kiểm tra, kết quả và phần chưa xác minh
- Việc tiếp theo và trở ngại
`, { flag: 'wx', mode: 0o600 });
  }
  if (existing || init) {
    console.log(`Ghi chú ${note} có sẵn. Khi tiếp tục cùng việc, đối chiếu với yêu cầu mới, HEAD và diff. Ghi chú không cấp quyền.`);
  } else {
    console.log('Chưa có ghi chú cho nhánh này. Khi cần bàn giao, xem docs/07-development/codex-context.md.');
  }
}

const init = process.argv[2] === '--init';
try {
  context(init);
} catch {
  // A missing Git binary, unsafe path or unavailable checkout must not block a chat.
  console.error('Không thể xác định ngữ cảnh cục bộ. Xem AGENTS.md và kiểm tra Git.');
  if (init) process.exitCode = 1;
}
