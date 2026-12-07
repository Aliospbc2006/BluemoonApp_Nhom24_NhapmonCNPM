// Sinh lại file Database/92_du_lieu_lon.sql (dữ liệu trình diễn LỚN, Sprint 3, US-39). Cần Node.js. Cách dùng (trong thư mục sprint3_code):
//   node tools/gen_large_demo.js            ghi đè Database/92_du_lieu_lon.sql
//   node tools/gen_large_demo.js --stdout   in ra màn hình, không ghi file
// Kết quả TẤT ĐỊNH: không dùng số ngẫu nhiên hay ngày giờ hiện tại, chạy hai lần cho hai file giống hệt nhau. File .sql đã sinh mới là thứ được commit và nạp
// (SchemaLoader.loadLargeDemoData); chương trình này chỉ để sinh lại khi cần đổi quy mô. Mọi tên, số điện thoại, số giấy tờ trong dữ liệu đều là bịa đặt.
// >>> [S3-T29] bắt đầu: chương trình sinh dữ liệu trình diễn lớn (500 hộ, 2.000 nhân khẩu, khoản phải thu và thanh toán)
const fs = require('fs');
const path = require('path');

const HOUSEHOLDS = 500;
const pad = (n, width) => String(n).padStart(width, '0');
const money = (n) => n.toFixed(2);
const sql = (text) => text.replace(/'/g, "''");

// ---- Hộ gia đình: 5 tòa x 20 tầng x 5 căn; số căn hộ dạng T1-0101 (tòa 1, tầng 01, căn 01), không bao giờ trùng nhau ----
const UNIT_AREA = [45.5, 58.0, 72.25, 88.5, 105.75];
function apartmentOf(i) {
  const block = Math.floor(i / 100) + 1;
  const within = i % 100;
  const floor = Math.floor(within / 5) + 1;
  const unit = (within % 5) + 1;
  return { number: `T${block}-${pad(floor, 2)}${pad(unit, 2)}`, area: UNIT_AREA[unit - 1] + (floor % 4) * 2.5 };
}

// ---- Tên tự đặt: họ phổ biến ghép với tên bịa (không ai thật mang cả họ tên này theo chủ ý) ----
const LAST = ['Nguyễn', 'Trần', 'Lê', 'Phạm', 'Hoàng', 'Huỳnh', 'Phan', 'Vũ', 'Đặng', 'Bùi', 'Đỗ', 'Hồ', 'Ngô', 'Dương', 'Lý'];
const MALE_MID = ['Văn', 'Minh', 'Quốc', 'Hữu', 'Đức', 'Thanh'];
const FEMALE_MID = ['Thị', 'Ngọc', 'Thu', 'Mai', 'Kim', 'Bích'];
const GIVEN = ['Mẫu', 'Thử', 'Giả', 'Phỏng', 'Nghiệm', 'Kiểm', 'Tạm', 'Ảo', 'Bịa', 'Dựng', 'Cấu', 'Trống', 'Đệm', 'Lạ', 'Hư',
  'Mô', 'Vẽ', 'Chế', 'Nháp', 'Diễn', 'Tập', 'Lược', 'Mượn', 'Sao', 'Rỗng', 'Khuyết', 'Ngẫu', 'Tưởng', 'Hình', 'Bóng',
  'Giống', 'Thay', 'Phụ', 'Dự', 'Lập', 'Bản', 'Kiểu', 'Mầm', 'Gốc', 'Thế'];

function person(householdIdx, k, gender, surname) {
  const mid = gender === 'MALE' ? MALE_MID : FEMALE_MID;
  const given = GIVEN[(householdIdx * 11 + k * 7) % GIVEN.length];
  return `${surname} ${mid[(householdIdx + k * 3) % mid.length]} ${given}`;
}

const SIZES = [2, 3, 4, 5, 6]; // trung bình 4 nhân khẩu một hộ: 500 hộ thành đúng 2.000 nhân khẩu
function residentsOf(i) {
  const surname = LAST[(i * 7) % LAST.length];
  const spouseSurname = LAST[(i * 7 + 4) % LAST.length];
  const headGender = i % 3 === 0 ? 'FEMALE' : 'MALE';
  const spouseGender = headGender === 'MALE' ? 'FEMALE' : 'MALE';
  const headYear = 1960 + (i % 36);
  const list = [];
  const size = SIZES[i % SIZES.length];
  for (let k = 0; k < size; k++) {
    let gender, relation, year, name, idNumber = null;
    if (k === 0) {
      gender = headGender; relation = 'Chủ hộ'; year = headYear; name = person(i, k, gender, surname);
      idNumber = '0991' + pad(i + 1, 8);
    } else if (k === 1) {
      gender = spouseGender; relation = headGender === 'MALE' ? 'Vợ' : 'Chồng'; year = headYear + (i % 5) - 2; name = person(i, k, gender, spouseSurname);
      if (i % 2 === 0) idNumber = '0992' + pad(i + 1, 8);
    } else if (k === 4 && size >= 5 && i % 2 === 1) {
      gender = 'FEMALE'; relation = 'Mẹ'; year = headYear - 26; name = person(i, k, gender, surname);
      idNumber = '0993' + pad(i + 1, 8);
    } else {
      gender = (i + k) % 2 === 0 ? 'MALE' : 'FEMALE'; relation = 'Con'; year = Math.min(headYear + 22 + k * 3, 2024); name = person(i, k, gender, surname);
      if (year <= 2008 && (i + k) % 3 === 0) idNumber = '0994' + pad(i * 10 + k + 1, 8);
    }
    const month = ((i * 5 + k * 3) % 12) + 1;
    const day = ((i * 3 + k * 7) % 28) + 1;
    list.push({ name, dob: `${year}-${pad(month, 2)}-${pad(day, 2)}`, gender, relation, idNumber });
  }
  return list;
}

// ---- Khoản thu: 4 khoản bắt buộc (3 kỳ phí vệ sinh theo m2, 1 phí an ninh cố định) và 2 đợt tự nguyện ----
const MANDATORY = [
  { name: 'Phí vệ sinh', period: '09/2026', basis: 'PER_M2', price: 3000, due: '2026-09-30', first: '2026-09-', span: 20, startDay: 5, second: 2 },
  { name: 'Phí vệ sinh', period: '10/2026', basis: 'PER_M2', price: 3000, due: '2026-10-31', first: '2026-10-', span: 25, startDay: 3, second: 2 },
  { name: 'Phí vệ sinh', period: '11/2026', basis: 'PER_M2', price: 3200, oldPrice: 3000, due: '2026-11-30', first: '2026-11-', span: 1, startDay: 1, second: 1 },
  { name: 'Phí an ninh', period: '11/2026', basis: 'FIXED', price: 85000, due: '2026-11-30', first: '2026-11-', span: 1, startDay: 1, second: 1 },
];
const VOLUNTARY = [
  { name: 'Quỹ khuyến học', period: 'Đợt Trung thu 2026', due: '2026-09-20', every: 4, offset: 1, amounts: [20000, 50000, 100000], day: 12, month: '2026-09-' },
  { name: 'Quỹ khuyến học', period: 'Đợt Tết 2027', due: '2027-01-20', every: 5, offset: 2, amounts: [50000, 100000, 200000, 500000], day: 8, month: '2026-10-' },
];
const METHODS = ['CASH', 'BANK_TRANSFER', 'CASH', 'OTHER', 'BANK_TRANSFER'];
const keyOf = (text) => text.toLowerCase();
const floorK = (n) => Math.floor(n / 1000) * 1000;

const households = Array.from({ length: HOUSEHOLDS }, (_, i) => {
  const a = apartmentOf(i);
  const members = residentsOf(i);
  return { idx: i, apartment: a.number, area: a.area, members, owner: members[0].name, contact: '0910' + pad(i + 1, 6) };
});

const out = [];
const stats = { households: 0, residents: 0, receivables: 0, paymentsActive: 0, paymentsCancelled: 0, totalDue: 0, totalPaidActive: 0, byScenario: Array(10).fill(0) };
const payLines = [];
const header = [];

// Một thanh toán cho khoản bắt buộc: tìm khoản phải thu theo số căn hộ + khoản thu + kỳ.
function mandatoryPayment(h, fee, amount, paidOn, method, status) {
  payLines.push(`INSERT INTO payments (household_id, fee_id, receivable_id, period_label, amount, paid_on, payment_method, payment_status, recorded_by)`
    + ` SELECT r.household_id, r.fee_id, r.id, r.period_label, ${money(amount)}, '${paidOn}', '${method}', '${status}', 'demo'`
    + ` FROM receivables r JOIN households h ON h.id = r.household_id JOIN fees f ON f.id = r.fee_id`
    + ` WHERE h.apartment_number = '${h.apartment}' AND f.name_key = '${keyOf(fee.name)}' AND f.period_key = '${keyOf(fee.period)}';`);
  if (status === 'ACTIVE') { stats.paymentsActive++; stats.totalPaidActive += amount; } else { stats.paymentsCancelled++; }
}

function voluntaryPayment(h, fee, amount, paidOn, method, status) {
  payLines.push(`INSERT INTO payments (household_id, fee_id, receivable_id, period_label, amount, paid_on, payment_method, payment_status, recorded_by)`
    + ` SELECT h.id, f.id, NULL, f.period_label, ${money(amount)}, '${paidOn}', '${method}', '${status}', 'demo'`
    + ` FROM households h CROSS JOIN fees f`
    + ` WHERE h.apartment_number = '${h.apartment}' AND f.name_key = '${keyOf(fee.name)}' AND f.period_key = '${keyOf(fee.period)}';`);
  if (status === 'ACTIVE') { stats.paymentsActive++; stats.totalPaidActive += amount; } else { stats.paymentsCancelled++; }
}

// 10 kịch bản thanh toán cho mỗi khoản phải thu (chọn theo (7 x số thứ tự hộ + 3 x số thứ tự khoản thu) mod 10, nên đủ các kịch bản và phân bố đều).
function scenarioPayments(h, j, fee, due) {
  const s = (h.idx * 7 + j * 3) % 10;
  stats.byScenario[s]++;
  const day1 = fee.first + pad(fee.startDay + (h.idx % fee.span), 2);
  const day2 = fee.first + pad(fee.startDay + (h.idx % fee.span) + fee.second, 2);
  const m = METHODS[(h.idx + j) % METHODS.length];
  const m2 = METHODS[(h.idx + j + 1) % METHODS.length];
  switch (s) {
    case 0: case 1: case 2: mandatoryPayment(h, fee, due, day1, m, 'ACTIVE'); break;
    case 3: mandatoryPayment(h, fee, floorK(due / 2), day1, m, 'CANCELLED'); mandatoryPayment(h, fee, due, day2, m2, 'ACTIVE'); break;
    case 4: case 5: mandatoryPayment(h, fee, floorK(due * 0.4), day1, m, 'ACTIVE'); break;
    case 6: { const first = floorK(due * 0.5); mandatoryPayment(h, fee, first, day1, m, 'ACTIVE'); mandatoryPayment(h, fee, due - first, day2, m2, 'ACTIVE'); break; }
    case 7: mandatoryPayment(h, fee, floorK(due * 0.5), day1, m, 'ACTIVE'); mandatoryPayment(h, fee, floorK(due * 0.2), day2, m2, 'ACTIVE'); break;
    case 8: mandatoryPayment(h, fee, due, day1, m, 'CANCELLED'); break;
    default: break; // 9: chưa đóng
  }
}

function dueOf(h, fee) {
  return fee.basis === 'FIXED' ? fee.price : Math.round(h.area * fee.price);
}

// ---------------------------------------------------------------- ghi file
out.push('-- >>> [S3-T29] bắt đầu: dữ liệu giả LỚN để trình diễn và đo hiệu năng (500 hộ, 2.000 nhân khẩu, khoản phải thu, thanh toán)');
out.push('-- [S3-T29] DỮ LIỆU GIẢ LỚN (US-39). FILE NÀY DO CHƯƠNG TRÌNH SINH RA, ĐỪNG SỬA TAY: sửa tools/gen_large_demo.js rồi chạy "node tools/gen_large_demo.js".');
out.push('-- Mọi tên, số điện thoại, số giấy tờ và số tiền trong file này đều là bịa đặt, không phải dữ liệu thật. Nạp bằng SchemaLoader.loadLargeDemoData (cờ --demo-large của ứng dụng).');
out.push('-- Số căn hộ có dạng T1-0101 ... T5-2005 (5 tòa x 20 tầng x 5 căn): không trùng nhau và không trùng số căn hộ A-101... của 90_du_lieu_gia.sql, nên nạp được cả trên CSDL trống lẫn sau dữ liệu giả nhỏ.');
out.push('-- Bộ dữ liệu này tự có khoản thu của mình (Phí vệ sinh, Phí an ninh, Quỹ khuyến học) nên không phụ thuộc 91_du_lieu_gia_s2.sql. Chỉ dùng INSERT thuần (cú pháp chung MySQL 8 và H2).');
out.push('-- HEADER_SUMMARY');
out.push('');
out.push('-- Khoản thu: 4 khoản bắt buộc (Phí vệ sinh 09/2026, 10/2026, 11/2026 theo m2, Phí an ninh 11/2026 cố định) và 2 đợt tự nguyện (Quỹ khuyến học).');
for (const fee of MANDATORY) {
  out.push(`INSERT INTO fees (fee_name, name_key, fee_type, period_label, period_key, calc_basis, unit_price, due_date, fee_status, created_by) VALUES ('${sql(fee.name)}', '${sql(keyOf(fee.name))}', 'MANDATORY', '${fee.period}', '${fee.period}', '${fee.basis}', ${money(fee.price)}, '${fee.due}', 'ACTIVE', 'demo');`);
}
for (const fee of VOLUNTARY) {
  out.push(`INSERT INTO fees (fee_name, name_key, fee_type, period_label, period_key, calc_basis, unit_price, due_date, fee_status, created_by) VALUES ('${sql(fee.name)}', '${sql(keyOf(fee.name))}', 'VOLUNTARY', '${sql(fee.period)}', '${sql(keyOf(fee.period))}', NULL, NULL, '${fee.due}', 'ACTIVE', 'demo');`);
}
out.push('');
out.push('-- Phiên bản đơn giá (Phí vệ sinh 11/2026 đã đổi từ 3.000 lên 3.200 đ/m2, đơn giá cũ vẫn được giữ lại).');
for (const fee of MANDATORY) {
  const versions = fee.oldPrice ? [[fee.oldPrice, '2026-09-01 08:00:00'], [fee.price, '2026-11-01 08:00:00']] : [[fee.price, '2026-08-01 08:00:00']];
  for (const [price, from] of versions) {
    out.push(`INSERT INTO fee_price_versions (fee_id, unit_price, effective_from, created_by) SELECT id, ${money(price)}, '${from}', 'demo' FROM fees WHERE name_key = '${sql(keyOf(fee.name))}' AND period_key = '${fee.period}';`);
  }
}
out.push('');
out.push('-- Hộ gia đình: 500 hộ, nạp mỗi lần 50 hộ một câu lệnh.');
for (let start = 0; start < HOUSEHOLDS; start += 50) {
  const chunk = households.slice(start, start + 50);
  out.push('INSERT INTO households (apartment_number, owner_name, area_m2, contact) VALUES');
  chunk.forEach((h, n) => {
    out.push(`    ('${h.apartment}', '${sql(h.owner)}', ${money(h.area)}, '${h.contact}')${n === chunk.length - 1 ? ';' : ','}`);
  });
  stats.households += chunk.length;
}
out.push('');
out.push('-- Nhân khẩu: 2 đến 6 người mỗi hộ (trung bình 4), người đầu tiên là chủ hộ, chỉ một số người lớn có số giấy tờ giả (12 chữ số).');
for (const h of households) {
  for (const r of h.members) {
    out.push(`INSERT INTO residents (household_id, full_name, date_of_birth, gender, relation_to_owner, id_number) SELECT id, '${sql(r.name)}', '${r.dob}', '${r.gender}', '${sql(r.relation)}', ${r.idNumber ? `'${r.idNumber}'` : 'NULL'} FROM households WHERE apartment_number = '${h.apartment}';`);
    stats.residents++;
  }
}
out.push('');
out.push('-- Khoản phải thu: mỗi khoản thu bắt buộc sinh cho cả 500 hộ (đúng như ReceivableService.generate: chụp diện tích và đơn giá vào từng dòng).');
for (const fee of MANDATORY) {
  const perM2 = fee.basis === 'PER_M2';
  out.push(`INSERT INTO receivables (household_id, fee_id, period_label, period_key, calc_basis, area_m2, unit_price, rounding_rule, amount_due, created_by) SELECT h.id, f.id, f.period_label, f.period_key, '${fee.basis}', ${perM2 ? 'h.area_m2' : 'NULL'}, ${money(fee.price)}, 'VND_HALF_UP', ${perM2 ? `ROUND(h.area_m2 * ${money(fee.price)}, 0)` : money(fee.price)}, 'demo' FROM households h CROSS JOIN fees f WHERE h.apartment_number LIKE 'T_-____' AND f.name_key = '${sql(keyOf(fee.name))}' AND f.period_key = '${fee.period}';`);
}
out.push('');
let totalReceivableCount = 0;
MANDATORY.forEach((fee, j) => {
  for (const h of households) {
    const due = dueOf(h, fee);
    totalReceivableCount++;
    stats.totalDue += due;
    scenarioPayments(h, j, fee, due);
  }
});
stats.receivables = totalReceivableCount;
out.push('-- Thanh toán khoản bắt buộc: đủ các kịch bản (đã đóng đủ một lần hoặc hai lần, đóng một phần, chưa đóng, thanh toán đã hủy). Thanh toán ĐÃ HỦY có dòng lịch sử hủy ở cuối file.');
out.push(...payLines);
payLines.length = 0;
out.push('');
out.push('-- Thanh toán khoản tự nguyện (không có khoản phải thu): một phần tư số hộ đóng góp đợt Trung thu, một phần năm đóng góp đợt Tết, kèm vài thanh toán đã hủy.');
VOLUNTARY.forEach((fee) => {
  for (const h of households) {
    if (h.idx % fee.every === fee.offset) {
      const amount = fee.amounts[h.idx % fee.amounts.length];
      voluntaryPayment(h, fee, amount, fee.month + pad(fee.day + (h.idx % 10), 2), METHODS[h.idx % METHODS.length], 'ACTIVE');
      if (h.idx % 50 === fee.offset) {
        voluntaryPayment(h, fee, 100000, fee.month + pad(fee.day + (h.idx % 10), 2), 'CASH', 'CANCELLED');
      }
    }
  }
});
out.push(...payLines);
out.push('');
out.push('-- Lịch sử hủy cho mọi thanh toán đã hủy của bộ dữ liệu này (giá trị cũ giữ lại, có lý do), giống PaymentService.cancel.');
out.push("INSERT INTO payment_revisions (payment_id, revision_type, reason, old_amount, old_paid_on, old_method, changed_by) SELECT p.id, 'CANCEL', 'Dữ liệu giả: ghi nhầm số tiền', p.amount, p.paid_on, p.payment_method, 'demo' FROM payments p JOIN households h ON h.id = p.household_id WHERE p.payment_status = 'CANCELLED' AND h.apartment_number LIKE 'T_-____';");
out.push('-- <<< [S3-T29] kết thúc');

const summary = `-- Tổng cộng: ${stats.households} hộ, ${stats.residents} nhân khẩu, ${stats.receivables} khoản phải thu (tổng phải đóng ${stats.totalDue} đ), `
  + `${stats.paymentsActive} thanh toán còn hiệu lực (tổng ${stats.totalPaidActive} đ) và ${stats.paymentsCancelled} thanh toán đã hủy.`;
const text = out.join('\n').replace('-- HEADER_SUMMARY', summary) + '\n';

if (process.argv.includes('--stdout')) {
  process.stdout.write(text);
} else {
  const target = path.resolve(__dirname, '..', 'Database', '92_du_lieu_lon.sql');
  fs.writeFileSync(target, text, 'utf8');
  console.log(`Đã ghi ${target}`);
  console.log(summary);
  console.log('Số khoản phải thu theo kịch bản 0..9: ' + stats.byScenario.join(', '));
}
// <<< [S3-T29] kết thúc
