// Kiểm tra vùng đánh dấu [S2-Txx] trong mã Sprint 2. Cách dùng (cần Node.js): node tools/check_regions.js [thư mục gốc sprint2_code] (bỏ trống = thư mục cha của tools)
// (1) mọi ">>>" có "<<<" khớp (cùng bộ mã task), (2) không vùng S2 nào nằm trong vùng khác (S1 hay S2), (3) mỗi task S2-T01..T46
// trừ các task chỉ của con người (T09, T21, T29, T34, T41, T43-T46) có ít nhất một vùng.
// >>> [S2-T42] bắt đầu: script kiểm tra vùng đánh dấu (chép từ thư mục tạm vào repo theo F7 của lần rà soát Opus)
const fs = require('fs');
const path = require('path');

const root =process.argv[2] || path.resolve(__dirname, '..');
const SKIP_DIRS = new Set(['target', '.git', 'node_modules', '.idea', '.mvn']);
const EXT = new Set(['.java', '.sql', '.md', '.xml', '.properties', '.example', '.txt', '.yml', '.yaml', '.html', '.css', '.sh', '.cmd']);
const HUMAN_ONLY = new Set([9, 21, 29, 34, 41, 43, 44, 45, 46]);

function walk(dir, out) {
  for (const name of fs.readdirSync(dir, { withFileTypes: true })) {
    if (name.isDirectory()) {
      if (!SKIP_DIRS.has(name.name)) walk(path.join(dir, name.name), out);
    } else if (EXT.has(path.extname(name.name)) || name.name.endsWith('.properties.example')) {
      out.push(path.join(dir, name.name));
    }
  }
  return out;
}

const MARK = /^(?:\/\/|--|<!--|#|\/\*|\*)\s*(>>>|<<<)\s*((?:\[S[12]-T\d+\])+)/;
const files = walk(root, []);
const problems = [];
const info = { filesScanned: files.length, s2Regions: 0, s1Regions: 0, inlineIgnored: 0 };
const regionsPerTask = new Map(); // số T -> [{file,line}]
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
      if (/(>>>|<<<)\s*\[S[12]-T\d+\]/.test(line)) info.inlineIgnored++;
      return;
    }
    const kind = m[1];
    const tags = [...m[2].matchAll(/\[(S[12])-T(\d+)\]/g)].map(x => ({ sprint: x[1], num: +x[2], text: x[0] }));
    const hasS2 = tags.some(t => t.sprint === 'S2');
    const hasS1 = tags.some(t => t.sprint === 'S1');
    const key = tags.map(t => t.text).sort().join('');
    if (hasS1 && hasS2) problems.push(`${rel}:${lineNo} vùng trộn S1 và S2: ${m[2]}`);
    if (kind === '>>>') {
      if (hasS2 && stack.length > 0) {
        const top = stack[stack.length - 1];
        problems.push(`${rel}:${lineNo} vùng ${m[2]} (S2) nằm TRONG vùng ${top.raw} mở ở dòng ${top.line}`);
      }
      if (hasS1 && stack.length > 0 && stack.some(s => s.hasS2)) {
        problems.push(`${rel}:${lineNo} vùng ${m[2]} (S1) nằm trong vùng S2`);
      }
      stack.push({ key, raw: m[2], line: lineNo, hasS2 });
      if (hasS2) {
        info.s2Regions++;
        for (const t of tags.filter(x => x.sprint === 'S2')) {
          if (!regionsPerTask.has(t.num)) regionsPerTask.set(t.num, []);
          regionsPerTask.get(t.num).push(`${rel}:${lineNo}`);
          if (!filesPerTask.has(t.num)) filesPerTask.set(t.num, new Set());
          filesPerTask.get(t.num).add(rel);
        }
      } else info.s1Regions++;
    } else {
      const top = stack.pop();
      if (!top) problems.push(`${rel}:${lineNo} "<<<" ${m[2]} không có ">>>" mở trước`);
      else if (top.key !== key) problems.push(`${rel}:${lineNo} "<<<" ${m[2]} không khớp ">>>" ${top.raw} ở dòng ${top.line}`);
    }
  });
  for (const open of stack) problems.push(`${rel}:${open.line} ">>>" ${open.raw} không có "<<<" kết thúc`);
}

const missing = [];
for (let n = 1; n <= 46; n++) {
  if (HUMAN_ONLY.has(n)) continue;
  if (!regionsPerTask.has(n)) missing.push('S2-T' + String(n).padStart(2, '0'));
}

console.log(`Đã quét ${info.filesScanned} file; vùng S2: ${info.s2Regions}, vùng S1: ${info.s1Regions}; dòng chứa mã vùng nhưng không bắt đầu bằng chú thích (bỏ qua): ${info.inlineIgnored}`);
console.log(`(1)+(2) Vi phạm khớp cặp / lồng vùng: ${problems.length}`);
problems.forEach(p => console.log('  - ' + p));
console.log(`(3) Task cần có vùng nhưng chưa có: ${missing.length === 0 ? 'không' : missing.join(', ')}`);
console.log('Số vùng mỗi task S2 (có vùng):');
const rows = [];
for (let n = 1; n <= 46; n++) {
  const id = 'S2-T' + String(n).padStart(2, '0');
  const count = regionsPerTask.has(n) ? regionsPerTask.get(n).length : 0;
  const nfiles = filesPerTask.has(n) ? filesPerTask.get(n).size : 0;
  rows.push(`${id}: ${count} vùng / ${nfiles} file${HUMAN_ONLY.has(n) ? ' (việc của con người)' : ''}`);
}
console.log(rows.join('\n'));
process.exitCode = problems.length === 0 && missing.length === 0 ? 0 : 1;
// <<< [S2-T42] kết thúc
