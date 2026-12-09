// Kiểm tra vùng đánh dấu [S3-Txx] trong mã Sprint 3. Cách dùng (cần Node.js): node tools/check_regions_s3.js [thư mục gốc sprint3_code] (bỏ trống = thư mục cha của tools)
// >>> [S3-T44] bắt đầu: script kiểm tra vùng đánh dấu của Sprint 3 (mở rộng từ check_regions.js của Sprint 2, nhận cả thẻ S1, S2 và S3)
// (1) mọi ">>>" có "<<<" khớp (cùng bộ mã task), (2) không vùng S3 nào nằm trong vùng khác (S1, S2 hay S3) và vùng S1/S2 không nằm trong vùng S3,
// (3) mỗi task S3-T01..T49 trừ các task chỉ của con người (T34, T46 đến T49) có ít nhất một vùng.
const fs = require('fs');
const path = require('path');

const root = process.argv[2] || path.resolve(__dirname, '..');
const SKIP_DIRS = new Set(['target', '.git', 'node_modules', '.idea', '.mvn']);
const EXT = new Set(['.java', '.sql', '.md', '.xml', '.properties', '.example', '.txt', '.yml', '.yaml', '.html', '.css', '.sh', '.cmd', '.js']);
const HUMAN_ONLY = new Set([34, 46, 47, 48, 49]);
const TASK_COUNT = 49;

function walk(dir, out) {
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    if (entry.isDirectory()) {
      if (!SKIP_DIRS.has(entry.name)) walk(path.join(dir, entry.name), out);
    } else if (EXT.has(path.extname(entry.name)) || entry.name.endsWith('.properties.example')) {
      out.push(path.join(dir, entry.name));
    }
  }
  return out;
}

const MARK = /^(?:\/\/|--|<!--|#|\/\*|\*)\s*(>>>|<<<)\s*((?:\[S[123]-T\d+\])+)/;
const files = walk(root, []);
const problems = [];
const info = { filesScanned: files.length, s3Regions: 0, otherRegions: 0, inlineIgnored: 0 };
const regionsPerTask = new Map();
const filesPerTask = new Map();

for (const file of files) {
  const rel = path.relative(root, file).split(path.sep).join('/');
  const lines = fs.readFileSync(file, 'utf8').split(/\r?\n/);
  const stack = [];
  lines.forEach((raw, idx) => {
    const lineNo = idx + 1;
    const line = raw.trim();
    const m = line.match(MARK);
    if (!m) {
      if (/(>>>|<<<)\s*\[S[123]-T\d+\]/.test(line)) info.inlineIgnored++;
      return;
    }
    const kind = m[1];
    const tags = [...m[2].matchAll(/\[(S[123])-T(\d+)\]/g)].map(x => ({ sprint: x[1], num: +x[2], text: x[0] }));
    const hasS3 = tags.some(t => t.sprint === 'S3');
    const key = tags.map(t => t.text).sort().join('');
    if (hasS3 && tags.some(t => t.sprint !== 'S3')) problems.push(`${rel}:${lineNo} vùng trộn S3 với sprint khác: ${m[2]}`);
    if (kind === '>>>') {
      if (stack.length > 0) {
        const top = stack[stack.length - 1];
        if (hasS3 || top.hasS3) problems.push(`${rel}:${lineNo} vùng ${m[2]} nằm TRONG vùng ${top.raw} mở ở dòng ${top.line} (phải tách vùng cũ)`);
      }
      stack.push({ key, raw: m[2], line: lineNo, hasS3 });
      if (hasS3) {
        info.s3Regions++;
        for (const t of tags) {
          if (!regionsPerTask.has(t.num)) regionsPerTask.set(t.num, []);
          regionsPerTask.get(t.num).push(`${rel}:${lineNo}`);
          if (!filesPerTask.has(t.num)) filesPerTask.set(t.num, new Set());
          filesPerTask.get(t.num).add(rel);
        }
      } else info.otherRegions++;
    } else {
      const top = stack.pop();
      if (!top) problems.push(`${rel}:${lineNo} "<<<" ${m[2]} không có ">>>" mở trước`);
      else if (top.key !== key) problems.push(`${rel}:${lineNo} "<<<" ${m[2]} không khớp ">>>" ${top.raw} ở dòng ${top.line}`);
    }
  });
  for (const open of stack) problems.push(`${rel}:${open.line} ">>>" ${open.raw} không có "<<<" kết thúc`);
}

const missing = [];
for (let n = 1; n <= TASK_COUNT; n++) {
  if (HUMAN_ONLY.has(n)) continue;
  if (!regionsPerTask.has(n)) missing.push('S3-T' + String(n).padStart(2, '0'));
}

console.log(`Đã quét ${info.filesScanned} file; vùng S3: ${info.s3Regions}, vùng S1/S2: ${info.otherRegions}; dòng chứa mã vùng nhưng không bắt đầu bằng chú thích (bỏ qua): ${info.inlineIgnored}`);
console.log(`(1)+(2) Vi phạm khớp cặp / lồng vùng: ${problems.length}`);
problems.forEach(p => console.log('  - ' + p));
console.log(`(3) Task cần có vùng nhưng chưa có: ${missing.length === 0 ? 'không' : missing.join(', ')}`);
console.log('Số vùng mỗi task S3 (có vùng):');
const rows = [];
for (let n = 1; n <= TASK_COUNT; n++) {
  const id = 'S3-T' + String(n).padStart(2, '0');
  const count = regionsPerTask.has(n) ? regionsPerTask.get(n).length : 0;
  const nfiles = filesPerTask.has(n) ? filesPerTask.get(n).size : 0;
  rows.push(`${id}: ${count} vùng / ${nfiles} file${HUMAN_ONLY.has(n) ? ' (việc của con người)' : ''}`);
}
console.log(rows.join('\n'));
process.exitCode = problems.length === 0 ? 0 : 1;
// <<< [S3-T44] kết thúc
