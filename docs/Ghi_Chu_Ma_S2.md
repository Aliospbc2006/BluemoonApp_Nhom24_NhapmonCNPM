# Ghi chú mã Sprint 2

> File chung của mọi khối việc Sprint 2. **Mỗi khối nối thêm phần của mình, không xóa phần của khối trước.** Mỗi khối có: bảng task → file, API công khai khối sau cần dùng,
> các mục "Sửa trong vùng S1" (gộp vào bảng chung ở mục 2), và điều chưa làm được.
>
> Môi trường kiểm thử: **H2 chế độ MySQL (`TestApp`), chưa chạy trên MySQL 8 thật** (máy không có MySQL). SQL đã viết theo cú pháp chung của hai bên nhưng chưa được kiểm chứng trên MySQL.
>
> Quy ước đánh dấu: `[S2-Txx]`, không lồng vùng. Khi phải thêm mã vào giữa một vùng S1, **tách** vùng S1 bằng cặp `<<<` / `>>>` rồi đặt vùng S2 ở giữa, và ghi vào bảng ở mục 2.

<!-- >>> [S2-T01][S2-T02][S2-T03][S2-T05][S2-T06][S2-T07] bắt đầu: phần ghi chú mã của khối A (khoản thu, phiên bản đơn giá) -->
## 1. Khối A – Khoản thu (S2-T01 đến S2-T08): task → file

| Task | Việc | File tạo / sửa |
|---|---|---|
| S2-T01 | Bảng khoản thu + model + DAO | `Database/06_khoan_thu.sql`; `Backend/.../model/Fee.java`, `FeeType.java`, `FeeStatus.java`, `FeeCalcBasis.java`; `Backend/.../dao/FeeDao.java`; `Database/91_du_lieu_gia_s2.sql` (dữ liệu giả); `SchemaLoader` (danh sách script S2, nạp 91); `AppContext` (lắp `FeeService`) |
| S2-T02 | Form tạo khoản thu (UI) | `Frontend/.../ui/FeeFormDialog.java` (trường đổi theo loại), `FeePanel.java` (màn hình Khoản thu, nút Thêm), `MainFrame` (thay chỗ giữ chỗ "Khoản thu"); `Backend/.../service/Money.java` (định dạng VND) |
| S2-T03 | Kiểm tra theo loại, chặn trùng | `Backend/.../service/FeeService.java` (`create`), `FeeForm.java`, `Money.java` (đọc số tiền) |
| S2-T04 | Test AC-US16-01..04 | `Backend/src/test/.../service/FeeCreateTest.java`, `FeeTestData.java` |
| S2-T05 | Phiên bản đơn giá | `Database/07_phien_ban_don_gia.sql`; `model/FeePriceVersion.java`; `dao/FeePriceVersionDao.java`; `FeeService` (`currentUnitPrice`, `unitPriceAt`, `priceHistory`); test `FeePriceVersionTest.java` |
| S2-T06 | Form sửa + thao tác vô hiệu hóa | `Frontend/.../ui/FeeEditDialog.java`; `FeePanel.java` (nút Sửa, Ngừng áp dụng, Áp dụng lại, Xóa) |
| S2-T07 | Đổi giá / hạn nộp, dừng khoản thu, chặn xóa khoản đã sử dụng | `FeeService` (`update`, `deactivate`, `reactivate`, `delete`, `requireActive`), `FeeUpdateForm.java`, `FeeUsageGate.java` |
| S2-T08 | Test AC-US17-01..03 | `Backend/src/test/.../service/FeeEditTest.java` |
| (tài liệu) | Ma trận quyền, lưu ý cho PO, bản ghi kiểm thử | `docs/Ma_Tran_Vai_Tro_S2.md`, `docs/Luu_Y_Cho_PO_S2.md`, `docs/Ket_Qua_Kiem_Thu_S2.md` (file chung, khối sau nối thêm phần của mình), file này |

Số script SQL đã dùng tại thời điểm khối A: `06`, `07`, `91`. [S2-T42 sửa] Hướng dẫn "thêm vào `SCHEMA_SCRIPTS_S2`" ở bản đầu của câu này là SAI từ khối B (xem cảnh báo thứ tự nạp ở mục 4): **mỗi khối sau có danh sách riêng** (`_B`, `_C`, `_D`, `_E`). Số script hiện hành: đã dùng `06` đến `11` và `91`, **số trống tiếp theo là `12`** (xem mục 11).

### API công khai khối sau cần dùng (khối B, C, D...)

Tất cả nằm trong `vn.bluemoon.*`. Truy cập qua `AppContext.fees` (kiểu `FeeService`).

| Lớp / hàm | Dùng để |
|---|---|
| `Fee` (record: `id, name, type, period, calcBasis, unitPrice, dueDate, status`, `isActive()`) | Một khoản thu. `unitPrice`/`calcBasis` là `null` với khoản tự nguyện. `unitPrice` là BigDecimal (scale 2) |
| `FeeType` (`MANDATORY`, `VOLUNTARY`), `FeeStatus` (`ACTIVE`, `INACTIVE`), `FeeCalcBasis` (`PER_M2`, `FIXED`) | Phân loại. `PER_M2` = diện tích × đơn giá (khối B); `FIXED` = số tiền cố định mỗi hộ |
| `FeeService.listSelectable()` | Danh sách khoản thu ĐANG ÁP DỤNG để đưa vào ô chọn khi sinh khoản phải thu / ghi nhận thanh toán (AC-US17-03). Cần `FEE_VIEW` |
| `FeeService.list(FeeType, FeeStatus)` | Toàn bộ khoản thu kể cả đã ngừng (null = không lọc), cho lịch sử và báo cáo |
| `FeeService.get(id)` | Một khoản thu, ném `NotFoundException` nếu không có |
| `FeeService.requireActive(Connection c, long feeId)` | **Gọi trong giao dịch của mình** trước khi sinh khoản phải thu / ghi thanh toán mới để chặn khoản đã ngừng ở tầng service. Ném `NotFoundException` hoặc `ValidationException` (khoá `fee`). KHÔNG kiểm tra quyền (service gọi tự `context.require`) |
| `FeeService.latestUnitPrice(Connection c, long feeId)` → `Optional<BigDecimal>` | [S2-T42, sửa sau rà soát F2] Đơn giá của lần lưu SAU CÙNG (= `fees.unit_price` đang hiển thị), không phụ thuộc đồng hồ máy; dùng trong giao dịch của khối B khi sinh khoản phải thu. **Khối B phải SAO CHÉP giá này (và diện tích) vào khoản phải thu**, không tra lại bảng giá về sau; đó là cách AC-US17-01 / AC-US20-02 được đảm bảo. Rỗng với khoản tự nguyện |
| `FeeService.currentUnitPrice(Connection c, long feeId)` → `Optional<BigDecimal>` | Đơn giá theo ĐỒNG HỒ máy đang chạy (phiên bản có hiệu lực tại giờ hiện tại), dùng để đối soát / hiển thị theo thời điểm. **Không dùng để sinh khoản phải thu** (bản đầu của hàng này khuyên dùng và làm lệch giá khi đồng hồ các máy lệch, F2) |
| `FeeService.unitPriceAt(Connection, feeId, LocalDateTime)` | Đối soát đơn giá tại một thời điểm trong quá khứ |
| `FeeService.priceHistory(feeId)` | Lịch sử đơn giá (`FeePriceVersion`) cho màn hình diễn giải |
| `FeePriceVersionDao`, `FeeDao` | DAO dùng JDBC với `Connection` truyền vào, nếu khối sau cần truy vấn trực tiếp trong giao dịch |
| `Money.format(BigDecimal)` → `"7.000 đ"`, `Money.formatNumber(BigDecimal)` → `"7.000"` | **Hàm định dạng VND chung** của giao diện / biên lai / báo cáo; đừng viết hàm định dạng khác |
| `Money.parsePositive(text, field, label, Errors)` (package-private trong `vn.bluemoon.service`) | Đọc số tiền người dùng nhập (ngăn nghìn `.`, thập phân `,`); dùng cho form thanh toán |
| `FeeUsageGate` | Cổng "khoản thu đã được sử dụng" — xem phần "Điểm nối" dưới đây |
| Quyền | `FEE_VIEW`, `FEE_EDIT`, `PRICE_EDIT` đã có; xem `Ma_Tran_Vai_Tro_S2.md` |

### Điểm nối cho khối sau (QUAN TRỌNG)

1. **Chặn xóa khoản thu đã được sử dụng (AC-US17-02).** [S2-T42 sửa: đoạn này lúc khối A viết nói danh sách cổng còn rỗng; nay ĐÃ NỐI.] Danh sách cổng `feeUsageGates` trong `AppContext` (vùng `[S2-T07]` trong hàm tạo, ngay trên dòng chú thích "ĐIỂM NỐI"; `FeeService` sao chép danh sách tại vùng lắp ráp phía dưới)
   hiện có HAI cổng, mỗi cổng ở vùng riêng ngay dưới dòng chú thích: `FeeUsageGate.byReference("receivables", "fee_id")` (khối B) và `FeeUsageGate.byReference("payments", "fee_id")` (khối C, vì đóng góp tự nguyện không có khoản phải thu).
   Đã có test trên bảng thật: `ReceivableGenerateTest.ac_US17_02_*`, `VoluntaryPaymentTest` (khoản tự nguyện đã đóng góp không xóa được) và `EndToEndSprint2Test`. `FeeEditTest` vẫn kiểm thử cơ chế cổng riêng lẻ bằng bảng giả lập `sim_receivables`.
   Bảng nào về sau tham chiếu `fees` thì phải thêm một cổng tương tự; nếu quên, khóa ngoại (`FOREIGN KEY ... REFERENCES fees (id)`) vẫn chặn xóa nhưng người dùng chỉ thấy thông báo lỗi kỹ thuật chung.
2. **Bảng tham chiếu `fees`**: khối B tạo bảng khoản phải thu với `fee_id BIGINT NOT NULL` + khóa ngoại tới `fees (id)` ở script `08`. [S2-T42 sửa] Script đó KHÔNG nằm trong `SCHEMA_SCRIPTS_S2` như bản đầu của đoạn này viết (làm vậy thì script có khóa ngoại tới bảng của khối sau sẽ chạy trước bảng được tham chiếu và việc tạo lược đồ lỗi): mỗi khối có danh sách riêng chạy theo thứ tự phụ thuộc (`SCHEMA_SCRIPTS_S2_B` cho `08`, `_C` cho `09`, `_D` cho `10`, `_E` cho `11`).
3. **Dữ liệu giả**: `91_du_lieu_gia_s2.sql` được nạp ngay sau `90_` trong `SchemaLoader.loadDemoData`. Khối sau thêm dòng INSERT của mình vào CUỐI file `91_` (vùng SQL riêng của task), tìm khoản thu bằng
   `WHERE name_key = ... AND period_key = ...` như file đã làm, không dùng `id` cố định. Test `FeePriceVersionTest.demo_data_s2_loads_fees_and_price_versions` đếm số khoản thu (5) và phiên bản đơn giá (5) sau `loadDemoData`: khi thêm dữ liệu giả vào khoản thu, hãy cập nhật test đó.
4. **`AppContext`**: thêm service mới thành **một vùng S2 riêng** ngay dưới vùng `[S2-T01][S2-T03][S2-T07]` ở phần khai báo trường và ngay dưới vùng `[S2-T01][S2-T03][S2-T05]` (lắp `FeeService`) ở phần hàm tạo, không lồng vào vùng của khối A.
5. **`MainFrame`**: menu "Khoản thu" đã là `FeePanel`. Màn hình khoản phải thu / thanh toán thêm bằng `addScreen(...)` trong vùng S2 riêng, đặt giữa hai nửa vùng `[S1-T48]` (xem mục 2).

## 2. Bảng "Sửa trong vùng S1" (toàn bộ Sprint 2 — các khối sau nối thêm dòng)

[Số dòng trong bảng này là lúc ghi; mã đã trôi dòng khi các khối sau thêm vào, hãy tìm theo tên vùng.] Mục đích: giúp người tách bước thấy mọi chỗ mã Sprint 2 phải chạm vào file có vùng S1. Mọi thay đổi dưới đây dùng cách **tách vùng S1 bằng cặp đánh dấu** (không lồng vùng S2 trong vùng S1); các dòng mã S1 vẫn còn nguyên trừ chỗ có ghi "bỏ".

| File | Dòng (sau khi sửa) | Vùng S1 bị ảnh hưởng | Thay đổi và lý do | Khối |
|---|---|---|---|---|
| `Backend/.../db/SchemaLoader.java` | 48-64 (`createSchema`) | `[S1-T03]` | Tách vùng S1-T03 giữa vòng lặp và dấu `}` để chèn vòng lặp chạy `SCHEMA_SCRIPTS_S2` (vùng S2 ở dòng 57-61). Cần vì `createSchema` là điểm duy nhất tạo bảng | A |
| `Backend/.../db/SchemaLoader.java` | 66-86 (`loadDemoData`) | `[S1-T26]` | Tách vùng S1-T26 sau `run(db, DEMO_SCRIPT)` để chèn `run(db, DEMO_SCRIPT_S2)` (dòng 81-83), nạp dữ liệu giả Sprint 2 cùng lệnh `--demo` | A |
| `Backend/.../db/SchemaLoader.java` | 30-41 | (không) | Hằng số `SCHEMA_SCRIPTS_S2`, `DEMO_SCRIPT_S2` thêm vào KHOẢNG GIỮA hai vùng S1, không sửa dòng S1 nào | A |
| `Backend/.../app/AppContext.java` | 50-54 (trường) | `[S1-T02]` | Tách vùng S1-T02 sau trường `periods` để khai báo `public final FeeService fees` | A |
| `Backend/.../app/AppContext.java` | 75-87 (hàm tạo) | `[S1-T02]` | Tách vùng S1-T02 sau dòng gán `this.periods` để khai báo `feeUsageGates` (vùng S2-T07, dòng 76-78) và lắp `FeeService` (vùng dòng 82-84) | A |
| `Backend/.../app/AppContext.java` | dòng `import` | (ngoài vùng) | Thêm import `ArrayList`, `List`, `FeeDao`, `FeePriceVersionDao`, `FeeService`, `FeeUsageGate` (import nằm ngoài mọi vùng) | A |
| `Frontend/.../ui/MainFrame.java` | 45-68 | `[S1-T48]` | **Bỏ** khối `if (FEE_VIEW) { addScreen(... PlaceholderPanel("Khoản thu" ...)) }` (4 dòng của S1-T48) và thay bằng `FeePanel` trong vùng S2 (dòng 55-60); tách vùng S1-T48 làm hai nửa quanh vùng S2 | A |
| `Backend/.../service/AuthService.java` | 72-77 (`login`) | `[S1-T10]` | [Khối E] Tách vùng S1-T10 của `login` ngay sau dòng `Outcome outcome = db.inTransaction(...)` để chèn kiểm tra tài khoản bị vô hiệu hóa (vùng `[S2-T38]`, ném lại `LoginFailedException.badCredentials()`) trước câu `switch` mở phiên. Cần vì phải chặn TRƯỚC khi `context.start(session)` | E |
| `Backend/.../service/AuthService.java` | 48-50 | (không) | [Khối E] Hằng `ACCOUNT_STATUS` (vùng `[S2-T38]`) thêm vào khoảng trống giữa hai vùng S1-T10; thêm import `AccountStatusDao` ngoài vùng | E |
| `Backend/.../service/AccountService.java` (không có vùng S1 nào trong file) | 80-103 (`assignRole`) | (mã S1-T46, file không có đánh dấu) | [Khối E] Đổi điều kiện `accounts.countByRole(c, Role.ADMIN) <= 1` thành `isLastActiveAdmin(c, account)` (dòng `if` bọc trong vùng `[S2-T38][S2-T42]`: thẻ T42 vì đây là lỗi do T42 sửa, mục 12.1). [Sửa tiếp sau rà soát Opus, F1] Dòng `db.inTransaction(c -> {` đổi thành `db.inWriteTransaction(c -> {` (bọc vùng một dòng `[S2-T42]`) để việc đếm quản trị sau khi khóa đọc được dữ liệu mới nhất trên MySQL. Cần vì S1 đếm cả quản trị đã bị vô hiệu hóa, nên sau khi vô hiệu hóa quản trị thứ hai có thể hạ vai trò quản trị duy nhất còn đăng nhập được; hành vi khi chưa có tài khoản nào bị vô hiệu hóa giữ nguyên (các test S1 vẫn xanh) | E |
| `Frontend/.../ui/AccountsDialog.java` (không có vùng S1 nào trong file) | cột, nút, `reload`, cuối lớp | (mã S1-T46, file không có đánh dấu) | [Khối E] Chỉ THÊM mã trong các vùng `[S2-T37]`, `[S2-T38][S2-T39]` (cột Trạng thái bằng `model.addColumn`, ba nút, điền cột, ba hàm xử lý); không sửa dòng S1 nào | E |
| `Backend/.../db/Database.java` | cuối lớp, sau vùng `[S1-T39]` | (không) | [Sửa sau rà soát Opus, F1] Thêm hằng `WRITE_ISOLATION` và hàm `inWriteTransaction` trong vùng `[S2-T42]` ĐẶT SAU vùng `[S1-T39]`, không sửa dòng S1 nào (`inTransaction` giữ nguyên). Chọn cách này thay vì đổi mức cô lập trong `inTransaction` để mọi giao dịch của Sprint 1 không đổi hành vi | T42 |
| `Frontend/.../ui/MainFrame.java`, `Backend/.../app/AppContext.java` | toàn file | (không) | [Sửa sau rà soát Opus, F8] Khôi phục kết thúc dòng CRLF của bản Sprint 1 (bản Sprint 2 trước đó là LF) để `diff` thô chỉ còn thấy phần thêm; nội dung không đổi | T42 |

Không sửa: `Permission`, `PermissionMatrix` (dùng lại quyền có sẵn; khối E cũng không thêm quyền), `TestApp`, `Database/01-05`, `90_du_lieu_gia.sql`, các test Sprint 1.

## 3. Điều chưa làm được / giới hạn của khối A

- **Chưa chạy trên MySQL 8 thật.** Cần thử `Database/06`, `07`, `91` trên MySQL (chú ý ràng buộc `CHECK`, collation `ai_ci` ảnh hưởng chống trùng [S2-T42, F3: đã đổi cột khóa so trùng sang `utf8mb4_bin`, xem mục 13, vẫn chưa chạy trên MySQL], `INDEX` trong `CREATE TABLE`).
- **Giao diện Swing chưa được chạy thử bằng tay** (`FeePanel`, `FeeFormDialog`, `FeeEditDialog`): mới biên dịch được. Việc kiểm tra từ đầu đến cuối (S2-T41) và nghiệm thu PO (S2-T43) là việc của con người, **chưa thực hiện**.
- **AC-US17-01 phần "khoản phải thu và thanh toán đã có không bị thay đổi"** lúc khối A viết mới chứng minh được bằng bảng giả lập (`sim_receivables`). [S2-T42 sửa] Khối B đã có bảng thật và test đúng nghĩa trên bảng thật (`ReceivableGenerateTest.ac_US17_01_*`), cộng thêm bước đổi giá rồi sinh lại trong `EndToEndSprint2Test`.
- **AC-US17-02** (khoản thu "đã có thanh toán" bị từ chối xóa): chặn bằng `FeeUsageGate`. [S2-T42 sửa] Đã nối với bảng thật `receivables` và `payments` (xem Điểm nối 1), có test trên bảng thật.
- **AC-US17-03** mới áp dụng cho danh sách chọn (`listSelectable`) và hàm kiểm tra `requireActive`; [S2-T42 sửa] khối B (`ReceivableService.generate`) và khối C (`PaymentService.record`) đã gọi `requireActive` khi sinh khoản phải thu / ghi thanh toán mới và có test. Phần "vẫn xuất hiện trong lịch sử và báo cáo" mới thể hiện ở `list(...)`; chưa có màn hình báo cáo.
- **US-18 (danh sách khoản thu có bộ lọc)** không nằm trong task Sprint 2; `FeePanel` có sẵn danh sách và bộ lọc loại / trạng thái chỉ để xem được kết quả tạo khoản thu. Không coi US-18 là đã xong và chưa có test riêng cho bộ lọc giao diện (bộ lọc ở tầng service có test qua `list(type, status)`).
- Nhánh "có `FEE_EDIT` mà thiếu `PRICE_EDIT`" chưa có test (chưa có vai trò như vậy).
- Chưa có điều khiển đồng thời đầy đủ: chống trùng dựa vào kiểm tra trước + ràng buộc UNIQUE của DB; sửa / đổi trạng thái / xóa dùng `SELECT ... FOR UPDATE` (chưa thử với hai kết nối thật cùng lúc).
<!-- <<< [S2-T01][S2-T02][S2-T03][S2-T05][S2-T06][S2-T07] kết thúc -->







