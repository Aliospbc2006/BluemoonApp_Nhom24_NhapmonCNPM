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

<!-- >>> [S2-T09][S2-T10][S2-T11][S2-T12][S2-T13][S2-T15] bắt đầu: phần ghi chú mã của khối B (khoản phải thu, diễn giải) -->
## 4. Khối B – Khoản phải thu và diễn giải (S2-T09 đến S2-T16): task → file

| Task | Việc | File tạo / sửa |
|---|---|---|
| S2-T09 | Quy tắc làm tròn VND (ĐỀ XUẤT, chờ PO; việc thống nhất với PO **chưa thực hiện**) | `Backend/.../model/RoundingRule.java` (bốn quy tắc), `service/ReceivableCalculator.java` (`DEFAULT_ROUNDING = VND_HALF_UP`, MỘT chỗ đổi); đề xuất ở `Luu_Y_Cho_PO_S2.md` mục B1 |
| S2-T10 | Bảng khoản phải thu + model + DAO | `Database/08_khoan_phai_thu.sql`; `model/Receivable.java`; `dao/ReceivableDao.java`; `SchemaLoader` (hằng số `SCHEMA_SCRIPTS_S2_B`, vòng lặp chạy nó); `Database/91_du_lieu_gia_s2.sql` (khoản phải thu của "Phí dịch vụ 11/2026"); `AppContext` (cổng `FeeUsageGate.byReference("receivables", "fee_id")`, lắp `ReceivableService`) |
| S2-T11 | Phép tính diện tích × đơn giá, làm tròn, chụp lại diện tích và đơn giá | `service/ReceivableCalculator.java`; `ReceivableService.generate` |
| S2-T12 | Chống trùng cùng khoản thu và kỳ | `UNIQUE (household_id, fee_id, period_key)` trong `08_`; `ReceivableDao.householdIdsWithReceivable` (kiểm tra trước), `ReceivableDao.insert` ném `DuplicateKeyException`; `ReceivableService.generate` |
| S2-T13 | Màn hình sinh khoản phải thu, liệt kê hộ diện tích không hợp lệ | `Frontend/.../ui/ReceivableGenerateDialog.java`, `ReceivablePanel.java`; `MainFrame` (menu "Khoản phải thu"); `service/ReceivableGeneration.java` (kết quả + thông báo) |
| S2-T14 | Test AC-US19-01..03 trên dữ liệu trình diễn | `Backend/src/test/.../service/ReceivableGenerateTest.java`, `ReceivableCalculatorTest.java` |
| S2-T15 | Màn hình diễn giải + service sinh chuỗi diễn giải | `service/ReceivableExplanation.java`, `ReceivableService.explain`; `Frontend/.../ui/ReceivableExplainDialog.java` |
| S2-T16 | Test AC-US20-01..02 | `Backend/src/test/.../service/ReceivableExplainTest.java` |
| (tài liệu) | | `Ma_Tran_Vai_Tro_S2.md`, `Luu_Y_Cho_PO_S2.md` (mục B), `Ket_Qua_Kiem_Thu_S2.md` (phần khối B), file này |

Số script SQL đã dùng: `06`, `07`, `08`, `91`. **Số tiếp theo còn trống cho khối C: `09`** (tại thời điểm khối B; hiện hành xem mục 11).

### API công khai khối C (thanh toán) cần dùng

Truy cập qua `AppContext.receivables` (kiểu `ReceivableService`). Quyền xem là `FEE_VIEW`; các hàm có `Connection` thì không kiểm tra quyền (service gọi tự `context.require`).

| Lớp / hàm | Dùng để |
|---|---|
| `Receivable` (record: `id, householdId, apartmentNumber, ownerName, feeId, feeName, period, calcBasis, areaM2, unitPrice, roundingRule, amountDue`) | Một khoản phải thu. **`amountDue` là số tiền hộ phải đóng**, là cơ sở để tính còn nợ / đã đủ. `areaM2` null với khoản `FIXED` |
| `ReceivableService.find(householdId, feeId)` → `Optional<Receivable>` | Tìm khoản phải thu của một hộ cho một khoản thu khi ghi nhận thanh toán (mỗi khoản thu có đúng một kỳ nên tối đa một dòng) |
| `ReceivableService.listByHousehold(householdId)`, `listByFee(feeId)`, `get(id)` | Chọn khoản phải thu của hộ, báo cáo theo khoản thu, tra một khoản |
| `ReceivableDao.findById(Connection, id)`, `findByHouseholdAndFee(Connection, householdId, feeId)` | Dùng TRONG giao dịch của khối C để đọc khoản phải thu rồi ghi thanh toán (chưa có `FOR UPDATE`; nếu cần khóa để chống ghi vượt, khối C thêm hàm `findByIdForUpdate` vào DAO trong vùng S2 riêng) |
| `ReceivableExplanation` / `ReceivableService.explain(id)` | Diễn giải cách tính (dùng lại trong biên lai nếu PO muốn) |
| `Money.format(...)` | Vẫn là hàm định dạng VND chung. Số tiền phải đóng cuối cùng luôn hiển thị bằng `Money.format`. `ReceivableExplanation.plain()` là hàm định dạng thứ hai chỉ dùng cho **kết quả phép nhân CHƯA làm tròn** (tối đa 4 chữ số thập phân, ví dụ 474.382,725), vì `Money.formatNumber` chỉ giữ 2 chữ số thập phân và sẽ hiển thị sai thành 474.382,73 |

Thiết kế cho khối C:
- Bảng thanh toán nên có khóa ngoại tới `receivables (id)` (hoặc `household_id` + `fee_id`). Bảng `receivables` **không có cột trạng thái thanh toán**: trạng thái (chưa đóng / một phần / đủ) tính từ tổng thanh toán so với `amountDue` (S2-T20).
- **Khoản phải thu không có thao tác sửa / xóa** (chỉ thêm và đọc), nên thanh toán tham chiếu nó luôn ổn định; nếu PO muốn hủy khoản sinh sai (xem `Luu_Y_Cho_PO_S2.md` B4), khối C và B phải cùng quyết định.
- Cổng xóa khoản thu: `receivables.fee_id` đã được nối. Nếu bảng thanh toán chỉ tham chiếu `receivables` thì **không cần thêm cổng**, vì có thanh toán thì đã có khoản phải thu. Nếu thanh toán cho phép ghi khoản thu không qua khoản phải thu (ví dụ khoản tự nguyện, US-21), khối C thêm cổng cho bảng của mình trong vùng riêng dưới dòng cổng của khối B trong `AppContext`.
- Khoản thu **tự nguyện** không có khoản phải thu (`generate` từ chối): khối C xử lý đóng góp tự nguyện không qua `receivables`.
- Gọi `FeeService.requireActive(c, feeId)` khi ghi thanh toán mới (AC-US17-03) vẫn là việc của khối C.
- **CẢNH BÁO THỨ TỰ NẠP (ghi đè Điểm nối 2 của khối A và javadoc của `SCHEMA_SCRIPTS_S2` trong `SchemaLoader`): KHÔNG thêm `09_...sql` vào `SCHEMA_SCRIPTS_S2`.** Danh sách đó chạy TRƯỚC `SCHEMA_SCRIPTS_S2_B`, nên script `09` có khóa ngoại tới `receivables` sẽ chạy trước khi `08` tạo bảng và việc tạo lược đồ sẽ lỗi. Dùng hằng số riêng `SCHEMA_SCRIPTS_S2_C` và vòng lặp riêng bên dưới vòng lặp của khối B.
- `SchemaLoader`: khối B đã thêm hằng số `SCHEMA_SCRIPTS_S2_B` (chỉ `08_`). Khối C thêm hằng số của mình (ví dụ `SCHEMA_SCRIPTS_S2_C`) và một vòng lặp trong vùng S2 riêng ngay dưới vòng lặp của khối B trong `createSchema`, theo đúng cách này để không sửa vùng của khối A, B.
- `91_du_lieu_gia_s2.sql`: dữ liệu giả khoản phải thu có sẵn cho "Phí dịch vụ 11/2026" (5 hộ, 5.000 đ/m²); "Phí quản lý 11/2026" CHƯA sinh để trình diễn / test việc sinh. Khối C thêm dữ liệu thanh toán giả vào cuối file, dựa vào khoản phải thu có sẵn; **đừng sinh sẵn "Phí quản lý 11/2026"** vì test `ReceivableGenerateTest` giả định chưa có.

### Cách nối của khối B (không sửa dòng nào của khối A hay vùng S1)

Khối B **không thêm dòng nào vào bảng "Sửa trong vùng S1" ở mục 2** vì mọi thay đổi nằm ngoài vùng S1 và ngoài vùng khối A:
- `AppContext`: ba vùng S2 mới, mỗi vùng ở một khoảng trống giữa các vùng có sẵn: khai báo trường `receivables` (ngay dưới vùng trường của khối A), dòng `feeUsageGates.add(FeeUsageGate.byReference("receivables", "fee_id"))` (ngay dưới chú thích "ĐIỂM NỐI", trước vùng lắp `FeeService`), và lắp `ReceivableService` (ngay dưới vùng lắp `FeeService`). Thêm import `ReceivableDao`, `ReceivableService` (import nằm ngoài vùng).
- `SchemaLoader`: hằng số `SCHEMA_SCRIPTS_S2_B` và vòng lặp chạy nó nằm ở vùng S2 riêng (hai khoảng trống đã được khối A tách sẵn), không sửa danh sách `SCHEMA_SCRIPTS_S2` của khối A.
- `MainFrame`: vùng S2 riêng giữa vùng `[S2-T02][S2-T06]` của khối A và nửa sau của `[S1-T48]`.
- `FeeService`, `FeeUsageGate`, `Fee*` của khối A: không sửa. Lưu ý: chú thích trong `FeeUsageGate` ("Hiện chưa có bảng nào tham chiếu nên danh sách rỗng") và `Luu_Y_Cho_PO_S2.md` A8 là của khối A và đã cũ ([S2-T42] đã sửa cả hai, xem mục 12): cổng `receivables` đã được nối và có test (`ReceivableGenerateTest.ac_US17_02_fee_with_receivables_cannot_be_deleted`).

## 5. Điều chưa làm được / giới hạn của khối B

- **S2-T09 mới chỉ là đề xuất trong mã và tài liệu.** Việc thống nhất với PO chưa diễn ra; mọi số tiền có phần lẻ phụ thuộc vào `DEFAULT_ROUNDING`.
- **Chưa chạy trên MySQL 8 thật**: `08_khoan_phai_thu.sql` (CHECK, UNIQUE, FK, `DECIMAL(17,2)`) và INSERT ... SELECT với `ROUND(..., 0)` / `CROSS JOIN` trong `91_`.
- **Giao diện:** `ReceivablePanel` mới được dựng thử không giao diện (nạp dữ liệu trình diễn, 5 dòng); `ReceivableGenerateDialog` và `ReceivableExplainDialog` chỉ biên dịch, **chưa được mở lên và bấm thử**. S2-T41, S2-T43 là việc của con người, chưa thực hiện.
- **AC-US19-03 chỉ kiểm thử được bằng cách nới ràng buộc `households` trong test** (lược đồ Sprint 1 không cho phép diện tích thiếu / bằng 0). Xem `Luu_Y_Cho_PO_S2.md` B5.
- Không có chức năng sửa / hủy một khoản phải thu đã sinh sai, và không có sinh theo nhiều kỳ trong một lần (kỳ lấy từ khoản thu). Xem B2, B4.
- Chưa có test hai người sinh cùng lúc (chỉ chèn trực tiếp qua DAO để chứng minh UNIQUE). Giao dịch sinh dùng kiểm tra trước nên người đến sau nhận thông báo "có người khác vừa sinh" thay vì bản ghi trùng.
- Màn hình danh sách chưa có lọc theo hộ, chưa xuất báo cáo (nằm ngoài task Sprint 2 của khối B).
<!-- <<< [S2-T09][S2-T10][S2-T11][S2-T12][S2-T13][S2-T15] kết thúc -->

<!-- >>> [S2-T17][S2-T18][S2-T19][S2-T20][S2-T23][S2-T24][S2-T26][S2-T27] bắt đầu: phần ghi chú mã của khối C (thanh toán, thanh toán một phần, khoản tự nguyện) -->
## 6. Khối C – Thanh toán (S2-T17 đến S2-T28): task → file

| Task | Việc | File tạo / sửa |
|---|---|---|
| S2-T17 | Bảng thanh toán + model + DAO | `Database/09_thanh_toan.sql`; `Backend/.../model/Payment.java`, `PaymentMethod.java`, `PaymentRecordStatus.java`; `dao/PaymentDao.java`; `SchemaLoader` (hằng số `SCHEMA_SCRIPTS_S2_C` và vòng lặp chạy nó); `AppContext` (trường `payments`, lắp `PaymentService`, cổng `FeeUsageGate.byReference("payments", "fee_id")`); `Database/91_du_lieu_gia_s2.sql` (6 thanh toán giả) |
| S2-T18 | Form ghi nhận thanh toán (UI) | `Frontend/.../ui/PaymentFormDialog.java` (chọn hộ, chọn khoản thu, số tiền điền sẵn bằng số còn lại, ngày hôm nay, tiền mặt), `PaymentPanel.java` (màn hình Thanh toán), `MainFrame` (menu "Thanh toán"); `service/PaymentForm.java`; `PaymentService.suggestForm` |
| S2-T19 | Kiểm tra hộ, khoản thu, số tiền và lưu thanh toán (giao dịch DB, khóa dòng) | `service/PaymentService.java` (`record`), `RecordedPayment.java`; `PaymentDao.lockReceivable` (`SELECT ... FOR UPDATE` trên `receivables`) |
| S2-T20 | Trạng thái đóng phí sau mỗi lần thanh toán | `model/CollectionStatus.java` (`of`, `remaining`), `model/FeeBalance.java`, `PaymentDao.balanceOfReceivable`, `PaymentService.balanceOf` / `balanceOfReceivable` |
| S2-T21 | Đo số bước ghi nhận thanh toán (việc của con người) | **CHƯA THỰC HIỆN.** Chỉ có bản ước tính theo thiết kế, đánh dấu rõ chưa đo, ở `docs/Luu_Y_Cho_PO_S2.md` mục C8 |
| S2-T22 | Test AC-US22-01..04 | `Backend/src/test/.../service/PaymentRecordTest.java`, `PaymentTestData.java` |
| S2-T23 | Nhiều thanh toán cho một khoản phải thu, số còn lại | `PaymentService.recordMandatory`, `PaymentDao.sumActive`, `CollectionStatus.remaining` |
| S2-T24 | Trạng thái "Đóng một phần" trên các màn hình | `CollectionStatus.PARTIAL`; `PaymentPanel` (cột Trạng thái), `PaymentFormDialog` (dòng Tình trạng), `ReceivablePanel` (ba cột Đã nộp / Còn lại / Trạng thái, xem mục 6.3) |
| S2-T25 | Test AC-US23-01..03 | `Backend/src/test/.../service/PartialPaymentTest.java` |
| S2-T26 | Khoản thu tự nguyện: số tiền dương bất kỳ, không phải nợ | `PaymentService.recordVoluntary`, `PaymentDao.voluntaryContributions`, `FeeBalance.voluntary`; xem lựa chọn thiết kế ở mục 6.2 |
| S2-T27 | Loại khoản tự nguyện khỏi mọi phép tính nợ / chưa đóng | `PaymentDao.outstanding`, `PaymentService.outstandingDues`, `totalOutstanding` |
| S2-T28 | Test AC-US21-01..03 | `Backend/src/test/.../service/VoluntaryPaymentTest.java` |
| (tài liệu) | | `Ma_Tran_Vai_Tro_S2.md`, `Luu_Y_Cho_PO_S2.md` (mục C), `Ket_Qua_Kiem_Thu_S2.md` (phần khối C), file này |

Số script SQL đã dùng: `06`, `07`, `08`, `09`, `91`. **Số tiếp theo còn trống cho khối D: `10`** (tại thời điểm khối C; hiện hành xem mục 11).

### 6.1 API công khai khối D (sửa / hủy thanh toán, biên lai) và Sprint 3 cần dùng

Truy cập qua `AppContext.payments` (kiểu `PaymentService`). Quyền ghi nhận là `PAYMENT_RECORD` (Thủ quỹ và Quản trị, đã có trong ma trận S1, không thêm quyền mới); quyền xem số dư, lịch sử, nợ là `FEE_VIEW`. Các hàm có `Connection` thì KHÔNG kiểm tra quyền (service gọi tự `context.require`).

| Lớp / hàm | Dùng để |
|---|---|
| Bảng `payments` (xem `09_thanh_toan.sql`) | `id, household_id, fee_id, receivable_id (NULL với khoản tự nguyện), period_label, amount DECIMAL(17,2), paid_on, payment_method, payment_status ('ACTIVE' hoặc 'CANCELLED'), recorded_by, recorded_at` |
| `Payment` (record) / `PaymentMethod` / `PaymentRecordStatus` | Một thanh toán. `isActive()`. `PaymentRecordStatus.CANCELLED` đã có sẵn, khối C chỉ ghi `ACTIVE` |
| `PaymentDao.findById(c, id)`, `list(c, householdId, feeId)` | Đọc một thanh toán / lịch sử (kể cả dòng đã hủy) cho màn hình sửa, hủy, biên lai |
| `PaymentDao.lockReceivable(c, receivableId)` | **BẮT BUỘC gọi trước khi đọc tổng rồi ghi** trong mọi thao tác làm đổi số tiền đã nộp của một khoản phải thu (sửa số tiền, hủy, khôi phục), đúng như `PaymentService.record`. Khóa nằm ở đây vì `ReceivableDao` thuộc vùng khối B |
| `PaymentDao.sumActive(c, receivableId)` | Tổng các thanh toán còn hiệu lực (`payment_status = 'ACTIVE'`) |
| `PaymentService.balanceOfReceivable(c, receivableId)` → `FeeBalance` | **Hàm tính lại trạng thái cho S2-T32**: gọi trong giao dịch của khối D SAU khi đổi `amount` hoặc `payment_status`. Trạng thái KHÔNG lưu thành cột (tính từ `receivables.amount_due` và tổng `ACTIVE`) nên hủy / sửa chỉ cần đổi dòng thanh toán rồi tính lại, không có cột nào phải cập nhật |
| `CollectionStatus.of(due, paid)`, `remaining(due, paid)` | Quy tắc DUY NHẤT của trạng thái và số còn lại (so bằng `compareTo`). Đừng viết lại ở chỗ khác |
| `FeeBalance` | Phải đóng / đã nộp / còn lại / trạng thái / số lần thanh toán của một khoản thu cho một hộ; `voluntary()`, `isOutstanding()`; khoản tự nguyện có `amountDue`, `remaining`, `status`, `receivableId` = null |
| `PaymentService.record(PaymentForm)` → `RecordedPayment(payment, balanceAfter)` | Ghi nhận; `suggestForm(householdId, feeId)` gợi ý điền sẵn |
| `PaymentService.history(householdId, feeId)`, `get(id)`, `balanceOf`, `balancesOfHousehold`, `balancesOfFee` | Màn hình lịch sử, biên lai (hộ, khoản thu, kỳ, số tiền, ngày, hình thức, người ghi) |
| `PaymentService.outstandingDues(feeId)`, `totalOutstanding(householdId)` ↔ `PaymentDao.outstanding(c, feeId, householdId)` | **Truy vấn nợ / chưa đóng dùng chung** (S2-T27): chỉ khoản BẮT BUỘC còn `remaining > 0`; khoản tự nguyện không bao giờ có mặt. Thống kê Sprint 3 gọi lại, đừng tự tính nợ |
| `PaymentDao.voluntaryContributions(c, feeId, householdId)` | Tổng đóng góp tự nguyện gộp theo (hộ, khoản thu), chỉ hộ đã đóng góp (cho thống kê US-33) |

**Giả định / yêu cầu với khối D (script `10_...`):**
1. `SchemaLoader.createSchema` chạy lại TẤT CẢ script mỗi lần khởi động. Script 10 **chỉ dùng `CREATE TABLE IF NOT EXISTS`** (ví dụ bảng lịch sử sửa / hủy thanh toán, lý do, giá trị cũ, tham chiếu `payments (id)`); **đừng dùng `ALTER TABLE ... ADD COLUMN`** (MySQL 8 không có `ADD COLUMN IF NOT EXISTS`, lần khởi động thứ hai sẽ lỗi). Vì vậy cột `payment_status` ('ACTIVE' / 'CANCELLED') đã có sẵn trong `09_` thay vì để khối D thêm.
2. Thêm hằng số `SCHEMA_SCRIPTS_S2_D` và vòng lặp riêng ngay dưới vòng lặp `SCHEMA_SCRIPTS_S2_C` trong `createSchema` (vùng S2 riêng); KHÔNG thêm vào danh sách của khối A, B, C.
3. Mọi phép tổng đã nộp phải lọc `payment_status = 'ACTIVE'` (đã làm trong `PaymentDao`). Khi khối D sửa số tiền theo hướng tăng, phải kiểm tra lại tổng không vượt `amount_due` trong cùng giao dịch, sau khi gọi `lockReceivable`.
4. Dữ liệu giả `91_` nay có **6 dòng `payments`** (4 cho "Phí dịch vụ 11/2026", 2 đóng góp "Quỹ từ thiện"); test nào đếm `payments` cần tính. Test thanh toán dùng `PaymentTestData` (bộ dữ liệu trình diễn + thủ quỹ `thu.quy` đã đăng nhập, "Phí quản lý 11/2026" đã sinh khoản phải thu và CHƯA có thanh toán).
5. `MainFrame`: màn hình mới thêm bằng `addScreen(...)` trong vùng S2 riêng ngay dưới vùng `[S2-T18][S2-T24]`. `AppContext`: field ngay dưới vùng `[S2-T17][S2-T19]`, lắp ngay dưới vùng lắp `PaymentService`.
6. Cổng xóa khoản thu: `payments.fee_id` đã nối (`[S2-T17][S2-T26]` trong `AppContext`), nên khoản tự nguyện đã có đóng góp không xóa được (có test).

### 6.2 Lựa chọn thiết kế khoản thu TỰ NGUYỆN (S2-T26, ghi theo yêu cầu)

Khoản tự nguyện không có khoản phải thu (khối B từ chối sinh). Chọn: **thanh toán tham chiếu TRỰC TIẾP (hộ, khoản thu)** qua `payments.household_id` + `payments.fee_id`, còn `payments.receivable_id = NULL`. Mọi thanh toán (bắt buộc hay tự nguyện) nằm chung MỘT bảng `payments` nên sửa / hủy / biên lai của khối D dùng chung được. Lý do không tạo "khoản phải thu giả 0 đồng": `receivables.amount_due > 0` (CHECK) và sẽ làm khoản tự nguyện lọt vào phép tính nợ. Khoản tự nguyện không bị so với số phải đóng, không có "còn lại" hay trạng thái; cột `receivable_id` NULL được chỉ vì lý do này (service bảo đảm: khoản bắt buộc luôn có `receivable_id`).

### 6.3 Sửa trong vùng của khối B (tách vùng) – không có sửa trong vùng S1, không sửa vùng khối A

Khối C **không đụng dòng nào nằm trong vùng S1** và không sửa vùng của khối A: `AppContext`, `SchemaLoader`, `MainFrame` đều thêm vào các khoảng trống giữa vùng có sẵn (xem các vùng `[S2-T17]...` trong từng file). Duy nhất một file của khối B phải tách vùng để thực hiện S2-T24 (hiển thị trạng thái "Đóng một phần" trên màn hình Khoản phải thu); vùng khối B được tách bằng cặp `<<<` / `>>>` quanh vùng `[S2-T24]`, không sửa dòng nào của khối B:

| File | Vị trí | Vùng bị ảnh hưởng | Thay đổi và lý do | Khối |
|---|---|---|---|---|
| `Frontend/.../ui/ReceivablePanel.java` | trong constructor, ngay sau câu lệnh `model = new DefaultTableModel(...) {...};` | `[S2-T13][S2-T15]` | Vùng `[S2-T24]` thêm ba cột "Đã nộp", "Còn lại", "Trạng thái" bằng `model.addColumn(...)` | C |
| `Frontend/.../ui/ReceivablePanel.java` | trong `loadRows()`, ngay sau vòng lặp `for (Receivable r : rows)` | `[S2-T13][S2-T15]` | Vùng `[S2-T24]` điền ba cột đó từ `context.payments.balancesOfFee(...)` (cùng nguồn tính với màn hình Thanh toán). Thêm import `FeeBalance`, `Map`, `Collectors` (import nằm ngoài vùng) | C |

## 7. Điều chưa làm được / giới hạn của khối C

- **S2-T21 chưa thực hiện** (việc của con người): chưa ai đo số bước ghi nhận một thanh toán bằng người dùng thật; chỉ có ước tính theo thiết kế (Luu_Y_Cho_PO_S2.md C8). **AC-US22-04 không đo được bằng JUnit**: test cùng tên chỉ chứng minh luồng ngắn nhất chạy được.
- **Chưa chạy trên MySQL 8 thật**: `09_thanh_toan.sql` (CHECK, ba khóa ngoại, `DECIMAL(17,2)`), 6 câu INSERT ... SELECT trong `91_` (có `NULL` trong danh sách chọn, `CROSS JOIN`), và `SELECT ... FOR UPDATE` trong `PaymentDao.lockReceivable` (đã chứng minh có tác dụng trên H2 bằng test hai luồng, chưa thử trên InnoDB).
- **Giao diện Swing chưa được mở lên và bấm thử**: `PaymentFormDialog` (hộp thoại, không dựng được ở chế độ không giao diện) chỉ biên dịch. `PaymentPanel` và `ReceivablePanel` đã được dựng ở chế độ không giao diện với dữ liệu trình diễn và in ra đúng các hàng / cột (kể cả "Đóng một phần"), nhưng chưa nhìn bằng mắt. S2-T41 (kiểm tra từ đầu đến cuối) và S2-T44 (PO nghiệm thu) là việc của con người, chưa thực hiện.
- Lúc khối C viết chưa có sửa / hủy thanh toán và biên lai; [S2-T42 sửa] khối D đã làm (mục 8), màn hình Thanh toán vẫn chỉ xem và ghi mới (sửa / hủy ở màn hình Lịch sử thanh toán). Phân bổ một lần cho nhiều khoản (US-24) vẫn KHÔNG có (ngoài Sprint 2).
- Chống ghi chồng chỉ được kiểm thử bằng hai luồng trên H2 (một luồng giữ khóa, một luồng ghi); chưa thử nhiều kết nối thật trên MySQL.
- Khoản thu BẮT BUỘC chỉ ghi nhận được khi hộ ĐÃ có khoản phải thu (service từ chối và yêu cầu sinh khoản phải thu trước; form chỉ liệt kê khoản còn phải đóng nên hộ chưa có khoản phải thu không chọn được khoản đó).
<!-- <<< [S2-T17][S2-T18][S2-T19][S2-T20][S2-T23][S2-T24][S2-T26][S2-T27] kết thúc -->

<!-- >>> [S2-T29][S2-T30][S2-T31][S2-T32][S2-T35] bắt đầu: phần ghi chú mã của khối D (sửa / hủy thanh toán, biên lai) -->
## 8. Khối D – Sửa / hủy thanh toán và biên lai (S2-T29 đến S2-T36): task → file

| Task | Việc | File tạo / sửa |
|---|---|---|
| S2-T29 | Quy tắc tính lại trạng thái khi sửa / hủy (OQ-14) – ĐỀ XUẤT, **việc thống nhất với PO chưa thực hiện** | `Backend/.../model/StatusRecalculationRule.java` (hai phương án: `RECOMPUTE_FROM_ACTIVE` mặc định, `BLOCK_WHEN_SETTLED`); hằng số `PaymentService.DEFAULT_RECALCULATION_RULE` (MỘT chỗ đổi, `edit` / `cancel` đọc mỗi lần chạy); đề xuất ở `Luu_Y_Cho_PO_S2.md` mục D1 |
| S2-T30 | Trạng thái Đã hủy + lý do + giữ giá trị cũ | `Database/10_lich_su_thanh_toan.sql` (bảng `payment_revisions`, `CREATE TABLE IF NOT EXISTS`); `model/PaymentRevision.java`, `PaymentRevisionType.java`; `dao/PaymentRevisionDao.java`; `SchemaLoader` (hằng số `SCHEMA_SCRIPTS_S2_D` và vòng lặp chạy nó). Cột `payments.payment_status = 'CANCELLED'` có sẵn từ khối C; **lý do hủy nằm ở `payment_revisions.reason`** (không thêm cột vào `payments`) |
| S2-T31 | Thao tác sửa và hủy trên lịch sử thanh toán | `service/PaymentEditForm.java`; `PaymentService.edit`, `cancel`, `revisions`, `revisionsOf`, `describeRevision`; `Frontend/.../ui/PaymentHistoryPanel.java` (màn hình mới), `PaymentEditDialog.java`, `PaymentCancelDialog.java`; `MainFrame` (menu "Lịch sử thanh toán") |
| S2-T32 | Tính lại trạng thái sau sửa / hủy (giao dịch, khóa) | `PaymentService.edit` / `cancel` (giao dịch `Database.inTransaction`; khóa `PaymentDao.lockReceivable` rồi `PaymentRevisionDao.lockPayment`, đọc lại thanh toán sau khóa); `currentBalance` gọi `balanceOfReceivable` (hàm của khối C) và, với khoản tự nguyện, `voluntaryContributions`; `service/PaymentCorrection.java` (số dư trước và sau) |
| S2-T33 | Test AC-US26-01..04 | `Backend/src/test/.../service/PaymentCorrectionTest.java` (19 test) |
| S2-T34 | Mẫu biên lai – ĐỀ XUẤT, **chờ PO (OQ-06), chưa thực hiện** | Chỉ là ghi chú ở `Luu_Y_Cho_PO_S2.md` mục D2; mẫu hiện thực trong `PaymentReceipt.lines()` |
| S2-T35 | Biên lai in được, đánh dấu thanh toán đã hủy | `service/PaymentReceipt.java` (văn bản thuần, kiểm thử được); `PaymentService.receipt`; `Frontend/.../ui/PaymentReceiptDialog.java` (xem trước + nút In bằng `JTextArea.print()`, không thêm thư viện) |
| S2-T36 | Test AC-US25-01, AC-US25-03 | `Backend/src/test/.../service/PaymentReceiptTest.java` (5 test); AC-US25-02 không làm, lý do ở `Ket_Qua_Kiem_Thu_S2.md` khối D |
| (tài liệu) | | `Ma_Tran_Vai_Tro_S2.md` (khối D), `Luu_Y_Cho_PO_S2.md` (mục D), `Ket_Qua_Kiem_Thu_S2.md` (khối D), file này |

Số script SQL đã dùng: `06`, `07`, `08`, `09`, `10`, `91`. **Số tiếp theo còn trống cho khối E: `11`** (tại thời điểm khối D; hiện hành xem mục 11). Danh sách nạp riêng `SCHEMA_SCRIPTS_S2_D`, chạy sau `SCHEMA_SCRIPTS_S2_C` (khóa ngoại tới `payments`). Không thêm dữ liệu giả vào `91_` (test cũ đếm số `payments`).

### 8.1 Cách nối của khối D (API công khai cho khối sau và Sprint 3)

Truy cập qua `AppContext.payments` (kiểu `PaymentService`, **không có service mới nên không đổi `AppContext`**).

| Lớp / hàm | Dùng để |
|---|---|
| `PaymentService.edit(paymentId, PaymentEditForm)` → `PaymentCorrection` | Sửa số tiền / ngày / hình thức, lý do bắt buộc. Khóa lỗi: `amount`, `paidOn`, `method`, `reason`, `payment` |
| `PaymentService.cancel(paymentId, reason)` → `PaymentCorrection` | Hủy (giữ bản ghi, đổi `payment_status` thành `CANCELLED`); không khôi phục |
| `PaymentCorrection(payment, revision, balanceBefore, balanceAfter)` | Số dư và trạng thái TRƯỚC / SAU khi tính lại |
| `PaymentService.revisions(householdId, feeId)`, `revisionsOf(paymentId)` → `List<PaymentRevision>` | Lịch sử sửa / hủy (cũ nhất trước): giá trị cũ, mới, lý do, ai, khi nào |
| `PaymentService.receipt(paymentId)` → `PaymentReceipt` (`text()`, `lines()`, `isCancelled()`, `number()`) | Biên lai; `PaymentReceipt.CANCELLED_MARK` = "ĐÃ HỦY" |
| `PaymentService.DEFAULT_RECALCULATION_RULE` | MỘT chỗ đổi quy tắc OQ-14 khi PO chốt |
| Bảng `payment_revisions` | `id, payment_id, revision_type ('EDIT'/'CANCEL'), reason, old_amount, old_paid_on, old_method, new_* (NULL khi hủy), changed_by, changed_at` |

Mọi phép tổng đã nộp vẫn lọc `payment_status = 'ACTIVE'` nên thanh toán hủy tự động rời khỏi số đã nộp, nợ, thống kê (`outstandingDues`, `balancesOf*`). Thống kê Sprint 3 nên đọc qua các hàm này, không tự cộng bảng `payments`.

### 8.2 Sửa trong vùng của khối khác

Khối D **không đụng dòng nào trong vùng S1** và **không sửa dòng nào của khối A, B, C**. Mọi chỗ thêm vào file có sẵn đều ở KHOẢNG TRỐNG giữa các vùng (không tách, không lồng vùng):

| File | Vị trí | Thay đổi |
|---|---|---|
| `Backend/.../db/SchemaLoader.java` | sau vùng `[S2-T17]` (hằng số) và sau vòng lặp `[S2-T17]` trong `createSchema` | hằng số `SCHEMA_SCRIPTS_S2_D` và vòng lặp chạy nó, vùng `[S2-T30]` riêng |
| `Backend/.../service/PaymentService.java` | sau vùng `[S2-T20][S2-T23]` cuối lớp, trước dấu `}` đóng lớp | bốn vùng mới `[S2-T29]`, `[S2-T30][S2-T31][S2-T32]`, `[S2-T30][S2-T31]`, `[S2-T35]`; ngoài vùng chỉ thêm các dòng `import` |
| `Frontend/.../ui/MainFrame.java` | ngay dưới vùng `[S2-T18][S2-T24]` | vùng `[S2-T31][S2-T35]` thêm menu "Lịch sử thanh toán" |

`AppContext`, `PaymentDao`, `PaymentPanel`, `Permission`, `PermissionMatrix`, `TestApp`, `91_`: không sửa. Bảng "Sửa trong vùng S1" ở mục 2: khối D không thêm dòng nào.

## 9. Điều chưa làm được / giới hạn của khối D

- **S2-T29 và S2-T34 chưa thực hiện** (việc thống nhất với PO): quy tắc tính lại và mẫu biên lai chỉ là đề xuất trong mã và `Luu_Y_Cho_PO_S2.md` mục D. Phương án `BLOCK_WHEN_SETTLED` do người viết mã nghĩ ra để minh họa việc đổi quy tắc ở một chỗ, không phải yêu cầu của PO.
- **Chưa chạy trên MySQL 8 thật**: `10_lich_su_thanh_toan.sql` (`CHECK` có `CHAR_LENGTH(TRIM(reason))`, khóa ngoại) và `SELECT ... FOR UPDATE` trên một dòng `payments`.
- **Giao diện:** `PaymentHistoryPanel` đã được dựng không giao diện với dữ liệu trình diễn và in đúng hàng (kể cả dòng đã hủy / đã sửa); `PaymentEditDialog`, `PaymentCancelDialog`, `PaymentReceiptDialog` **chỉ biên dịch, chưa mở lên bấm thử, chưa in thử ra máy in thật**. S2-T41, S2-T45 là việc của con người, chưa thực hiện.
- **AC-US25-02 (thanh toán gộp) chưa làm**: US-24 không nằm trong task Sprint 2, nên không có thanh toán gộp. `PaymentReceipt` chỉ có một khoản thu một dòng.
- **Không có `AccessDeniedException` test**: hai vai trò đều có `PAYMENT_RECORD`; xem `Ma_Tran_Vai_Tro_S2.md` khối D. Không thêm quyền mới vì `PermissionTest` (Sprint 1) khẳng định đúng tập quyền Thủ quỹ trên `Permission.values()`.
- Thanh toán đã hủy không khôi phục được và không sửa lại được (đề xuất, D1). Không sửa hộ / khoản thu của một thanh toán (hủy rồi ghi lại).
- "Người thu" trên biên lai là tên tài khoản (`recorded_by`), không phải họ tên; số biên lai `BL-` + mã thanh toán là đề xuất.
- Màn hình Lịch sử thanh toán tải toàn bộ thanh toán rồi lọc theo căn hộ phía giao diện (đủ cho quy mô chung cư, chưa có phân trang).
- Chưa thử sửa / hủy đồng thời bằng nhiều kết nối thật trên MySQL (chỉ có test hai luồng trên H2 cho hủy đồng thời).
<!-- <<< [S2-T29][S2-T30][S2-T31][S2-T32][S2-T35] kết thúc -->

<!-- >>> [S2-T37][S2-T38][S2-T39] bắt đầu: phần ghi chú mã của khối E (quản lý tài khoản, US-41) -->
## 10. Khối E – Quản lý tài khoản (S2-T37 đến S2-T40): task → file

Sprint 1 đã có phần lớn (`AccountService.create / list / assignRole`, `AccountsDialog`, `CreateAccountDialog`, `PasswordRules`, `PasswordHasher`, `AdminSeeder`). Khối E **mở rộng, không viết lại**.

| Task | Đã có từ Sprint 1 (không viết lại) | Thêm mới ở Sprint 2 |
|---|---|---|
| S2-T37 Danh sách tài khoản + form tạo | `AccountsDialog` (danh sách tên đăng nhập / họ tên / vai trò, nút Thêm tài khoản, Đổi vai trò), `CreateAccountDialog` (tên đăng nhập, họ tên, vai trò, mật khẩu ban đầu) = form tạo của T37 đã đủ trường theo AC-US41-01 | Cột **Trạng thái** (Đang hoạt động / Đã vô hiệu hóa) trong `AccountsDialog`; `AccountService.listDetailed()` + `model/AccountDetail.java`, `model/AccountStatus.java`. `list()` và `AccountSummary` của S1 giữ nguyên |
| S2-T38 Tạo, từ chối trùng, vô hiệu hóa | `AccountService.create` (kiểm tra tên đăng nhập, họ tên, vai trò, độ mạnh mật khẩu; trùng tên bị từ chối bằng thông báo chỉ ra tên bị trùng, UNIQUE trong `01_tai_khoan.sql`) = **AC-US41-01 và AC-US41-02 đã đủ, chỉ viết test** | `Database/11_trang_thai_tai_khoan.sql` (bảng `account_status`); `dao/AccountStatusDao.java`; `AccountService.deactivate`, `reactivate`; kiểm tra trong `AuthService.login`; nút Vô hiệu hóa / Kích hoạt lại; `SchemaLoader.SCHEMA_SCRIPTS_S2_E` + vòng lặp |
| S2-T39 Đặt lại mật khẩu | `AccountDao.updatePassword` (S1-T16) đã đặt `failed_attempts = 0, locked_until = NULL` cùng lúc ghi bản băm mới; `PasswordRules`, `PasswordHasher` | `AccountService.resetPassword(accountId, newPassword, confirmPassword)`; `Frontend/.../ui/ResetPasswordDialog.java`; nút Đặt lại mật khẩu |
| S2-T40 Test AC-US41-01..04 | (Sprint 1 có test đổi mật khẩu của chính mình, không có test quản lý tài khoản của quản trị) | `Backend/src/test/.../service/AccountManageTest.java` (19 test, gồm `AccessDeniedException` thật) |

Số script SQL: **`11` đã dùng** (`SCHEMA_SCRIPTS_S2_E`, chạy sau `_D`). Không có dữ liệu giả mới: `91_` không đổi, tài khoản demo vẫn tạo bằng mã.

### 10.1 Thiết kế và API

- **Vô hiệu hóa lưu ở bảng riêng `account_status`** (tối đa 1 dòng / tài khoản, thiếu dòng = đang hoạt động) vì không được sửa `01_tai_khoan.sql`. KHÔNG dùng cách đặt `locked_until` xa vì `updatePassword` (đặt lại mật khẩu) sẽ vô tình mở khóa tài khoản đã bị vô hiệu hóa.
- **Không có thao tác xóa tài khoản** ở tầng service lẫn DAO (có test dùng phản chiếu kiểm tên phương thức); khóa ngoại `account_status` tới `accounts` cũng cản xóa cứng.
- `AuthService.login`: tài khoản bị vô hiệu hóa đăng nhập đúng mật khẩu vẫn bị từ chối bằng **cùng thông báo chung** của Sprint 1 (không lộ tài khoản có tồn tại hay đã bị vô hiệu hóa), không mở phiên.
- **Bảo vệ quản trị cuối cùng**: `deactivate` từ chối khi đây là Quản trị đang hoạt động cuối cùng (kể cả tự vô hiệu hóa chính mình); `assignRole` (S1) nay cũng đếm theo quản trị đang hoạt động. Dùng `SELECT ... FOR UPDATE` trên các dòng quản trị trước khi đếm (chưa thử trên InnoDB / hai kết nối thật). Tự vô hiệu hóa chính mình vẫn được khi còn quản trị khác đang hoạt động; phiên đang mở của người đó chỉ kết thúc khi họ đăng xuất.
- `AccountService.resetPassword`: kiểm tra bằng `PasswordRules` + ô xác nhận; không đọc / trả về / ghi log mật khẩu cũ (chỉ ghi đè bản băm); gỡ bộ đếm sai và khóa; KHÔNG đổi trạng thái hoạt động (tài khoản đã vô hiệu hóa vẫn bị vô hiệu hóa).
- Quyền: mọi hàm mới yêu cầu `ACCOUNT_MANAGE` (chỉ Quản trị); **không thêm quyền mới** (`PermissionTest` S1 khẳng định tập quyền theo `Permission.values()`). Xem `Ma_Tran_Vai_Tro_S2.md` khối E.
- `changed_at` của bảng trạng thái là giờ của cơ sở dữ liệu (`CURRENT_TIMESTAMP`), không phải đồng hồ giả của kiểm thử, vì `AccountService` không có `Clock` (thêm sẽ phải sửa vùng S1-T02 của `AppContext`).

### 10.2 Sửa trong vùng S1 của khối E

Đã ghi vào bảng chung ở mục 2 (4 dòng đánh dấu "Khối E"): `AuthService.login` (tách vùng S1-T10), hằng trong `AuthService`, dòng `if` của `AccountService.assignRole`, và `AccountsDialog` (chỉ thêm).

### 10.3 Điều chưa làm được / giới hạn của khối E

- **Chưa BUỘC đổi mật khẩu ở lần đăng nhập sau khi quản trị đặt lại mật khẩu** (yêu cầu ghi "nếu thiết kế hiện tại cho phép": thiết kế hiện tại KHÔNG cho phép gọn). Muốn có cần sửa bốn chỗ S1: `Session` (thêm cờ), `AuthService.login` và `changePassword` (đọc / xóa cờ), `LoginFrame` hoặc `App.showMain` (mở hộp thoại đổi mật khẩu bắt buộc), kèm bảng / cột lưu cờ. Không thêm một cờ không được thực thi để tránh cảm giác an toàn giả. Giao diện chỉ nhắc quản trị báo người dùng đổi mật khẩu. Đề xuất để PO quyết định ở `Luu_Y_Cho_PO_S2.md` mục E4.
- Chưa có nhật ký riêng cho việc đặt lại mật khẩu (ai đặt, khi nào); chỉ có người / thời điểm đổi trạng thái hoạt động.
- Phiên đang mở của tài khoản vừa bị vô hiệu hóa không bị đóng ngay (ứng dụng desktop, không có kênh đẩy); chỉ lần đăng nhập sau bị từ chối.
- `AccountsDialog` (phần mới) và `ResetPasswordDialog` **chỉ biên dịch, chưa mở lên bấm thử**. S2-T45 (PO nghiệm thu US-41) là việc của con người, chưa thực hiện.
- `11_trang_thai_tai_khoan.sql` (CHECK, khóa ngoại) và `SELECT ... FOR UPDATE` trên `accounts` chưa chạy trên MySQL 8 thật.
- Không phân trang / lọc danh sách tài khoản (số nhân sự Ban quản trị nhỏ).
<!-- <<< [S2-T37][S2-T38][S2-T39] kết thúc -->

<!-- >>> [S2-T41] bắt đầu: phần ghi chú mã của khối F (kiểm tra từ đầu đến cuối tự động) -->
## 11. Khối F – Kiểm tra từ đầu đến cuối (S2-T41) và số script hiện hành

### 11.1 Số script SQL và danh sách nạp hiện hành (thay cho các câu "số tiếp theo còn trống" của từng khối, vốn đúng tại thời điểm khối đó)

| Script | Khối | Danh sách trong `SchemaLoader` (chạy theo thứ tự này) |
|---|---|---|
| 01-05 | Sprint 1 | `SCHEMA_SCRIPTS` |
| 06, 07 | A | `SCHEMA_SCRIPTS_S2` |
| 08 | B | `SCHEMA_SCRIPTS_S2_B` |
| 09 | C | `SCHEMA_SCRIPTS_S2_C` |
| 10 | D | `SCHEMA_SCRIPTS_S2_D` |
| 11 | E | `SCHEMA_SCRIPTS_S2_E` |
| 90, 91 | dữ liệu giả | `DEMO_SCRIPT`, `DEMO_SCRIPT_S2` (chỉ nạp bởi `loadDemoData`) |

**Số trống tiếp theo: `12`**, đi kèm một danh sách riêng chạy ngay sau `_E` (không thêm vào danh sách của khối trước). Mọi script chạy lại mỗi lần khởi động nên chỉ dùng `CREATE TABLE IF NOT EXISTS` (không `ALTER TABLE ... ADD COLUMN`).

### 11.2 Bài test tích hợp tự động `EndToEndSprint2Test` (S2-T41, phần tự động)

| Mục | Nội dung |
|---|---|
| File | `Backend/src/test/java/vn/bluemoon/service/EndToEndSprint2Test.java` (1 test, 1 kịch bản) |
| Dữ liệu | Bộ dữ liệu trình diễn (`90_` + `91_`) qua `PaymentTestData.demo()`; khoản thu mới "Phí vệ sinh 12/2026" (7.000 đ/m², 5 hộ, tổng 2.773.750 đ) |
| Chỉ gọi | `FeeService`, `ReceivableService`, `PaymentService`, `AccountService`, `AuthService` thật (không đi tắt qua DAO, trừ đếm dòng bằng `TestApp.countRows`) |
| Kịch bản | tạo khoản thu và chặn trùng -> sinh khoản phải thu (kiểm số tiền, diễn giải, sinh lại không trùng) -> đổi đơn giá, hộ thêm sau nhận giá mới, hộ cũ giữ giá cũ -> khoản thu đã dùng không xóa được -> thanh toán một phần -> nộp thừa bị từ chối -> thanh toán đủ -> hủy một thanh toán, trạng thái về Đóng một phần và nợ xuất hiện lại -> nộp bù -> thanh toán đã hủy không sửa / hủy lại -> sửa số tiền, trạng thái đi theo -> biên lai (đã hủy có dấu `ĐÃ HỦY` và lý do; còn hiệu lực có số tiền định dạng VND) -> tổng nợ khớp -> đóng góp tự nguyện không thành nợ -> tạo tài khoản, đặt lại mật khẩu, thanh toán bằng tài khoản đó, vô hiệu hóa, đăng nhập bị từ chối, lịch sử và biên lai còn nguyên |
| Kết quả chạy tự động | xem `Ket_Qua_Kiem_Thu_S2.md` khối F |

**Đây KHÔNG thay thế buổi chạy thử của người** trên giao diện Swing và MySQL thật: bài test không mở màn hình nào, không thử máy in, không thử MySQL. Phiếu ghi kết quả buổi chạy của người nằm ở `Ket_Qua_Kiem_Thu_S2.md` khối F, tất cả ô để trống "CHƯA THỰC HIỆN".

### 11.3 Lỗi tìm thấy bởi bài test này

Chưa tìm thấy lỗi nào: kịch bản chạy xanh từ lần chạy đầu và sau khi thêm bước hộ mới. Lỗi thật duy nhất của đợt này (quản trị đã vô hiệu hóa vẫn bị tính vào "còn ít nhất một quản trị") được tìm thấy khi thiết kế khối E, không phải từ bài test này; xem mục 12.
<!-- <<< [S2-T41] kết thúc -->

<!-- >>> [S2-T42] bắt đầu: ghi chú các sửa của S2-T42 (lỗi tìm thấy và ghi chú đã lỗi thời) -->
## 12. S2-T42 – Sửa lỗi và sửa ghi chú lỗi thời

Đầu vào của T42: kết quả bài test từ đầu đến cuối (không có lỗi, mục 11.3) và việc rà các khối A đến E. Chưa có biên bản rà soát task nào từ người dùng để đối chiếu.

### 12.1 Lỗi thật đã sửa

| Lỗi | Nguyên nhân | Sửa | Test chứng minh |
|---|---|---|---|
| Sau khi vô hiệu hóa quản trị thứ hai, có thể hạ vai trò quản trị duy nhất còn đăng nhập được (hệ thống không còn ai quản lý tài khoản) | `AccountService.assignRole` (S1) đếm mọi tài khoản vai trò ADMIN kể cả đã vô hiệu hóa | `assignRole` dùng `isLastActiveAdmin` (đếm quản trị đang hoạt động, có khóa dòng); dòng `if` mang thẻ `[S2-T38][S2-T42]` trong mã (cùng thẻ với bảng "Sửa trong vùng S1" ở mục 2; trước đây mã ghi `[S2-T38]` còn tài liệu ghi T42, đã thống nhất theo F7) | `AccountManageTest.ac_US41_03_disabled_admin_does_not_count_as_remaining_admin` (thất bại với mã cũ) |

### 12.2 Ghi chú / chú thích lỗi thời đã sửa (KHÔNG đổi hành vi). Mọi mục chạm vùng của khối trước đều chỉ sửa chữ trong chú thích, nằm trong vùng của khối đó (không tạo vùng lồng)

**Quy ước thẻ T42 (thống nhất theo F7):** mọi sửa của T42 (cả các sửa chữ chú thích dưới đây lẫn các sửa HÀNH VI ở mục 13) mà nằm TRONG vùng có sẵn của task gốc (`[S2-T07]`, `[S2-T10]`, `[S2-T19]`...) thì mang thẻ của task gốc, KHÔNG mang thẻ T42, vì tách vùng ra sẽ phải lồng hoặc cắt vùng của task gốc. Người tách bước theo thẻ sẽ gán chúng cho task gốc; mục 13.3 liệt kê từng chỗ để đối chiếu. Thẻ `[S2-T42]` chỉ gắn vào (a) vùng tạo mới cho mã / test / tài liệu / script của T42 và (b) hai vùng nhỏ trong `assignRole` (một vùng mang thêm thẻ `[S2-T38]`).

| File | Vùng / khối bị chạm | Đã sửa gì |
|---|---|---|
| `Backend/.../service/FeeUsageGate.java` | `[S2-T07]` (khối A) | Chú thích "Hiện chưa có bảng nào tham chiếu nên danh sách rỗng" -> đã nối hai cổng `receivables`, `payments` |
| `Backend/.../app/AppContext.java` | `[S2-T07]`, chú thích "ĐIỂM NỐI", `[S2-T10][S2-T13][S2-T15]`, `[S2-T17][S2-T19]` | Chú thích nói "rỗng cho tới khi khối B, C nối", "khối B thêm", "khối C / D thêm service của mình" -> đã nối / không có service mới |
| `Backend/.../db/SchemaLoader.java` | `[S2-T01][S2-T05]`, `[S2-T10]`, `[S2-T17]`, `[S2-T30]` | Javadoc `SCHEMA_SCRIPTS_S2` nói "các khối sau THÊM script vào cuối danh sách này" (SAI, gây lỗi khóa ngoại) -> mỗi khối có danh sách riêng, số trống là 12; bỏ các câu "khối C / D thêm danh sách của mình" |
| `Backend/.../dao/PaymentDao.java` | `[S2-T17]`... (khối C) | Chú thích "khối D thêm hàm của mình" -> hàm sửa / hủy nằm ở `PaymentRevisionDao` |
| `Frontend/.../ui/MainFrame.java` | `[S2-T13][S2-T15]`, `[S2-T18][S2-T24]` | Chú thích "khối C / D thêm màn hình ngay dưới" -> màn hình đã có |
| `Backend/src/test/.../FeeEditTest.java` | `[S2-T08]` (khối A) | Javadoc "chưa có bảng khoản phải thu / thanh toán (khối B, C)" -> đã có, test trên bảng thật ở chỗ khác |
| `Database/91_du_lieu_gia_s2.sql` | không đổi | (đã xem: câu "các khối sau thêm dữ liệu vào cuối file" vẫn đúng, giữ nguyên) |
| `docs/Ghi_Chu_Ma_S2.md` mục 1, 3, 7 và các dòng "số tiếp theo còn trống" | khối A, B, C, D | Điểm nối 1 (cổng rỗng), Điểm nối 2 (thêm script vào `SCHEMA_SCRIPTS_S2`), ba gạch đầu dòng giới hạn AC-US17-01/02/03, giới hạn "chưa có sửa / hủy thanh toán, biên lai" của khối C, và các dòng "số tiếp theo còn trống" -> đã sửa hoặc chú rõ "tại thời điểm khối đó, hiện hành xem mục 11" |
| `docs/Luu_Y_Cho_PO_S2.md` A6 (gạch cuối), A8 | khối A | A8 "chưa có bảng nào tham chiếu" -> đã nối; A6 trả lời bằng B6 |
| `docs/Ket_Qua_Kiem_Thu_S2.md` khối A, khối C | giới hạn | "khi khối B nối bảng thật cần bổ sung test" -> đã bổ sung; "phần sửa / hủy thanh toán thuộc khối D, chưa có" -> khối D đã làm |

### 12.3 Việc chưa sửa vì không phải việc của mã (ghi lại)

- Các điểm "đề xuất, chờ PO" (làm tròn S2-T09, tính lại S2-T29, mẫu biên lai S2-T34, ma trận quyền OQ-04, mục E của khối E) vẫn là đề xuất của người viết mã.
- Mọi test chạy trên H2, chưa chạy trên MySQL 8 thật; giao diện Swing chưa được mở lên bấm thử. Đây là việc của con người (S2-T41 phần có người, S2-T43 đến S2-T45).

### 12.4 Kiểm tra vùng đánh dấu

Script `tools/check_regions.js` (Node.js, chạy độc lập, đã nằm trong repo từ lần sửa sau rà soát Opus, F7) quét toàn bộ `sprint2_code` (trừ `target`) và kiểm tra: mọi `>>> [..]` có `<<<` khớp cùng bộ mã task; không vùng S2 nào nằm trong vùng khác; mỗi task S2-T01..T46 (trừ T09, T21, T29, T34, T41, T43-T46, việc của con người) có ít nhất một vùng. Mã thoát 0 khi không có vi phạm.

**Cách chạy** (từ thư mục `sprint2_code`, cần Node.js): `node tools/check_regions.js` (thêm đường dẫn thư mục gốc làm đối số nếu chạy từ nơi khác: `node tools/check_regions.js D:\Bluemoon_Nhom24\sprint2_code`). Kết quả lần chạy cuối ghi ở `Ket_Qua_Kiem_Thu_S2.md` khối F mục F.3.
<!-- <<< [S2-T42] kết thúc -->

<!-- >>> [S2-T42] bắt đầu: ghi chú các sửa sau lần rà soát độc lập của Opus (F1 đến F8) -->
## 13. Sửa sau review Opus (S2-T42)

Nguồn: báo cáo rà soát độc lập của Opus (tám phát hiện F1 đến F8). Với MỖI phát hiện, người sửa đã đọc lại mã để xác minh trước khi sửa; kết quả xác minh nằm ở cột "Xác minh". Môi trường kiểm thử vẫn là **H2 chế độ MySQL, CHƯA chạy trên MySQL 8 thật** (xem "Chưa kiểm chứng" ở cuối mục).

| # | Mức | Xác minh | Kết luận | Đã sửa thế nào / vì sao không sửa | Test |
|---|---|---|---|---|---|
| F1 | Cao | Đúng: `record`, `edit`, `cancel` và `deactivate` khóa dòng rồi đọc bằng SELECT thường trong giao dịch mặc định (MySQL: REPEATABLE READ). Test hai luồng cũ chỉ xanh vì H2 là READ COMMITTED. Khi thử trả mã về cách cũ, bản mô phỏng "kết nối mặc định REPEATABLE READ" trên H2 tái hiện đúng lỗi nộp gấp đôi (xem cột Test) | **Đã sửa** | `Database.inWriteTransaction` (hàm mới, vùng `[S2-T42]` đặt SAU vùng S1-T39, không sửa dòng S1 nào) đặt `READ COMMITTED` rồi mới tắt autocommit. Đã chuyển sang hàm này: `PaymentService.record` (cả hai nhánh bắt buộc / tự nguyện), `edit`, `cancel`; `AccountService.deactivate`, `reactivate` và `assignRole` (một dòng S1-T46, ghi ở bảng mục 2). Cùng mẫu khác: **không tìm thấy thêm** (`FeeService.update / changeStatus / delete` dùng `findByIdForUpdate` NGAY ĐẦU giao dịch, trước mọi SELECT thường nên ảnh chụp chỉ tạo sau khi đã khóa; các giao dịch Sprint 1 không có mẫu khóa-rồi-đọc). `IllegalStateException("Không sửa / hủy được thanh toán N")` thành `ValidationException` tiếng Việt (khóa `payment`, hàm `changedByAnother`); do đã khóa và đọc lại, hủy đồng thời thật ra rơi vào thông báo "đã bị hủy" sẵn có, nhánh này chỉ còn là phòng thủ nên KHÔNG có test chạm tới | `WriteIsolationTest` (8 test): mức cô lập khi commit của `record / edit / cancel / deactivate / reactivate / assignRole` đều là READ COMMITTED trong khi kết nối mặc định là REPEATABLE READ (driver bao quanh H2, ghi mức cô lập lúc commit); thanh toán đồng thời không nộp vượt; hai quản trị vô hiệu hóa lẫn nhau bị chặn; hủy đồng thời ra thông báo nghiệp vụ. Khi phá mã (trả về `inTransaction` + `currentUnitPrice`) 7 test của hai lớp mới thất bại, gồm cả bản mô phỏng nộp vượt |
| F2 | Trung bình | Đúng: `ReceivableService.generate` gọi `currentUnitPrice` (chọn phiên bản theo đồng hồ máy) trong khi `fees.unit_price` và màn hình luôn hiển thị phiên bản lưu sau cùng; kịch bản đồng hồ lệch tái hiện được ngay trong test có sẵn `effective_from_never_moves_backwards` | **Đã sửa** | `FeePriceVersionDao.lastSaved` (id lớn nhất) và `FeeService.latestUnitPrice(Connection, feeId)`; `generate` dùng hàm này nên đơn giá chụp luôn bằng `fees.unit_price`. `currentUnitPrice` giữ nguyên cho việc tra theo đồng hồ (có chú thích không dùng để sinh) | `ReviewOpusFixesTest.f2_generate_captures_displayed_price_even_when_clock_is_behind` (đồng hồ lệch: giá theo đồng hồ vẫn là 7.000 nhưng khoản phải thu chụp 9.000), `f2_latest_unit_price_equals_fee_unit_price_after_every_change` |
| F3 | Thấp | Đúng: `key()` chỉ `toLowerCase`, không NFC; collation mặc định MySQL 8 (`utf8mb4_0900_ai_ci`) không phân biệt dấu | **Đã sửa (cả hai phần)** | (a) Tên và kỳ khoản thu được đưa về **Unicode NFC** (`collapse` và `key` trong `FeeService`); `ReceivableService.periodKey` dùng chung `FeeService.key`. (b) Cột `name_key`, `period_key` ở `06_khoan_thu.sql` và `period_key` ở `08_khoan_phai_thu.sql` khai báo `COLLATE utf8mb4_bin` để MySQL so theo byte, giống Java (H2 chế độ MySQL chấp nhận cú pháp). Hệ quả: "Quỹ" và "Quy" là HAI khoản khác nhau trên cả hai bên. **Chưa chạy trên MySQL thật** (xem `Luu_Y_Cho_PO_S2.md` A3 và `Ket_Qua_Kiem_Thu_S2.md` khối F mục F.4) | `ReviewOpusFixesTest.f3_*` (3 test: NFD = NFC là trùng; kỳ NFD; Quỹ khác Quy) |
| F4 | Thấp | Đúng: `setStatus` là "SELECT 1 rồi INSERT", `isLastActiveAdmin` thoát sớm cho tài khoản không phải quản trị nên không khóa gì | **Đã sửa** | `AccountStatusDao.lockAccount` (`SELECT id FROM accounts WHERE id = ? FOR UPDATE`). `deactivate` khóa theo MỘT thứ tự: các dòng quản trị theo id (`lockAdmins`) rồi dòng đích; `reactivate` chỉ khóa dòng đích. Người đến sau thấy "đã bị vô hiệu hóa từ trước" / "đang hoạt động" thay vì lỗi trùng khóa chính. Thứ tự khóa cố định nên hai quản trị vô hiệu hóa lẫn nhau không khóa chết. Tài khoản không tồn tại báo `NotFoundException` | `ReviewOpusFixesTest.f4_*` (3 test) |
| F5 | Thấp | Đúng: `accounts.role` không có chỉ mục (`01_tai_khoan.sql`), `lockAdmins` quét bảng | **KHÔNG sửa, ghi giới hạn đã biết** | Không thêm chỉ mục: MySQL 8 không có `CREATE INDEX IF NOT EXISTS`, mà mọi script chạy lại mỗi lần khởi động (chỉ được dùng `CREATE TABLE IF NOT EXISTS`), nên thêm chỉ mục không an toàn trong script 11; sửa script 01 bị cấm. LƯU Ý: sau sửa F4, `deactivate` gọi `lockAdmins` cho MỌI tài khoản đích (không chỉ đích là quản trị) để giữ một thứ tự khóa, nên việc quét khóa này xảy ra ở mọi lần vô hiệu hóa (hiếm, giao dịch ngắn). Giảm nhẹ: giao dịch chạy READ COMMITTED (InnoDB giải phóng khóa các dòng không khớp điều kiện sau khi quét) và rất ngắn; số tài khoản nhỏ. Chưa đo trên InnoDB | (không) |
| F6 | Thấp | Đúng: là câu hỏi cho PO, đã có ở `Luu_Y_Cho_PO_S2.md` mục C6 | **KHÔNG sửa** | Chờ PO trả lời C6 (cho trả nốt khoản phải thu đã sinh của khoản thu đã ngừng áp dụng, hay loại khỏi nợ). Không đổi hành vi | (không) |
| F7 | Thấp | Đúng: dòng `if` của `assignRole` mang thẻ `[S2-T38]` trong mã còn tài liệu ghi T42; kết quả kiểm vùng chỉ ở "báo cáo bàn giao" | **Đã sửa** | (a) Thẻ thống nhất `[S2-T38][S2-T42]` ở cả mã và mục 2, 12.1; quy ước thẻ cho các sửa chữ chú thích ghi ở đầu mục 12.2. (b) Script kiểm tra vùng chép vào `tools/check_regions.js` (Node, chạy độc lập), cách chạy ở mục 12.4; kết quả lần chạy cuối ở `Ket_Qua_Kiem_Thu_S2.md` F.3. Chạy lại: 0 vi phạm khớp cặp / lồng vùng, mọi task cần có đều có vùng | `node tools/check_regions.js` |
| F8 | Thấp | Đúng: hai file chỉ khác bản Sprint 1 ở kết thúc dòng (CRLF sang LF) | **Đã sửa** | `AppContext.java` và `MainFrame.java` trả về CRLF (toàn file). Kiểm tra bằng `diff` thô với `sprint1_code`: `AppContext.java` không còn dòng nào bị xóa/đổi; `MainFrame.java` chỉ còn hai dòng placeholder đã ghi ở mục 2. Đã quét mọi file chung của hai thư mục: không còn file nào khác khác kết thúc dòng | `diff` thô (xem trên) |

### 13.1 Thứ tự khóa (để người sau thêm mã không gây khóa chết)

- Thanh toán: khoản phải thu (`PaymentDao.lockReceivable`) rồi dòng thanh toán (`PaymentRevisionDao.lockPayment`); không đổi.
- Tài khoản: các dòng quản trị theo id (`AccountStatusDao.lockAdmins`) rồi dòng tài khoản đích (`lockAccount`). `assignRole` khóa quản trị (theo id) trong `isLastActiveAdmin`; `reactivate` chỉ khóa dòng đích.
- Mọi giao dịch có mẫu "khóa rồi đọc để quyết định" của Sprint 2 phải dùng `Database.inWriteTransaction`; dùng `inTransaction` (mặc định của DB) sẽ làm hỏng mẫu này trên MySQL.

### 13.2 Chưa kiểm chứng (đừng coi là đã xong)

- **Tính đúng của F1 trên MySQL 8 (InnoDB) thật CHƯA được chạy.** Trên H2 chỉ chứng minh được: (1) giao dịch ghi được đặt READ COMMITTED khi kết nối mặc định là REPEATABLE READ, (2) với kết nối mặc định REPEATABLE READ, các kịch bản đồng thời không còn nộp vượt / để hết quản trị. Ngữ nghĩa khóa và ảnh chụp của H2 không giống hệt InnoDB. Cần chạy kịch bản tương tự `WriteIsolationTest` (hai kết nối thật, thanh toán đồng thời và vô hiệu hóa lẫn nhau) trên MySQL trước khi nghiệm thu. READ COMMITTED trên MySQL còn yêu cầu `binlog_format=ROW` (mặc định của MySQL 8; nếu máy chủ đặt `STATEMENT` thì giao dịch bị từ chối).
- Chưa chạy `06_khoan_thu.sql` và `08_khoan_phai_thu.sql` với `COLLATE utf8mb4_bin` trên MySQL thật; chưa kiểm khóa UNIQUE với khóa dài 1.600 byte (nhỏ hơn giới hạn 3.072 byte của InnoDB).
- Cơ sở dữ liệu MySQL đã tạo từ trước bằng bản `06_`/`08_` cũ (nếu có) KHÔNG tự đổi collation (script dùng `CREATE TABLE IF NOT EXISTS`); cần tạo lại bảng hoặc `ALTER TABLE` bằng tay. Hiện chưa có CSDL MySQL thật nào được tạo từ mã Sprint 2.
- READ COMMITTED mô phỏng trên H2 khác InnoDB ở chi tiết: khi thử phá mã, H2 REPEATABLE READ báo lỗi xung đột ghi (`DataAccessException`) ở thao tác hủy đồng thời, còn InnoDB sẽ trả 0 dòng; hai bên cùng "sai" với mã cũ nhưng không giống hệt nhau.

### 13.3 Thẻ thực tế trong mã của từng thay đổi (để người tách bước theo thẻ không gán nhầm sang T42)

Các thay đổi dưới đây là việc của T42 nhưng nằm trong vùng của task gốc nên mang thẻ của task gốc (quy ước ở đầu mục 12.2):

| Thay đổi | File | Thẻ thực tế trong mã |
|---|---|---|
| `inWriteTransaction`, `WRITE_ISOLATION` | `Backend/.../db/Database.java` | `[S2-T42]` (vùng mới, sau `[S1-T39]`) |
| `record` dùng `inWriteTransaction` | `Backend/.../service/PaymentService.java` | `[S2-T19][S2-T26]` |
| `edit`, `cancel`, `lockAndReload`, `changedByAnother` | `PaymentService.java` | `[S2-T30][S2-T31][S2-T32]` |
| `deactivate`, `reactivate` | `Backend/.../service/AccountService.java` | `[S2-T37][S2-T38]` |
| `assignRole` (dòng `if`; dòng mở giao dịch) | `AccountService.java` | `[S2-T38][S2-T42]`; `[S2-T42]` |
| `lockAccount` | `Backend/.../dao/AccountStatusDao.java` | `[S2-T38][S2-T39]` |
| `lastSaved`; `latestUnitPrice` | `Backend/.../dao/FeePriceVersionDao.java`; `Backend/.../service/FeeService.java` | `[S2-T05]` |
| Dùng `latestUnitPrice` khi sinh; `periodKey` dùng chung `FeeService.key` | `Backend/.../service/ReceivableService.java` | `[S2-T11][S2-T12][S2-T13]` |
| `collapse` / `key` chuẩn hóa NFC | `FeeService.java` | `[S2-T03]` |
| `COLLATE utf8mb4_bin` (và dòng chú thích) | `Database/06_khoan_thu.sql`; `Database/08_khoan_phai_thu.sql` | `[S2-T01]`; `[S2-T10]` |
| `WriteIsolationTest`, `ReviewOpusFixesTest` | `Backend/src/test/.../service/` | `[S2-T42]` |
| `tools/check_regions.js` | `tools/` | `[S2-T42]` |
| Mục 13 này, các câu sửa ở mục 12.2 / 12.4, mục 1 (API `latestUnitPrice`), mục 3 | `docs/Ghi_Chu_Ma_S2.md` | `[S2-T42]` (mục 13); các câu còn lại nằm trong vùng khối gốc |
| Đoạn A3 bổ sung; mục F.1, F.3, F.4; dòng ghi chú khối E | `docs/Luu_Y_Cho_PO_S2.md`; `docs/Ket_Qua_Kiem_Thu_S2.md` | vùng khối gốc (A3: `[S2-T01]...`); F.x: `[S2-T41][S2-T42]`; khối E: `[S2-T40]` |

### 13.4 Số liệu sau đợt sửa và danh sách file

- `./mvnw -q -B clean test` (từ `sprint2_code`): **248 test, 0 thất bại, 0 lỗi, 0 bỏ qua, 28 lớp** (232 trước đó + 16 test mới), đếm từ `Backend/target/surefire-reports/*.txt`. Chỉ chạy trên H2.
- `node tools/check_regions.js`: **189 file, 195 vùng S2, 224 vùng S1, 0 vi phạm khớp cặp / lồng vùng, không task nào cần có vùng mà thiếu**.
- Kết thúc dòng: không có file nào trộn CRLF và LF; `AppContext.java` và `MainFrame.java` khớp bản Sprint 1; không còn chuỗi ký tự tổ hợp (NFD) trong `Database/*.sql` (khóa so trùng so theo byte nên cần NFC).
- File MỚI: `Backend/src/test/java/vn/bluemoon/service/WriteIsolationTest.java`, `ReviewOpusFixesTest.java`, `tools/check_regions.js`.
- File SỬA: `Backend/.../db/Database.java`, `service/PaymentService.java`, `service/AccountService.java`, `service/FeeService.java`, `service/ReceivableService.java`, `dao/AccountStatusDao.java`, `dao/FeePriceVersionDao.java`, `app/AppContext.java` (chỉ đổi kết thúc dòng), `Frontend/.../ui/MainFrame.java` (chỉ đổi kết thúc dòng), `Database/06_khoan_thu.sql`, `Database/08_khoan_phai_thu.sql`, `docs/Ghi_Chu_Ma_S2.md`, `docs/Ket_Qua_Kiem_Thu_S2.md`, `docs/Luu_Y_Cho_PO_S2.md`.
<!-- <<< [S2-T42] kết thúc -->
