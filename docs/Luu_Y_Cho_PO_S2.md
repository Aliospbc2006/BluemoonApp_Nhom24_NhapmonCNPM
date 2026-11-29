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




