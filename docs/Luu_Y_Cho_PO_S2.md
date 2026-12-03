# Các điểm cần PO quyết định – Sprint 2 – BẢN NHÁP

> Đề xuất do người viết mã soạn. **Chưa được Product Owner (Thanh Tuấn) xác nhận.** Mọi giá trị "mặc định đã chọn" dưới đây chỉ là ĐỀ XUẤT để mã chạy được;
> khi PO đổi ý chỉ cần sửa ở chỗ được nêu. Các khối việc sau của Sprint 2 **nối thêm phần của mình vào cuối file**, mỗi khối một vùng đánh dấu riêng.

<!-- >>> [S2-T01][S2-T03][S2-T05][S2-T07] bắt đầu: điểm cần PO quyết định của khối A (khoản thu) -->
## Khối A – Khoản thu (US-16, US-17)

### A1. Khoản tự nguyện có được nhập số tiền gợi ý không? (AC-US16-03)
Đã chọn: khoản tự nguyện **không có** đơn giá / số tiền cố định; nếu người dùng nhập đơn giá cho khoản tự nguyện thì bị từ chối (báo lỗi thay vì âm thầm bỏ qua).
Phương án khác: cho nhập "số tiền gợi ý" không bắt buộc. Nơi sửa: `FeeService.validateNew`, `FeeService.update`, ràng buộc `ck_fees_voluntary` trong `Database/06_khoan_thu.sql`.

### A2. Khoản bắt buộc có "cách tính" (theo m² hay cố định mỗi hộ)
User story chỉ nói "đơn giá hoặc số tiền", còn AC-US19-01 nói "tính theo m²". Đã thêm cột `calc_basis`: `PER_M2` (diện tích × đơn giá) hoặc `FIXED` (số tiền cố định mỗi hộ),
bắt buộc với khoản bắt buộc. PO xác nhận có cần loại `FIXED` (ví dụ phí gửi xe) hay chỉ tính theo m².

### A3. "Trùng khoản thu" = cùng tên + cùng kỳ (AC-US16-04)
Đã chọn: so sánh **không phân biệt hoa thường và khoảng trắng thừa** ("Phí quản lý" = "phí  QUẢN LÝ"), áp dụng cả giữa khoản bắt buộc và tự nguyện, và **khoản đã ngừng áp dụng vẫn tính là trùng**.
Kỳ là văn bản tự do (ví dụ `11/2026`, `Đợt Tết 2027`), không phải ngày; "11/2026" và "11-2026" được coi là hai kỳ khác nhau.
Chưa kiểm tra trên MySQL thật: collation mặc định của MySQL (`ai_ci`) còn coi "Phi" và "Phí" là một, trong khi kiểm tra bằng Java và H2 thì không; khi chạy MySQL, ràng buộc UNIQUE sẽ chặn thêm trường hợp khác dấu. (Câu này là trước khi sửa F3; xem đoạn "[S2-T42, sửa sau rà soát Opus F3]" ngay dưới: cột khóa nay dùng `utf8mb4_bin` nên "Phi" và "Phí" là hai khoản khác nhau ở cả Java lẫn MySQL.)
[S2-T42, sửa sau rà soát Opus F3] Đã xử lý hai phần: (1) tên và kỳ được đưa về Unicode NFC trước khi so trùng và lưu, nên "Phí" gõ bằng bộ gõ tổ hợp (NFD) vẫn bị coi là trùng với "Phí" dựng sẵn (NFC); (2) cột `name_key` / `period_key` khai báo `COLLATE utf8mb4_bin` để MySQL so theo byte giống Java: "Quỹ ..." và "Quy ..." là HAI khoản khác nhau trên cả hai bên (đề xuất, chờ PO: nếu PO muốn coi chúng là trùng thì phải bỏ phân biệt dấu ở cả Java lẫn CSDL). **RỦI RO CẦN CHẠY THỬ TRÊN MySQL THẬT**: cú pháp `COLLATE` trong `CREATE TABLE` mới chạy trên H2 (chế độ MySQL); việc UNIQUE trên MySQL chặn đúng và không chặn thừa chưa được kiểm chứng; bảng đã tạo từ bản script cũ không tự đổi collation (xem `Ghi_Chu_Ma_S2.md` mục 13.2).

### A4. Cách nhập số tiền
Đã chọn: dấu chấm đứng trước đúng 3 chữ số là ngăn nghìn ("7.000" = 7000), dấu phẩy là thập phân ("7000,5"), chấp nhận hậu tố "đ", "vnd". Chuỗi mơ hồ như "7,500" bị từ chối.
Tối đa 1.000.000.000 đ cho một đơn giá. **Khác với ô diện tích của Sprint 1** (ở đó dấu chấm là thập phân). Nơi sửa: `Money.parsePositive`.
Đơn giá lưu `DECIMAL(15,2)` (cho phép tối đa 2 chữ số thập phân); quy tắc làm tròn VND khi nhân với diện tích là việc của S2-T09 / khối B, chưa chốt.

### A5. Hạn nộp bắt buộc cho cả khoản tự nguyện
Đã chọn: hạn nộp luôn bắt buộc (khớp user story). Khoản đóng góp tự nguyện kéo dài không có hạn cố định thì cần PO cho phép bỏ trống.

### A6. Sửa khoản thu (AC-US17-01)
- Đã chọn: chỉ đổi được **đơn giá** (khoản bắt buộc) và **hạn nộp**. Tên, loại, kỳ, cách tính **không đổi** sau khi tạo (đã dùng để chống trùng và sinh khoản phải thu). Muốn đổi thì ngừng áp dụng khoản cũ và tạo khoản mới.
- Đã chọn: **không sửa được khoản thu đã ngừng áp dụng**; phải "Áp dụng lại" trước.
- Đổi hạn nộp **không** ảnh hưởng khoản phải thu đã sinh? [S2-T42 sửa] Khối B đã trả lời ở mục B6: khoản phải thu KHÔNG sao chép hạn nộp, hạn nộp đọc từ khoản thu nên đổi hạn nộp có hiệu lực với cả khoản phải thu đã sinh (chờ PO xác nhận).

### A7. Ngừng áp dụng có hoàn tác được không (AC-US17-02/03)
User story chỉ nói "ngừng áp dụng". Đã thêm **"Áp dụng lại"** để hoàn tác nhầm lẫn (đề xuất). Nếu PO muốn ngừng áp dụng là vĩnh viễn, bỏ `FeeService.reactivate` và nút trên `FeePanel`.

### A8. Xóa khoản thu
Khoản thu **chưa dùng** xóa được (kèm các phiên bản đơn giá của nó); khoản **đã dùng** (có khoản phải thu hoặc thanh toán) chỉ ngừng áp dụng. [S2-T42 sửa] Khối B và C đã nối cổng `FeeUsageGate` cho bảng khoản phải thu và bảng thanh toán nên "đã dùng" nay đúng (có test trên bảng thật; xem `Ghi_Chu_Ma_S2.md` Điểm nối 1). Bảng nào về sau tham chiếu khoản thu phải nối thêm một cổng; nếu quên, khóa ngoại vẫn chặn xóa nhưng người dùng chỉ thấy lỗi kỹ thuật chung.

### A9. Phiên bản đơn giá (S2-T05)
Đã chọn: mỗi lần đổi giá ghi thêm một phiên bản có hiệu lực **từ thời điểm lưu** (giờ máy chủ, làm tròn xuống giây). Không hỗ trợ "đặt trước giá mới có hiệu lực từ ngày mai / kỳ sau".
Khoản phải thu sinh sau thời điểm đó dùng giá mới; khoản đã sinh giữ nguyên vì khối B **sao chép** đơn giá vào khoản phải thu. Nếu PO cần giá có hiệu lực theo kỳ thu (không theo giờ lưu), phải đổi quy tắc này.

### A10. Chưa kiểm thử trên MySQL thật và giao diện chưa chạy thử bằng tay
Mọi test của khối A chạy trên H2 chế độ MySQL. Các màn hình `FeePanel`, `FeeFormDialog`, `FeeEditDialog` mới được biên dịch, **chưa ai mở lên bấm thử**. Việc nghiệm thu US-16/US-17 (S2-T43) và kiểm tra từ đầu đến cuối (S2-T41) là việc của con người, **chưa thực hiện**.
<!-- <<< [S2-T01][S2-T03][S2-T05][S2-T07] kết thúc -->

<!-- >>> [S2-T09][S2-T10][S2-T11][S2-T12][S2-T13][S2-T15] bắt đầu: điểm cần PO quyết định của khối B (khoản phải thu, diễn giải) -->
## Khối B – Khoản phải thu và diễn giải cách tính (US-19, US-20)

### B1. Quy tắc làm tròn VND (S2-T09) – ĐỀ XUẤT, CHỜ PO CHỐT
**Việc thống nhất với PO chưa được thực hiện** (S2-T09 là việc của con người, chờ Thanh Tuấn). Dưới đây chỉ là đề xuất của người viết mã để mã chạy được; không phải quyết định đã chốt.

Đề xuất mặc định: **làm tròn về đồng nguyên (VND không có phần lẻ), kiểu HALF_UP (từ 0,5 đồng trở lên thì lên), làm tròn MỘT lần ở kết quả cuối** (diện tích × đơn giá giữ nguyên độ chính xác, sau đó mới làm tròn; không làm tròn từng bước).
Ví dụ: 72,50 m² × 6.543,21 đ = 474.382,725 đ → **474.383 đ**.

| Lựa chọn | Tên trong mã | Ví dụ 474.382,725 đ |
|---|---|---|
| Đề xuất mặc định: về đồng nguyên, từ 0,5 trở lên thì lên | `VND_HALF_UP` | 474.383 đ |
| Về đồng nguyên, đúng 0,5 thì về số chẵn | `VND_HALF_EVEN` | 474.383 đ (đúng 2,5 đ thì 2 đ) |
| Bỏ phần lẻ | `VND_DOWN` | 474.382 đ |
| Có phần lẻ thì lên | `VND_UP` | 474.383 đ |
| Lựa chọn khác chưa cài: làm tròn đến hàng trăm / nghìn đồng | (chưa có) | cần thêm một hằng số vào `RoundingRule` |

Nơi đổi (MỘT chỗ): `ReceivableCalculator.DEFAULT_ROUNDING` (chọn quy tắc cho các khoản phải thu sinh MỚI); các quy tắc nằm ở `model/RoundingRule`.
Mỗi khoản phải thu **lưu tên quy tắc đã dùng** (cột `rounding_rule`) nên đổi mặc định không làm đổi các khoản đã sinh, và màn hình diễn giải vẫn cho biết khoản đó làm tròn theo quy tắc nào.
Câu hỏi cho PO: (1) chọn quy tắc nào; (2) có làm tròn đến hàng trăm / nghìn đồng không; (3) tổng các khoản của nhiều hộ có cần khớp với tổng chưa làm tròn không (đề xuất hiện tại: không, mỗi hộ làm tròn riêng).

### B2. "Kỳ" của khoản phải thu lấy từ khoản thu
AC-US19 nói "sinh khoản phải thu cho một kỳ". Vì mỗi khoản thu (khối A) đã có đúng một kỳ / đợt (tên + kỳ là duy nhất), màn hình sinh **chỉ cho chọn khoản thu**; kỳ hiển thị bên cạnh và được chép vào khoản phải thu (`period_label`, `period_key`), không nhập riêng.
Ràng buộc chống trùng: `UNIQUE (hộ, khoản thu, kỳ)`. Nếu PO muốn một khoản thu dùng cho nhiều kỳ (ví dụ "Phí quản lý" thu mỗi tháng), phải đổi thiết kế khối A (bỏ kỳ khỏi khoản thu) và màn hình sinh.

### B3. Khoản thu nào sinh được khoản phải thu
- **Bắt buộc, tính theo m²** (`PER_M2`): diện tích × đơn giá (AC-US19-01).
- **Bắt buộc, cố định mỗi hộ** (`FIXED`, ví dụ phí gửi xe): đã cài (đề xuất): mỗi hộ nhận đúng số tiền cố định, **diện tích không tham gia nên không bị bỏ qua dù hộ chưa có diện tích** và không được chụp vào khoản phải thu. PO xác nhận loại này còn dùng không (xem A2); nếu chỉ tính theo m² thì bỏ nhánh `FIXED`.
- **Tự nguyện**: **bị từ chối** (không phải khoản nợ, US-21). Khoản đã ngừng áp dụng cũng bị từ chối (AC-US17-03).
- Mọi hộ trong bảng hộ gia đình đều được sinh (hộ chưa có trạng thái "đã chuyển đi" nào). PO xác nhận có hộ nào cần loại trừ không (ví dụ căn hộ đang trống).

### B4. Sinh lại khi đã có một phần
Đã chọn: sinh lại **chỉ tạo phần còn thiếu** (ví dụ hộ mới thêm, hộ vừa sửa diện tích); các hộ đã có được **giữ nguyên giá trị đã chụp** dù đơn giá đã đổi, và kết quả liệt kê các hộ "đã tồn tại". Nếu tất cả đã tồn tại thì không tạo gì và thông báo "đã tồn tại" (AC-US19-02).
**Chưa có chức năng sửa hoặc hủy một khoản phải thu đã sinh sai** (ví dụ sinh với diện tích nhập nhầm): khoản phải thu không có thao tác sửa / xóa. PO cần cho biết có muốn bổ sung "hủy và sinh lại" (kèm lý do, chỉ khi chưa có thanh toán) hay không. Đây là điểm chưa nằm trong task Sprint 2.

### B5. Hộ có diện tích không hợp lệ (AC-US19-03)
Với lược đồ Sprint 1, bảng hộ gia đình có `area_m2 NOT NULL` và `CHECK (area_m2 > 0)`, nên **hiện không thể có** hộ thiếu hoặc bằng 0 diện tích. Mã vẫn bỏ qua và cảnh báo các hộ như vậy (phòng thủ cho dữ liệu cũ nhập trực tiếp vào CSDL hoặc nếu sau này nới ràng buộc).
Test AC-US19-03 chạy trên bộ dữ liệu trình diễn **sau khi nới ràng buộc ngay trong test trên H2** (`ALTER TABLE`, không nằm trong script `Database/`) để mô phỏng. Ngoài ra, hộ có diện tích dương nhưng số tiền sau làm tròn bằng 0 (ví dụ 0,01 m² × 49 đ) cũng bị bỏ qua và nêu lý do, không ghi khoản 0 đồng.

### B6. Hạn nộp trên khoản phải thu (trả lời câu hỏi ở A6)
Đã chọn: khoản phải thu **không sao chép hạn nộp**; hạn nộp đọc từ khoản thu, nên đổi hạn nộp của khoản thu có hiệu lực với cả khoản phải thu đã sinh. Chỉ **diện tích, đơn giá, quy tắc làm tròn và kỳ** được chụp lại. PO xác nhận; nếu hạn nộp phải giữ nguyên theo lúc sinh thì thêm cột `due_date` vào `receivables` và chép lúc sinh.

### B7. Quyền
Sinh khoản phải thu dùng `FEE_EDIT` (chỉ Quản trị); xem danh sách và diễn giải cách tính dùng `FEE_VIEW` (Quản trị và Thủ quỹ; Thủ quỹ là người dùng của US-20). Không thêm quyền mới. Xem `Ma_Tran_Vai_Tro_S2.md`.

### B8. Chưa kiểm thử trên MySQL thật, giao diện chưa chạy thử bằng tay
Test của khối B chạy trên H2 chế độ MySQL. Script `08_khoan_phai_thu.sql` (ràng buộc CHECK, UNIQUE, khóa ngoại, `DECIMAL(17,2)`) và dòng INSERT ... SELECT trong `91_du_lieu_gia_s2.sql` (dùng `ROUND(..., 0)`, `CROSS JOIN`) chưa chạy trên MySQL 8.
Màn hình `ReceivablePanel`, `ReceivableGenerateDialog`, `ReceivableExplainDialog` mới được biên dịch; riêng `ReceivablePanel` đã được dựng và nạp dữ liệu trình diễn thử ở chế độ không giao diện (5 dòng), hai hộp thoại **chưa được mở lên**. Nghiệm thu PO (S2-T43) và kiểm tra từ đầu đến cuối (S2-T41) là việc của con người, **chưa thực hiện**.
<!-- <<< [S2-T09][S2-T10][S2-T11][S2-T12][S2-T13][S2-T15] kết thúc -->

<!-- >>> [S2-T17][S2-T19][S2-T21][S2-T23][S2-T26][S2-T27] bắt đầu: điểm cần PO quyết định của khối C (thanh toán, thanh toán một phần, khoản tự nguyện) -->
## Khối C – Thanh toán (US-21, US-22, US-23)

### C1. Nộp thừa và nộp trước (OQ-05) – ĐỀ XUẤT, chờ PO
Đã chọn (đúng chính sách đề xuất trong AC-US23-03): với khoản BẮT BUỘC, **từ chối** thanh toán lớn hơn số còn lại, thông báo nêu số còn lại; khoản đã đóng đủ không nhận thêm. Không có "tiền thừa chuyển sang kỳ sau", không nhận trước khi chưa có khoản phải thu (phải sinh khoản phải thu trước, thông báo nói rõ).
Nơi sửa nếu PO chọn khác: `PaymentService.recordMandatory`. Câu hỏi: hộ nộp dư có được ghi nhận phần thừa như số dư để trừ kỳ sau không?

### C2. Hình thức thanh toán
Đã chọn danh sách: **Tiền mặt, Chuyển khoản, Khác** (`PaymentMethod`, ràng buộc `ck_payments_method` trong `09_thanh_toan.sql`). Mặc định điền sẵn là Tiền mặt. PO xác nhận danh sách (có cần "Quẹt thẻ", "Ví điện tử" không, có cần mã giao dịch / số tham chiếu không; hiện KHÔNG lưu mã giao dịch).

### C3. Ngày nộp
Đã chọn: ngày nộp **bắt buộc**, định dạng dd/MM/yyyy, không trước năm 1900, **không được ở tương lai** so với ngày hôm nay (chống gõ nhầm). Ngày nộp quá khứ (ghi bù) được. PO xác nhận có cho phép ghi nhận ngày tương lai (hẹn nộp) và giới hạn ghi bù bao lâu không.

### C4. Số tiền phải là đồng nguyên
Đã chọn: số tiền thanh toán phải là **số đồng nguyên** ("1.000,5" bị từ chối) vì số phải đóng đã được làm tròn về đồng (B1) và VND không có đơn vị nhỏ hơn. Cùng quy ước nhập như `Money.parsePositive` (A4); trần 1.000.000.000 đ cho một lần nộp (cùng trần với đơn giá). Nơi sửa: `PaymentService.parseAmount`.

### C5. Khoản thu tự nguyện (US-21, S2-T26) – lựa chọn thiết kế
Đóng góp tự nguyện lưu **trong cùng bảng `payments`**, tham chiếu trực tiếp (hộ, khoản thu), `receivable_id = NULL`, không so với số phải đóng, số tiền dương bất kỳ (đồng nguyên, tối đa 1 tỷ). Một hộ đóng góp nhiều lần cho cùng một đợt được. Hộ chưa đóng góp không xuất hiện trong danh sách chưa đóng, không có khoản nợ. Khoản tự nguyện đã có đóng góp không xóa được (chỉ ngừng áp dụng); đã ngừng áp dụng thì không nhận đóng góp mới (AC-US17-03).
Câu hỏi cho PO: (1) có cần giới hạn số tiền tối thiểu/tối đa cho một lần đóng góp không (hiện chỉ cần > 0 và ≤ 1 tỷ đồng); (2) đóng góp ẩn danh / không qua hộ có cần không (hiện bắt buộc chọn hộ); (3) liên quan A5: khoản tự nguyện luôn có hạn nộp, nhưng quá hạn **không** làm hộ thành "chưa đóng".

### C6. Nợ của khoản thu đã ngừng áp dụng
Đã chọn: khoản phải thu đã sinh vẫn tính là **nợ** (xuất hiện trong `outstandingDues`) dù khoản thu sau đó bị ngừng áp dụng; ngừng áp dụng chỉ chặn sinh thêm và ghi thanh toán mới (AC-US17-03), nên hộ còn nợ khoản đã ngừng sẽ không thanh toán thêm được cho tới khi áp dụng lại. PO xác nhận: ngừng áp dụng có nghĩa là miễn nợ phần còn lại không? Nơi sửa: `PaymentDao.outstanding` (thêm điều kiện `fee_status`).

### C7. Ai ghi nhận thanh toán
Dùng quyền `PAYMENT_RECORD` có sẵn: Thủ quỹ và Quản trị đều ghi nhận được; Thủ quỹ xem được số dư và nợ (`FEE_VIEW`). Không thêm quyền. Chờ PO (OQ-04). Xem `Ma_Tran_Vai_Tro_S2.md`.

### C8. Ghi chú MẪU – đo số bước ghi nhận một thanh toán (S2-T21, NFR-007.4) – **CHƯA THỰC HIỆN, chờ người phụ trách**
**Không có số liệu đo ở đây.** Dưới đây chỉ là số bước **ƯỚC TÍNH THEO THIẾT KẾ giao diện** (người viết mã đếm trên bản vẽ màn hình, không có người nào đã thao tác thật). Phải được thay bằng số đo thật trước khi dùng cho nghiệm thu AC-US22-04 / S2-T44.

Kịch bản chuẩn của AC-US22-04: một thanh toán cho một hộ ("chọn hộ, chọn khoản thu, nhập số tiền, xác nhận"; mục tiêu đề xuất ≤ 5 bước chính, chưa chốt).

| Bước (theo thiết kế) | Thao tác | Kịch bản "đóng đủ" | Kịch bản "nộp một phần" |
|---|---|:-:|:-:|
| 0 | Vào menu Chức năng > Thanh toán | (điều hướng, không tính vào bước chính) | (điều hướng) |
| 1 | Bấm "Ghi nhận thanh toán..." | 1 | 1 |
| 2 | Chọn hộ trong ô Hộ gia đình | 2 | 2 |
| 3 | Chọn khoản thu (hệ thống điền sẵn số tiền còn lại, ngày hôm nay, tiền mặt) | 3 | 3 |
| 4 | Nhập số tiền khác số còn lại | bỏ qua | 4 |
| 5 | Bấm "Lưu thanh toán" | 4 | 5 |
| (6) | Đóng hộp thông báo kết quả | (không tính) | (không tính) |
| **Tổng ước tính theo thiết kế** | | **4 bước chính** | **5 bước chính** |

Cải tiến theo thiết kế đã đưa vào (để giữ ≤ 5): số tiền điền sẵn bằng số còn lại; ngày điền sẵn hôm nay; hình thức điền sẵn tiền mặt; chọn sẵn một dòng ở màn hình Thanh toán rồi bấm nút thì hộ và khoản thu đã chọn sẵn (còn 2 bước chính: bấm nút, bấm Lưu, với trường hợp đóng đủ). Nếu tính cả điều hướng menu và đóng hộp thông báo thì thêm 2 thao tác, và có thể vượt 5; PO cần chốt cách đếm.

Phiếu ghi kết quả đo thật (để người đo điền; **tất cả còn trống**):

| Trường | Giá trị |
|---|---|
| Người đo | CHƯA THỰC HIỆN |
| Ngày đo | CHƯA THỰC HIỆN |
| Người thao tác (không phải lập trình viên) | CHƯA THỰC HIỆN |
| Số lần thử | CHƯA THỰC HIỆN |
| Số bước chính đếm được (đóng đủ / một phần) | CHƯA THỰC HIỆN |
| Kết luận so với mục tiêu 5 bước | CHƯA THỰC HIỆN |
| Cải tiến đề xuất sau khi đo | CHƯA THỰC HIỆN |

Test JUnit `PaymentRecordTest.ac_US22_04_*` chỉ chứng minh luồng chọn hộ + chọn khoản thu + xác nhận chạy được nhờ gợi ý điền sẵn; **không** đo số bước và **không** thay thế phép đo này.

### C9. Chưa kiểm thử trên MySQL thật và giao diện chưa chạy thử bằng tay
Test của khối C chạy trên H2 chế độ MySQL. `09_thanh_toan.sql` (CHECK, ba khóa ngoại), dữ liệu giả thanh toán trong `91_` và `SELECT ... FOR UPDATE` chưa chạy trên MySQL 8. `PaymentFormDialog` chưa được mở lên; `PaymentPanel` và `ReceivablePanel` chỉ được dựng thử ở chế độ không giao diện. Nghiệm thu PO (S2-T44) và kiểm tra từ đầu đến cuối (S2-T41) là việc của con người, **chưa thực hiện**.
<!-- <<< [S2-T17][S2-T19][S2-T21][S2-T23][S2-T26][S2-T27] kết thúc -->

<!-- >>> [S2-T29][S2-T30][S2-T31][S2-T34][S2-T35] bắt đầu: điểm cần PO quyết định của khối D (sửa / hủy thanh toán, biên lai) -->
## Khối D – Sửa / hủy thanh toán và biên lai (US-25, US-26)

> **Tình trạng chung: CHƯA CÓ QUYẾT ĐỊNH NÀO CỦA PO.** Việc thống nhất với PO (S2-T29, S2-T34) **chưa thực hiện**. Mọi mục dưới đây là ĐỀ XUẤT của người viết mã, đánh dấu "đề xuất, chờ PO chốt".

### D1. Sửa / hủy thanh toán làm thay đổi trạng thái khoản thu thế nào (S2-T29, OQ-14) – ĐỀ XUẤT, CHỜ PO CHỐT
Câu hỏi gốc (OQ-14): khi hủy giao dịch, các kỳ đã tính trước đó được tính lại như thế nào?

**Đề xuất mặc định (đã hiện thực, khớp AC-US26-04):** trạng thái đóng phí (Chưa đóng / Đóng một phần / Đã đóng) **luôn được tính lại từ tổng các thanh toán còn hiệu lực (ACTIVE)**; không lưu thành cột nào.
- Hủy một thanh toán: số tiền đó không còn được cộng; khoản thu có thể quay về Đóng một phần hoặc Chưa đóng; số tiền thanh toán bị hủy được trả lại vào số còn lại nên hộ có thể nộp bù (đến đúng số còn lại, không hơn).
- Sửa số tiền: trạng thái đi theo tổng mới; không được làm tổng vượt số phải đóng (thông báo nêu số tối đa).
- Số phải đóng (`amount_due`) của khoản phải thu **không đổi** khi sửa / hủy thanh toán (đổi diện tích, đơn giá nằm ngoài US-26).
- Thanh toán đã hủy là **bản ghi cuối cùng**: không sửa, không hủy lại, không khôi phục. Nếu hủy nhầm thì ghi nhận thanh toán mới.

**Phương án khác cho PO cân nhắc (do người viết mã đề xuất thêm, không phải yêu cầu):** `BLOCK_WHEN_SETTLED`, không cho sửa / hủy thanh toán của khoản đã **Đã đóng** (coi như chốt sổ). Chưa phải mặc định.

Nơi đổi: **MỘT chỗ** là hằng số `PaymentService.DEFAULT_RECALCULATION_RULE` (kiểu `StatusRecalculationRule`); `edit` và `cancel` đọc quy tắc này mỗi lần chạy. Có test cho cả hai phương án.

Câu hỏi cho PO: (1) hủy thanh toán của khoản đã đóng đủ có cần thêm bước xác nhận hoặc quyền cao hơn (Quản trị) không? (2) có cho khôi phục thanh toán đã hủy không? (3) có giới hạn thời gian được sửa / hủy (ví dụ trong cùng kỳ) không? Hiện không giới hạn.

### D2. Mẫu biên lai (S2-T34, OQ-06) – ĐỀ XUẤT MẪU, CHỜ PO CHỐT
**Chưa có mẫu chính thức** (OQ-06). Mẫu dưới đây do người viết mã đề xuất để có thứ in được; dựng bởi `PaymentReceipt` (một chỗ), đổi mẫu chỉ sửa lớp này.

Các trường đề xuất (theo AC-US25-01 và AC-US25-03):
1. Tiêu đề "BLUEMOON - BIÊN LAI THU TIỀN".
2. Số biên lai: `BL-` + mã thanh toán đệm 6 chữ số (ví dụ `BL-000012`). **Đề xuất, không phải số do PO quy định**; không đổi sau khi sửa; chưa có quy tắc đánh số theo năm / quyển.
3. Căn hộ (số căn hộ và tên chủ hộ).
4. Khoản thu và kỳ.
5. Số tiền, định dạng VND bằng hàm chung `Money.format`: dấu chấm ngăn nghìn, hậu tố " đ", ví dụ `100.000 đ`. **Chưa có "số tiền bằng chữ"**.
6. Ngày nộp (dd/MM/yyyy) và hình thức thanh toán.
7. Người thu: tên tài khoản của người ghi nhận (không phải họ tên) và thời điểm ghi nhận.
8. Cơ sở tính: với khoản bắt buộc là diễn giải của khoản phải thu (ví dụ `72,5 m² × 7.000 đ/m² = 507.500 đ`, dùng `ReceivableExplanation`); với khoản tự nguyện ghi "Đóng góp tự nguyện (không có số tiền phải đóng)".
9. Thanh toán **đã hủy**: thêm dòng `*** ĐÃ HỦY - BIÊN LAI NÀY KHÔNG CÒN GIÁ TRỊ ***` ngay dưới tiêu đề, dòng trạng thái, **lý do hủy**, người hủy và thời điểm, và lặp lại `*** ĐÃ HỦY ***` ở cuối.
10. Thanh toán đã sửa: ghi chú "đã được sửa N lần; các giá trị trên là giá trị hiện hành".

Chưa có: logo / tên đơn vị thu, chữ ký, số tiền còn nợ sau thanh toán, mã QR, khổ giấy (ô văn bản đơn cách, in bằng hộp thoại in chuẩn). Thanh toán gộp nhiều khoản (AC-US25-02): chưa làm, xem `Ket_Qua_Kiem_Thu_S2.md` khối D.
Câu hỏi cho PO: mẫu chính thức là gì (OQ-06)? cần số tiền bằng chữ không? người thu in họ tên hay tên tài khoản? có cần số biên lai theo quy tắc riêng không?

### D3. Sửa được những gì
Đã chọn: sửa **số tiền, ngày nộp, hình thức** (AC-US26-02 chỉ nêu số tiền và ngày; hình thức thêm vào vì nhập nhầm thường gặp). Không sửa hộ hay khoản thu của một thanh toán (nhập nhầm hộ / khoản thì hủy rồi ghi nhận lại, vì số dư của hai khoản phải thu khác nhau). Sửa phải thật sự đổi ít nhất một giá trị. Lý do bắt buộc, tối đa 500 ký tự. Sửa / hủy được cả khi khoản thu đã ngừng áp dụng (để chữa sai sót; việc ghi thanh toán MỚI vẫn bị chặn theo AC-US17-03).

### D4. Ai được sửa / hủy và in biên lai
Dùng quyền `PAYMENT_RECORD` có sẵn (nhãn S1: "Ghi nhận / in phiếu thu"): Thủ quỹ và Quản trị. **Không thêm quyền mới** (xem `Ma_Tran_Vai_Tro_S2.md`). Xem lịch sử sửa / hủy cần `FEE_VIEW`. Mọi lần sửa / hủy ghi nhật ký: ai, khi nào, lý do, giá trị cũ. Câu hỏi: có muốn tách quyền "hủy" ra riêng cho Quản trị (chống thủ quỹ tự hủy thanh toán của chính mình) không? (OQ-04)

### D5. Chưa kiểm thử trên MySQL thật, giao diện và máy in chưa chạy thử bằng tay
`10_lich_su_thanh_toan.sql` (CHECK có `CHAR_LENGTH(TRIM())`, khóa ngoại) và `SELECT ... FOR UPDATE` trên dòng `payments` mới chỉ chạy trên H2 chế độ MySQL. Màn hình Lịch sử thanh toán đã được dựng thử không giao diện (nạp dữ liệu, hiện đúng hàng đã hủy / đã sửa); các hộp thoại Sửa / Hủy / Biên lai chỉ biên dịch; **chưa in thử ra máy in thật**. S2-T41, S2-T45 là việc của con người, chưa thực hiện.
<!-- <<< [S2-T29][S2-T30][S2-T31][S2-T34][S2-T35] kết thúc -->

<!-- >>> [S2-T37][S2-T38][S2-T39] bắt đầu: điểm cần PO quyết định của khối E (quản lý tài khoản) -->
## Khối E – Quản lý tài khoản (US-41)

> **Tình trạng chung: CHƯA CÓ QUYẾT ĐỊNH NÀO CỦA PO.** Các lựa chọn dưới đây là ĐỀ XUẤT của người viết mã; nghiệm thu US-41 (S2-T45) là việc của con người, chưa thực hiện.

### E1. Thông báo khi đăng nhập vào tài khoản đã vô hiệu hóa
Đã chọn: **cùng một thông báo chung** như đăng nhập sai (không nói "tài khoản đã bị vô hiệu hóa"), để người ngoài không dò được tên đăng nhập nào còn tồn tại / đã bị vô hiệu hóa (cùng tinh thần AC-US01-02). Hệ quả: nhân sự bị vô hiệu hóa không biết lý do và phải hỏi quản trị viên. Phương án khác: thông báo riêng "Tài khoản đã bị vô hiệu hóa, liên hệ quản trị" (dễ dùng hơn, nhưng lộ tồn tại tài khoản chỉ khi đã biết đúng mật khẩu, vì chỉ báo khi mật khẩu đúng). Nơi sửa: `AuthService.login`, vùng `[S2-T38]`.

### E2. Quản trị hệ thống cuối cùng
Đã chọn: **không vô hiệu hóa** và **không hạ vai trò** quản trị đang hoạt động cuối cùng (kể cả tự vô hiệu hóa), để hệ thống luôn có người đăng nhập quản lý được tài khoản. "Đang hoạt động" tính bằng bảng trạng thái (quản trị đã vô hiệu hóa không được đếm). Quản trị vẫn tự vô hiệu hóa được chính mình khi còn quản trị khác đang hoạt động. Câu hỏi: có cấm hẳn việc tự vô hiệu hóa chính mình không?

### E3. Kích hoạt lại
User story chỉ nói "vô hiệu hóa thay vì xóa". Đã thêm **"Kích hoạt lại"** (đề xuất) để sửa nhầm lẫn mà không phải sửa cơ sở dữ liệu bằng tay; mật khẩu và vai trò giữ nguyên. Nếu PO muốn vô hiệu hóa là vĩnh viễn, bỏ `AccountService.reactivate` và nút trên `AccountsDialog`.

### E4. Buộc đổi mật khẩu sau khi quản trị đặt lại — **CHƯA LÀM**
AC-US41-04 chỉ đòi người dùng đăng nhập được bằng mật khẩu tạm thời và mật khẩu cũ hết dùng; không đòi bắt đổi. Mật khẩu tạm thời do quản trị viên đặt nên quản trị viên **biết mật khẩu đó** cho tới khi người dùng tự đổi. Muốn buộc đổi ở lần đăng nhập đầu cần sửa bốn chỗ trong mã Sprint 1 (phiên, đăng nhập, đổi mật khẩu, màn hình đăng nhập) và thêm cột / bảng lưu cờ, nên chưa làm (xem `Ghi_Chu_Ma_S2.md` mục 10.3). Hiện giao diện chỉ nhắc quản trị báo người dùng vào menu Hệ thống > Đổi mật khẩu. PO quyết định có cần buộc đổi hay không (liên quan NFR bảo mật).

### E5. Đặt lại mật khẩu cho tài khoản đã vô hiệu hóa
Đã chọn: **cho phép** và tài khoản vẫn bị vô hiệu hóa (đặt trước rồi kích hoạt lại sau). Đặt lại mật khẩu của chính mình cũng được (không phải đổi mật khẩu có xác nhận mật khẩu cũ). Không ghi nhật ký riêng việc đặt lại mật khẩu.

### E6. Tên đăng nhập, họ tên, vai trò (đã có từ Sprint 1, nhắc lại)
Tên đăng nhập 3-50 ký tự (chữ thường không dấu, số, `.`, `_`, `-`), không phân biệt hoa thường; **tên của tài khoản đã vô hiệu hóa vẫn được giữ chỗ** (không tạo trùng, kể cả sau khi vô hiệu hóa); không đổi tên đăng nhập sau khi tạo. Vai trò chỉ gồm hai vai trò hiện có (OQ-04). Mật khẩu ban đầu theo `PasswordRules`.

### E7. Chưa kiểm thử trên MySQL thật, giao diện chưa bấm thử
`11_trang_thai_tai_khoan.sql` và `SELECT ... FOR UPDATE` trên `accounts` chưa chạy trên MySQL 8. `AccountsDialog` (phần mới) và `ResetPasswordDialog` chỉ biên dịch. S2-T45 là việc của con người, chưa thực hiện.
<!-- <<< [S2-T37][S2-T38][S2-T39] kết thúc -->
