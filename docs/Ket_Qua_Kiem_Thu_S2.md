# Bản ghi kết quả kiểm thử tự động – Sprint 2

> Các khối việc Sprint 2 **nối thêm phần của mình vào cuối file**. Số đếm được đọc từ `Backend/target/surefire-reports` sau lệnh `./mvnw -q -B clean test`; các bảng dưới đây do người viết mã tổng hợp tay từ kết quả đó (không sinh tự động như bản Sprint 1).

<!-- >>> [S2-T04][S2-T08] bắt đầu: bản ghi kiểm thử của khối A (US-16, US-17) -->
## Khối A – Khoản thu (S2-T04, S2-T08)

| Mục | Giá trị |
|---|---|
| Môi trường | **H2 chế độ MySQL (bộ nhớ), KHÔNG phải MySQL thật**; script `06`, `07`, `91` chưa kiểm chứng trên MySQL 8 |
| Tổng số test sau khi thêm khối A | 123 (86 của Sprint 1 + 37 của khối A), 0 lỗi, 0 bỏ qua |
| Phạm vi | Tầng service / DAO. Giao diện Swing chỉ biên dịch, **chưa chạy thử bằng tay**. Không thay thế nghiệm thu PO (S2-T43) |

| Task | Lớp test | Số test | AC được phủ |
|---|---|:-:|---|
| S2-T04 | `FeeCreateTest` | 16 | AC-US16-01 (2), AC-US16-02 (3), AC-US16-03 (2), AC-US16-04 (4), kiểm tra theo loại, định dạng VND, quyền (T02/T03) |
| S2-T05 | `FeePriceVersionTest` | 6 | quy tắc dữ liệu phiên bản đơn giá, dữ liệu giả Sprint 2 |
| S2-T08 | `FeeEditTest` | 15 | AC-US17-01 (5), AC-US17-02 (4), AC-US17-03 (4), quyền (2) |

Giới hạn của biên bản: AC-US17-01/02 được kiểm thử bằng bảng giả lập `sim_receivables` và cổng `FeeUsageGate`, vì bảng khoản phải thu / thanh toán thuộc khối sau. [S2-T42 sửa] Khối B đã nối bảng thật và bổ sung test (xem khối B: `ReceivableGenerateTest.ac_US17_*` và khối C).
Không có kết quả nghiệm thu, không có số liệu đo bằng tay trong mục này.
<!-- <<< [S2-T04][S2-T08] kết thúc -->

<!-- >>> [S2-T14][S2-T16] bắt đầu: bản ghi kiểm thử của khối B (US-19, US-20) -->
## Khối B – Khoản phải thu và diễn giải (S2-T14, S2-T16)

| Mục | Giá trị |
|---|---|
| Môi trường | **H2 chế độ MySQL (bộ nhớ), KHÔNG phải MySQL thật**; script `08` và phần dữ liệu giả mới trong `91` chưa kiểm chứng trên MySQL 8 |
| Tổng số test sau khi thêm khối B | **153** (123 của Sprint 1 + khối A, cộng 30 của khối B), 0 lỗi, 0 bỏ qua; đếm từ `Backend/target/surefire-reports/*.txt` sau `./mvnw -q -B clean test` |
| Phạm vi | Tầng service / DAO trên bộ dữ liệu trình diễn (`90_` + `91_`). Giao diện Swing chỉ biên dịch (riêng `ReceivablePanel` đã dựng thử không giao diện), **chưa chạy thử bằng tay**. Không thay thế nghiệm thu PO (S2-T43) |
| Quy tắc làm tròn | Test dùng quy tắc mặc định **đề xuất, chờ PO chốt** (`VND_HALF_UP`, xem `Luu_Y_Cho_PO_S2.md` B1); khi PO chốt quy tắc khác, các test có số lẻ (`ReceivableCalculatorTest`, `ac_US19_01_fractional_amounts_are_rounded`, `ac_US20_01_explanation_describes_rounding`) phải cập nhật |

| Task | Lớp test | Số test | AC được phủ |
|---|---|:-:|---|
| S2-T09, S2-T11 | `ReceivableCalculatorTest` | 7 | phép tính diện tích × đơn giá, 4 quy tắc làm tròn trên cùng phép nhân, FIXED, diện tích không hợp lệ, giá trị lớn nhất |
| S2-T14 | `ReceivableGenerateTest` | 16 | AC-US19-01 (4), AC-US19-02 (4), AC-US19-03 (4), quyền (1), AC-US17-01/02/03 trên bảng thật (3) |
| S2-T16 | `ReceivableExplainTest` | 7 | AC-US20-01 (4), AC-US20-02 (3) |

Giới hạn của biên bản:
- **AC-US19-03 chạy với ràng buộc diện tích của bảng `households` được nới ngay trong test** (`ALTER TABLE ... DROP CONSTRAINT ck_households_area` và cho phép NULL, chỉ trên H2). Với lược đồ thật của Sprint 1 không thể có hộ thiếu / bằng 0 diện tích; test mô phỏng dữ liệu cũ để chứng minh service bỏ qua và cảnh báo.
- AC-US17-01 (đổi đơn giá và sửa diện tích không đổi khoản phải thu đã có) và AC-US17-02 (khoản thu đã có khoản phải thu bị từ chối xóa bằng `ValidationException`, không phải lỗi CSDL) nay đã được kiểm thử trên **bảng thật** `receivables`, bổ sung cho phần bảng giả lập của khối A.
- Chưa có test đồng thời hai người cùng sinh (ràng buộc UNIQUE chỉ được kiểm thử bằng cách chèn trực tiếp qua DAO).
- Không có kết quả nghiệm thu, không có số liệu đo bằng tay trong mục này.
<!-- <<< [S2-T14][S2-T16] kết thúc -->

<!-- >>> [S2-T22][S2-T25][S2-T28] bắt đầu: bản ghi kiểm thử của khối C (US-21, US-22, US-23) -->
## Khối C – Thanh toán (S2-T22, S2-T25, S2-T28)

| Mục | Giá trị |
|---|---|
| Môi trường | **H2 chế độ MySQL (bộ nhớ), KHÔNG phải MySQL thật**; script `09` và 6 câu INSERT thanh toán trong `91` chưa kiểm chứng trên MySQL 8 |
| Tổng số test sau khi thêm khối C | **188** (153 của Sprint 1 + khối A + khối B, cộng 35 của khối C), 0 lỗi, 0 bỏ qua; đếm từ `Backend/target/surefire-reports/*.txt` sau `./mvnw -q -B clean test` |
| Phạm vi | Tầng service / DAO trên bộ dữ liệu trình diễn (`90_` + `91_`), thủ quỹ đã đăng nhập. Giao diện Swing: `PaymentFormDialog` chỉ biên dịch; `PaymentPanel`, `ReceivablePanel` đã dựng thử không giao diện và in đúng dữ liệu, **chưa chạy thử bằng tay**. Không thay thế nghiệm thu PO (S2-T44) |

| Task | Lớp test | Số test | AC được phủ |
|---|---|:-:|---|
| S2-T22 | `PaymentRecordTest` | 13 | AC-US22-01 (2), AC-US22-02 (2), AC-US22-03 (4), AC-US22-04 (2, chỉ luồng thiết kế, xem dưới), quyền / người ghi / lịch sử (3) |
| S2-T25 (cùng T19, T20, T23, T24) | `PartialPaymentTest` | 11 | AC-US23-01 (2), AC-US23-02 (1), AC-US23-03 (2); hàm trạng thái `CollectionStatus` (1); trạng thái "Đóng một phần" trên truy vấn của màn hình (2); nợ gồm khoản một phần (1); khóa chống ghi chồng hai luồng (1); tính lại sau khi một dòng bị hủy (1) |
| S2-T28 (cùng T26, T27) | `VoluntaryPaymentTest` | 11 | AC-US21-01 (2), AC-US21-02 (3, gồm loại khoản tự nguyện khỏi nợ chung), AC-US21-03 (4), khoản tự nguyện ngừng áp dụng / không xóa được khi có đóng góp (2) |

Giới hạn của biên bản:
- **AC-US22-04 KHÔNG được đo bằng JUnit.** Điều kiện của AC là số bước thao tác của một người không phải lập trình viên, chỉ đo được bằng người thật (S2-T21, **CHƯA THỰC HIỆN**, mẫu ở `Luu_Y_Cho_PO_S2.md` mục C8). Hai test `ac_US22_04_*` chỉ chứng minh rằng luồng "chọn hộ + chọn khoản thu + xác nhận" chạy được nhờ gợi ý điền sẵn (`suggestForm`) và gợi ý đúng số còn lại; không có số bước nào được ghi nhận ở đây.
- Test khóa chống ghi chồng (`concurrent_payment_waits_for_lock_and_cannot_overpay`) dùng hai luồng trên H2: một luồng giữ khóa `FOR UPDATE` 0,6 giây, luồng kia ghi nhận cùng lúc. Đã thử bỏ `FOR UPDATE` thì test thất bại (nên test có phân biệt được); chưa thử trên MySQL / InnoDB và chưa thử nhiều kết nối thật.
- Chưa có test từ chối vì thiếu quyền `PAYMENT_RECORD` (`AccessDeniedException`): hai vai trò hiện có đều có quyền này (xem `Ma_Tran_Vai_Tro_S2.md` khối C). Chỉ có test chưa đăng nhập.
- Lúc khối C viết, phần sửa / hủy thanh toán và biên lai (US-25, US-26) chưa có ([S2-T42 sửa] khối D đã làm, xem khối D bên dưới); test `cancelled_payment_is_excluded_when_recomputing` chỉ mô phỏng hủy bằng cách đổi cột `payment_status` để chứng minh hàm tính lại dùng được cho khối D.
- Không có kết quả nghiệm thu, không có số liệu đo bằng tay trong mục này.
<!-- <<< [S2-T22][S2-T25][S2-T28] kết thúc -->

<!-- >>> [S2-T33][S2-T36] bắt đầu: bản ghi kiểm thử của khối D (US-25, US-26) -->
## Khối D – Sửa / hủy thanh toán và biên lai (S2-T33, S2-T36)

| Mục | Giá trị |
|---|---|
| Môi trường | **H2 chế độ MySQL (bộ nhớ), KHÔNG phải MySQL thật**; script `10_lich_su_thanh_toan.sql` và `SELECT ... FOR UPDATE` trên `payments` chưa kiểm chứng trên MySQL 8 |
| Tổng số test sau khi thêm khối D | **212** (188 cũ + 24 mới của khối D), 0 lỗi, 0 bỏ qua; đếm từ `Backend/target/surefire-reports/*.txt` sau `./mvnw -q -B clean test` (24 lớp test) |
| Phạm vi | Tầng service / DAO trên bộ dữ liệu trình diễn (`90_` + `91_`), thủ quỹ đã đăng nhập. Giao diện: `PaymentHistoryPanel` đã dựng thử không giao diện (đọc lại bảng: dòng đã hủy hiện "Đã hủy" kèm lý do, dòng đã sửa hiện "Đã sửa 1 lần"); `PaymentEditDialog`, `PaymentCancelDialog`, `PaymentReceiptDialog` chỉ biên dịch, **chưa chạy thử bằng tay, chưa in thử ra máy in**. Không thay thế nghiệm thu PO (S2-T45) |

| Task | Lớp test | Số test | AC được phủ |
|---|---|:-:|---|
| S2-T33 (cùng T29, T30, T32) | `PaymentCorrectionTest` | 19 | AC-US26-01 (2: hủy giữ bản ghi gốc, đánh dấu Đã hủy, không còn trong tổng, có dòng lịch sử; hủy thanh toán duy nhất thì nợ quay lại đủ), AC-US26-02 (2: sửa số tiền; sửa ngày + hình thức, sửa hai lần giữ cả hai lần giá trị cũ), AC-US26-03 (3: lý do trống khi hủy, khi sửa; số tiền / ngày / hình thức sai khi sửa), AC-US26-04 (5: Đã đóng -> Đóng một phần -> Chưa đóng khi hủy; trạng thái đổi hai chiều khi sửa; sửa vượt số tối đa bị từ chối; tiền của thanh toán hủy nộp bù được; khoản tự nguyện về 0), thanh toán đã hủy không sửa / hủy lại + mã không tồn tại (1), nhật ký ai / khi nào / lý do (1), quy tắc T29 mặc định và phương án `BLOCK_WHEN_SETTLED` (2), khóa đồng thời hai người hủy một thanh toán (1), quyền (2) |
| S2-T36 (cùng T35) | `PaymentReceiptTest` | 5 | AC-US25-01 (3: đủ trường của khoản bắt buộc; khoản tự nguyện; thanh toán đã sửa hiện giá trị mới), AC-US25-03 (1: biên lai thanh toán đã hủy mang dấu ĐÃ HỦY, lý do, người hủy), quyền / không tồn tại (1) |

Giới hạn của biên bản:
- **AC-US25-02 (thanh toán gộp chi trả nhiều khoản thu) KHÔNG được kiểm thử, theo đúng đề bài của S2-T36** ("AC-US25-01 và AC-US25-03"). Lý do: thanh toán gộp là US-24, **không nằm trong danh sách task Sprint 2** (`12_Mo_Ta_Task_Theo_Sprint.md` không có US-24), nên hệ thống chưa có khái niệm một thanh toán trả nhiều khoản; mỗi dòng `payments` chỉ ứng với MỘT khoản thu, và biên lai hiện chỉ cho một dòng. Khi làm US-24 phải bổ sung biên lai nhiều dòng và test cho AC-US25-02.
- **Mẫu biên lai và quy tắc tính lại trạng thái là ĐỀ XUẤT** (S2-T34, S2-T29 chưa thực hiện với PO). Test kiểm tra NỘI DUNG biên lai (các trường, dấu ĐÃ HỦY) chứ không kiểm tra bố cục; nếu PO chốt mẫu khác, test phải sửa theo.
- **Chưa có test `AccessDeniedException`** cho sửa / hủy / biên lai: hai vai trò hiện có đều có `PAYMENT_RECORD` (xem `Ma_Tran_Vai_Tro_S2.md` khối D). Chỉ có test chưa đăng nhập.
- Test khóa (`concurrent_cancel_waits_for_lock_and_cannot_cancel_twice`) dùng hai luồng trên H2: một luồng giữ khóa `FOR UPDATE` 0,6 giây rồi hủy, luồng kia hủy cùng lúc và phải thấy thanh toán đã hủy. Chưa thử trên MySQL / InnoDB, chưa thử sửa đồng thời hai kết nối.
- Chưa có test bắt buộc quay lui khi lỗi giữa chừng (UPDATE đã ghi rồi mà INSERT lịch sử lỗi); giao dịch dùng `Database.inTransaction` của Sprint 1 (rollback khi có ngoại lệ).
- Không có kết quả nghiệm thu, không có số liệu đo bằng tay trong mục này.
<!-- <<< [S2-T33][S2-T36] kết thúc -->

<!-- >>> [S2-T40] bắt đầu: bản ghi kiểm thử của khối E (US-41) -->
## Khối E – Quản lý tài khoản (S2-T40)

| Mục | Giá trị |
|---|---|
| Môi trường | **H2 chế độ MySQL (bộ nhớ), KHÔNG phải MySQL thật**; script `11_trang_thai_tai_khoan.sql` và `SELECT ... FOR UPDATE` trên `accounts` chưa kiểm chứng trên MySQL 8 |
| Tổng số test sau khi thêm khối E | **231** (212 cũ + 19 mới của khối E), 0 lỗi, 0 bỏ qua; đếm từ `Backend/target/surefire-reports/*.txt` (xem tổng cuối cùng ở khối F) |
| Phạm vi | Tầng service / DAO. Giao diện (`AccountsDialog` phần mới, `ResetPasswordDialog`) chỉ biên dịch, **chưa chạy thử bằng tay**. Không thay thế nghiệm thu PO (S2-T45) |

| Task | Lớp test | Số test | AC được phủ |
|---|---|:-:|---|
| S2-T40 (cùng T37, T38, T39) | `AccountManageTest` | 19 | AC-US41-01 (3: tạo rồi đăng nhập bằng mật khẩu ban đầu; dữ liệu sai không tạo gì; danh sách có trạng thái), AC-US41-02 (2: trùng tên kể cả khác hoa thường, khoảng trắng, tên của tài khoản đã vô hiệu hóa; không đổi số dòng, thông báo chỉ ra tên trùng), AC-US41-03 (7: không đăng nhập được và không mở phiên; tài khoản và lịch sử giữ lại; không có thao tác xóa; kích hoạt lại; quản trị cuối cùng; quản trị đã vô hiệu hóa không được tính; hạ vai trò khi còn quản trị khác), AC-US41-04 (5: mật khẩu mới dùng được, cũ hết dùng; gỡ khóa do đăng nhập sai; mật khẩu yếu / không khớp bị từ chối; giữ trạng thái vô hiệu hóa và chỉ lưu bản băm; hàm không trả dữ liệu), quyền (2: Thủ quỹ bị `AccessDeniedException`, chưa đăng nhập bị chặn) |

Phần đã có từ Sprint 1 (tạo tài khoản, trùng tên) được chứng minh bằng test thay vì viết lại mã. Đã thử phá mã để chắc test có tác dụng: bỏ kiểm tra vô hiệu hóa trong `AuthService.login` thì hai test thất bại; trả `assignRole` về cách đếm cũ của Sprint 1 thì `ac_US41_03_disabled_admin_does_not_count_as_remaining_admin` thất bại.

Giới hạn của biên bản:
- Không đo "buộc đổi mật khẩu ở lần đăng nhập sau" vì tính năng này chưa làm (xem `Ghi_Chu_Ma_S2.md` mục 10.3, `Luu_Y_Cho_PO_S2.md` E4).
- [S2-T42 sửa] Lúc khối E viết chưa có test hai quản trị vô hiệu hóa nhau cùng lúc; nay đã có trên H2 ở `WriteIsolationTest` (xem khối F mục F.4). Khóa dòng bằng `FOR UPDATE` vẫn chưa thử với hai kết nối thật trên MySQL.
- Không có kết quả nghiệm thu, không có số liệu đo bằng tay trong mục này.
<!-- <<< [S2-T40] kết thúc -->

<!-- >>> [S2-T41][S2-T42] bắt đầu: bản ghi kiểm thử của khối F (kịch bản từ đầu đến cuối tự động; phiếu chạy thử của người) -->
## Khối F – Kiểm tra từ đầu đến cuối (S2-T41) và sửa lỗi (S2-T42)

### F.1 Kết quả CHẠY TỰ ĐỘNG (không phải biên bản của người)

| Mục | Giá trị |
|---|---|
| Môi trường | **H2 chế độ MySQL (bộ nhớ), KHÔNG phải MySQL thật**; dữ liệu trình diễn `90_` + `91_`; các service thật, không mở giao diện, không máy in |
| Lớp test | `EndToEndSprint2Test` (1 test, 1 kịch bản dài; các bước nêu ở `Ghi_Chu_Ma_S2.md` mục 11.2) |
| Kết quả | **1/1 đạt** ngay lần chạy đầu (0 lỗi, 0 bỏ qua), chạy lại sau khi thêm bước "hộ mới sau khi đổi giá" cũng đạt |
| Tổng số test sau lần chạy cuối (`./mvnw -q -B clean test`) | **248** (212 của khối A-D + 19 của khối E + 1 của khối F + 16 của đợt sửa sau rà soát Opus, mục F.4), 0 lỗi, 0 bỏ qua, 28 lớp test; đếm từ `Backend/target/surefire-reports/*.txt`. Trước đợt sửa sau rà soát Opus là 232 test / 26 lớp |
| Lỗi do bài test này tìm ra | **Không có.** Lỗi thật duy nhất của đợt này (quản trị đã vô hiệu hóa vẫn bị đếm là "còn quản trị") tìm thấy lúc làm khối E và đã sửa (`Ghi_Chu_Ma_S2.md` mục 12.1) |

**Lưu ý quan trọng: kết quả tự động ở trên KHÔNG thay thế buổi chạy thử từ đầu đến cuối của con người** trên giao diện Swing và MySQL thật (S2-T41 là việc của Mạnh Trường theo bảng task). Bài test không kiểm được: bố cục / chữ trên màn hình, hộp thoại, thao tác chuột bàn phím, in biên lai ra máy in, SQL trên MySQL 8, hai người thao tác cùng lúc trên kết nối thật.

### F.2 Phiếu chạy thử của người — **CHƯA THỰC HIỆN, chờ người phụ trách**

Mọi ô dưới đây còn trống. Người chạy thử điền; không ai điền thay.

| Trường | Giá trị |
|---|---|
| Người chạy | CHƯA THỰC HIỆN |
| Ngày chạy | CHƯA THỰC HIỆN |
| Môi trường (hệ điều hành, phiên bản MySQL, cách nạp `--demo`) | CHƯA THỰC HIỆN |
| Kết quả chung | CHƯA THỰC HIỆN |

| Bước (trên giao diện) | Kết quả mong đợi | Kết quả thực tế | Đạt / lỗi |
|---|---|---|---|
| 1. Đăng nhập quản trị, Chức năng > Khoản thu > Thêm khoản thu bắt buộc theo m² | Có khoản mới, trùng tên + kỳ bị chặn | CHƯA THỰC HIỆN | CHƯA THỰC HIỆN |
| 2. Khoản phải thu > Sinh khoản phải thu cho khoản vừa tạo | Có số tiền = diện tích x đơn giá cho từng hộ; hộ diện tích không hợp lệ (nếu có) được liệt kê | CHƯA THỰC HIỆN | CHƯA THỰC HIỆN |
| 3. Xem diễn giải cách tính của một hộ | Hiển thị diện tích, đơn giá, kết quả làm tròn | CHƯA THỰC HIỆN | CHƯA THỰC HIỆN |
| 4. Đăng nhập thủ quỹ, Thanh toán > ghi nhận thanh toán MỘT PHẦN | Trạng thái "Đóng một phần", còn lại đúng | CHƯA THỰC HIỆN | CHƯA THỰC HIỆN |
| 5. Ghi nhận phần còn lại | Trạng thái "Đã đóng", rời danh sách nợ | CHƯA THỰC HIỆN | CHƯA THỰC HIỆN |
| 6. Lịch sử thanh toán > Hủy một thanh toán kèm lý do | Thanh toán đánh dấu đã hủy, trạng thái khoản thu tính lại | CHƯA THỰC HIỆN | CHƯA THỰC HIỆN |
| 7. Biên lai của thanh toán còn hiệu lực và của thanh toán đã hủy; in thử | Biên lai in được, thanh toán đã hủy có dấu ĐÃ HỦY | CHƯA THỰC HIỆN | CHƯA THỰC HIỆN |
| 8. Ghi một khoản đóng góp tự nguyện | Cộng vào tổng đóng góp, không phải nợ | CHƯA THỰC HIỆN | CHƯA THỰC HIỆN |
| 9. Quản trị: tạo tài khoản, đặt lại mật khẩu, vô hiệu hóa; đăng nhập thử bằng tài khoản đó | Bị từ chối sau khi vô hiệu hóa; lịch sử còn nguyên | CHƯA THỰC HIỆN | CHƯA THỰC HIỆN |

Danh sách lỗi người tìm thấy (nếu có): CHƯA THỰC HIỆN. S2-T42 phần sửa lỗi do buổi chạy thử này tìm ra: chưa có đầu vào nên chưa thể làm.

### F.3 Kiểm tra vùng đánh dấu (script Node `tools/check_regions.js`, trong repo)

Script quét toàn bộ `sprint2_code` (trừ `target`): mọi `>>>` có `<<<` khớp, không vùng S2 nằm trong vùng khác, mỗi task cần có đều có vùng. Cách chạy: `node tools/check_regions.js` từ thư mục `sprint2_code` (xem `Ghi_Chu_Ma_S2.md` mục 12.4).

Kết quả lần chạy cuối (sau đợt sửa sau rà soát Opus): **quét 189 file, 195 vùng S2 và 224 vùng S1; 0 vi phạm khớp cặp / lồng vùng; không task nào cần có vùng mà thiếu** (T09, T21, T29, T34, T41, T43-T46 là việc của con người nên không bắt buộc có vùng; T09, T21, T29, T34, T41 vẫn có vùng chứa phần đề xuất / mẫu / test tự động, T43-T46 không có vùng vì chưa có gì để ghi). Một dòng "chứa mã vùng nhưng không bắt đầu bằng chú thích" được script bỏ qua là câu văn trong `README.md` mô tả cú pháp đánh dấu, không phải vùng.

### F.4 Đợt sửa sau rà soát Opus (S2-T42): test thêm và điều chưa chứng minh được

Hai lớp test mới, 16 test, đều chạy trên H2 và đều đạt:

| Lớp test | Số test | Phát hiện | Chứng minh được gì |
|---|:-:|---|---|
| `WriteIsolationTest` | 8 | F1 | Một driver bao quanh H2 làm mọi kết nối mặc định REPEATABLE READ (như MySQL 8) và ghi lại mức cô lập tại lúc commit / rollback. Chứng minh: `inTransaction` của Sprint 1 vẫn REPEATABLE READ; `inWriteTransaction` và các hàm `PaymentService.record / edit / cancel` (kể cả khoản tự nguyện), `AccountService.deactivate / reactivate / assignRole` đều commit ở READ COMMITTED; mức đó không rò sang giao dịch kế tiếp; với kết nối mặc định REPEATABLE READ, hai thanh toán đồng thời không nộp vượt, hai quản trị vô hiệu hóa lẫn nhau bị chặn, hủy đồng thời ra thông báo nghiệp vụ "đã bị hủy" (không phải `IllegalStateException` hay lỗi kỹ thuật) |
| `ReviewOpusFixesTest` | 8 | F2, F3, F4 | F2: đồng hồ lệch thì khoản phải thu vẫn chụp đúng đơn giá đang hiển thị (9.000, trong khi giá theo đồng hồ là 7.000) và `latestUnitPrice` luôn bằng `fees.unit_price`. F3: tên NFD và NFC là trùng, kỳ NFD là trùng, tên/kỳ lưu dạng NFC, "Quỹ" khác "Quy". F4: vô hiệu hóa / kích hoạt lại đồng thời cùng một tài khoản ra thông báo nghiệp vụ, đúng một dòng trạng thái; tài khoản không tồn tại báo không tìm thấy |

Đã thử phá mã để chắc test có tác dụng: trả `generate` về `currentUnitPrice` và đổi `inWriteTransaction` thành `inTransaction` (ở `PaymentService`, `AccountService`) thì 7/16 test thất bại, trong đó test thanh toán đồng thời với kết nối mặc định REPEATABLE READ cho thấy người đến sau KHÔNG bị chặn (tức là tái hiện đúng lỗi nộp gấp đôi mà rà soát Opus mô tả). Mã đã được khôi phục sau thử nghiệm.

**Điều CHƯA được chứng minh (không được coi là đã đạt):**
- **Tính đúng của F1 trên MySQL 8 / InnoDB thật chưa được chạy kiểm chứng.** Bản mô phỏng REPEATABLE READ trên H2 không giống hệt ngữ nghĩa khóa và ảnh chụp của InnoDB; kết quả trên chỉ chứng minh rằng giao dịch ghi được đặt READ COMMITTED và rằng với mức đó các kịch bản đồng thời đúng trên H2. Cần chạy hai kết nối thật trên MySQL trước khi nghiệm thu.
- F3: `COLLATE utf8mb4_bin` trong `06_`, `08_` mới chạy trên H2 (chế độ MySQL); hành vi UNIQUE trên MySQL (đúng chặn, không chặn thừa) cần chạy thử; ghi ở `Luu_Y_Cho_PO_S2.md` A3 như rủi ro.
- F5 (khóa quét bảng `accounts` vì `role` không có chỉ mục) KHÔNG sửa, là giới hạn đã biết; F6 là câu hỏi cho PO (C6).
<!-- <<< [S2-T41][S2-T42] kết thúc -->
