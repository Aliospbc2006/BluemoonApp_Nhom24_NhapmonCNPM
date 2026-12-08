# Rà soát chữ tiếng Việt, định dạng VND và thông báo lỗi – Sprint 3 (US-40) – BẢN NHÁP

> Bản nháp do người viết mã soạn, **chờ người thật xác nhận**. Rà soát bằng công cụ tìm chuỗi trong mã (không chạy giao diện bằng tay, không có người thật đóng vai). Task S3-T32 chỉ **ghi** danh sách;
> việc sửa nằm ở S3-T33 (xem phần "Trạng thái xử lý" ở cuối file, vùng riêng).

<!-- >>> [S3-T32] bắt đầu: danh sách các chỗ cần sửa của rà soát chữ, định dạng VND, ngày và thông báo lỗi (US-40) -->
## 1. Phạm vi và cách rà

| Hạng mục | Cách làm |
|---|---|
| Phạm vi | Mọi màn hình và hộp thoại của Sprint 1, 2 và 3: toàn bộ `Frontend/src/main/java/vn/bluemoon/ui/*.java` (41 tệp) và mọi chuỗi hiển thị sinh ra ở `Backend/src/main/java/vn/bluemoon/service/*.java`, `model/*.java`, `db/SchemaLoader.java`, `config/*.java` |
| Chuỗi chữ | Liệt kê mọi literal trong `ui/` (nhãn, nút, tiêu đề cột, `JLabel`, `JButton`, `JMenuItem`, tiêu đề hộp thoại, `Ui.showInfo`) và mọi `errors.add(...)`, `new ValidationException(...)`, `new NotFoundException(...)`; tìm literal chỉ có chữ không dấu / tiếng Anh; tìm `PO`, `Sprint`, mã `US-`, `S3-T`, `OQ-` trong chữ hiển thị (không thấy mã nào lọt ra giao diện, trừ R-03) |
| Tiền | Tìm mọi chỗ lấy `amount()`, `paid()`, `remaining()`, `amountDue()`, `unitPrice()`, `total*()`, `outstanding` đưa vào chữ, và `String.format`, `DecimalFormat`, `toPlainString`: mọi số tiền hiển thị đều qua `Money.format` (hoặc `Money.formatNumber` cho ô nhập); ngoại lệ có chủ đích: R-16 |
| Ngày | Tìm `LocalDate`, `...Date()`, `...On()`, `...At()`, `DateTimeFormatter`: ngày hiển thị đều qua `InputParsers.format` (dd/MM/yyyy) hoặc `dd/MM/uuuu HH:mm`; không có ngày ISO (yyyy-MM-dd) lọt ra giao diện. Chỉ lệch thứ tự ngày giờ ở biên lai: R-10 |
| Thông báo lỗi | Đọc `Ui.describe`, mọi `getMessage()` trong `ui/`, mọi chỗ đưa `getMessage()` của ngoại lệ hệ thống vào thông báo; đối chiếu AC-US40-03 (thiếu trường, trùng số căn hộ, số tiền không hợp lệ phải nêu nguyên nhân và cách khắc phục) |
| Không rà được | Chữ do Swing tự sinh theo ngôn ngữ máy (nút "OK", "Cancel", hộp chọn tệp) chỉ phát hiện được bằng cách đọc mã dùng `JOptionPane` / `JFileChooser`: xem R-04. Giao diện chưa được mở bằng tay |

## 2. Danh sách chỗ cần sửa (chỉ ghi các chỗ thật sự có vấn đề)

Mức độ: **Cao** = lộ chi tiết kỹ thuật / SQL; **Vừa** = chữ tiếng Anh hoặc mã nội bộ hiện ra người dùng, hoặc trái AC-US40; **Thấp** = nhất quán, thẩm mỹ.

| Mã | Mức | File:dòng (trước khi sửa) | Nội dung hiện tại | Đề xuất |
|---|---|---|---|---|
| R-01 | Vừa | `ui/ReceivablePanel.java:150-152` (cột "Cách làm tròn") | Ô bảng hiện `r.roundingRule().name()`, tức mã nội bộ `VND_HALF_UP` | Hiện `description()` ("làm tròn về đồng nguyên, từ 0,5 đồng trở lên thì lên") |
| R-02 | Vừa | `service/ReceivableExplanation.java:52` (`roundingNote`, hiện ở hộp thoại "Cách tính số tiền phải đóng") | Câu có `... Quy tắc: VND_HALF_UP (làm tròn về đồng nguyên, ...)`; mã nội bộ lẫn trong câu tiếng Việt | Chỉ nêu phần mô tả tiếng Việt, bỏ mã. Test `ReceivableExplainTest:82` đang kiểm chuỗi `VND_HALF_UP` phải đổi sang kiểm phần mô tả |
| R-03 | Thấp | `ui/ReceivableGenerateDialog.java:79` | Nhãn `Quy tắc làm tròn (đề xuất, chờ PO chốt)`: chữ của nhóm làm phần mềm ("PO") hiện cho người dùng | `Quy tắc làm tròn (mặc định)`; việc "chờ PO chốt" đã ghi ở `Luu_Y_Cho_PO_S2.md` mục B1 |
| R-04 | Vừa | Mọi hộp thoại chuẩn của Swing: `Ui.java:54,66` (`showError`, `showInfo`: nút OK), `AccountsDialog.java:120,149`, `FeePanel.java:156,177`, `ResidentTablePanel.java:259` (`OK_CANCEL_OPTION`), `BackupActions.java:30` (`JFileChooser`) | Swing không có chữ tiếng Việt: nút "OK" / "Cancel" và các nhãn của hộp chọn tệp ("Look in", "File name", "Files of type"...) hiện bằng tiếng Anh trên máy không có sẵn gói chữ phù hợp, trái AC-US40-01 | Đặt chữ tiếng Việt cho các khóa chuẩn của `UIManager` (`OptionPane.*ButtonText`, `FileChooser.*`) một lần ở `App.start` sau khi đặt giao diện hệ thống; không đổi lời gọi ở từng hộp thoại |
| R-05 | Cao | `service/BackupService.java:260` (khôi phục lỗi) | `Khôi phục không thành công; dữ liệu hiện tại được giữ nguyên. Chi tiết: ` + thông báo gốc của ngoại lệ cơ sở dữ liệu (có thể chứa câu SQL, tên ràng buộc, tên bảng bằng tiếng Anh) | Bỏ phần "Chi tiết" thô, thay bằng gợi ý tiếng Việt (tệp có thể do phiên bản khác hoặc đã bị sửa; thử lại với tệp sao lưu khác); chi tiết kỹ thuật ghi vào nhật ký (`Logger`) |
| R-06 | Thấp | `service/BackupService.java:124` và `:278` | `Không ghi được tệp sao lưu vào thư mục "..." : ` + `IOException.getMessage()` (chữ tiếng Anh của hệ điều hành); `Không đọc được tệp sao lưu: ` + `e.getMessage()` | Giữ phần đầu của câu, thay phần sau bằng gợi ý tiếng Việt (kiểm tra thư mục còn tồn tại, còn dung lượng, có quyền ghi / đọc); chi tiết ghi nhật ký. Giữ nguyên cụm `Không ghi được tệp sao lưu` (test đang kiểm) |
| R-07 | Thấp | `service/BackupService.java:322` và `:346` | `... không khớp ở bảng payments (...)`, `các cột của bảng residents khác ...`: tên bảng cơ sở dữ liệu bằng tiếng Anh | Dùng `BackupSummary.label(tên bảng)` ("Thanh toán", "Nhân khẩu") |
| R-08 | Thấp | `ui/PaymentReceiptDialog.java:42` | `Không in được biên lai: ` + `PrinterException.getMessage()` (chữ tiếng Anh của trình điều khiển máy in) | `Không in được biên lai. Hãy kiểm tra máy in đã bật và đã chọn đúng, rồi thử lại.`; chi tiết ghi nhật ký |
| R-09 | Thấp | `ui/HouseholdPanel.java:91`, `ui/HouseholdSearchPanel.java:126`, `ui/HouseholdDetailDialog.java:36` | Diện tích hiện bằng `toPlainString()` ("72.50", dấu chấm thập phân) trong khi màn hình Khoản phải thu và hộp thoại diễn giải hiện "72,5 m²" (dấu phẩy, kiểu Việt Nam): cùng một số mà hai cách viết | Dùng `Money.formatNumber` như `ReceivablePanel`; **không đổi** ô nhập ở form sửa hộ (`HouseholdFormDialog.java:40`) vì ô đó được đọc lại bằng `InputParsers.parseArea` |
| R-10 | Thấp | `service/PaymentReceipt.java:27` | Biên lai ghi thời điểm `HH:mm dd/MM/uuuu` (giờ trước ngày) còn mọi chỗ khác `dd/MM/uuuu HH:mm` | Đổi sang `dd/MM/uuuu HH:mm` |
| R-11 | Thấp | `ui/PaymentHistoryPanel.java:95` ("Người ghi"), `ui/PaymentPanel.java:80` ("Người ghi nhận") | Cùng một thông tin có ba tên: "Người thu" (biên lai, `HouseholdPaymentHistoryPanel`, AC-US29-02), "Người ghi", "Người ghi nhận" | Thống nhất "Người thu" |
| R-12 | Vừa | `service/HouseholdService.java:109`, `service/AccountService.java:72`, `service/FeeService.java:91` | Báo trùng chỉ nêu nguyên nhân: `Căn hộ A-101 đã tồn tại.`, `Tên đăng nhập x đã tồn tại.`, `Khoản thu "..." của kỳ "..." đã tồn tại.` Trái AC-US40-03 (phải nêu cả cách khắc phục) | Thêm câu cách sửa: `Hãy nhập số căn hộ khác.`, `Hãy chọn tên đăng nhập khác.`, `Hãy đổi tên khoản thu hoặc kỳ thu.` (các test đều dùng `contains`, không bị ảnh hưởng) |
| R-13 | Thấp | `ui/App.java:58-60` và `:63` | Lỗi khởi động không nối được MySQL kèm `Chi tiết kỹ thuật: ` + thông báo gốc của trình điều khiển; lỗi cấu hình hiện thẳng thông báo của ngoại lệ | **Để lại** (xem trạng thái xử lý): màn hình này chỉ hiện lúc khởi động cho người cài đặt, và là cách duy nhất chẩn đoán được cấu hình sai vì ứng dụng chưa có tệp nhật ký; cần PO / nhóm chốt cách ghi nhật ký ra tệp trước khi bỏ |
| R-14 | Thấp | `NotFoundException("Không tìm thấy khoản thu." ...)` và các câu `Không tìm thấy hộ gia đình / nhân khẩu / thanh toán / khoản phải thu / tài khoản.` (nhiều tệp `service/`) | Nêu nguyên nhân nhưng không nói cách khắc phục (hồ sơ đã bị người khác xóa hoặc danh sách cũ) | **Để lại** (xem trạng thái xử lý): xảy ra hiếm; 4 test kiểm chuỗi chính xác |
| R-15 | Thấp | `ui/ResidentFormDialog.java:56` ("Số CCCD/CMND") và `service/ResidentValidator.java:38`, so với cột "Số giấy tờ" ở `ui/ResidentSearchPanel.java:39` | Hai tên cho cùng một dữ liệu | **Để lại**: ô nhập thật sự chỉ nhận CCCD (12 số) / CMND (9 số), còn cột hiển thị dùng tên chung theo AC-US35 ("số giấy tờ tùy thân"); chờ PO |
| R-16 | Thấp | `service/ReceivableExplanation.java:56` (`plain(raw)`) | Kết quả phép nhân hiện tối đa 4 chữ số thập phân ("474.382,725 đ") không qua `Money.format` | **Không phải lỗi, để lại**: `Money.format` làm tròn 2 chữ số và sẽ giấu đúng phần lẻ mà câu giải thích cần cho thấy (AC-US20-01); đã dùng cùng dấu chấm / phẩy kiểu Việt Nam |
| R-17 | Thấp | `service/Money.java:32` (`" đ"`) | AC-US40-02 viết "đơn vị VND"; ứng dụng viết "7.000 đ" | **Để lại**: "đ" là ký hiệu đồng thông dụng ở Việt Nam, đã chọn từ Sprint 2; chờ PO xác nhận (xem `Luu_Y_Cho_PO_S3.md`) |
| R-18 | Thấp | `service/BackupFormat.java:243-364` (câu `invalid(...)`) | Lỗi tệp sao lưu có số dòng, "mã băm không khớp", "kiểu cột": hơi kỹ thuật | **Để lại**: đã bằng tiếng Việt, nêu rõ tệp bị hỏng / sai phiên bản; số dòng giúp người hỗ trợ xác định tệp hỏng |
| R-19 | Thấp | Nhãn `Ngày ... (dd/MM/yyyy)` ở 9 ô thuộc 7 form | Gợi ý định dạng bằng chữ tiếng Anh `dd/MM/yyyy` | **Để lại**: đúng định dạng đã chốt từ Sprint 1, có kèm ví dụ ở thông báo lỗi; đổi sang "ngày/tháng/năm" cần PO duyệt chữ trên mọi form |
| R-20 | Thấp | `Trạng thái` (đóng phí) và `Tình trạng` (bản ghi thanh toán còn hiệu lực / đã hủy) ở `PaymentPanel`, `PaymentHistoryPanel`, `HouseholdPaymentHistoryPanel`, `PaymentFormDialog` | Hai từ gần nghĩa trên cùng màn hình | **Để lại**: hai khái niệm khác nhau (trạng thái đóng phí của khoản phải thu / tình trạng hiệu lực của một lần thu), việc dùng hai từ là có chủ đích |

Các mục đã kiểm tra và **không thấy vấn đề** (để người xác nhận biết phạm vi đã rà):

- Nhãn, menu, tiêu đề cột, nút và tiêu đề hộp thoại ở cả 41 tệp `ui/`: có dấu, thuật ngữ nhất quán (Hộ gia đình, Căn hộ, Khoản thu, Khoản phải thu, Thanh toán, Nhân khẩu); không có chữ tiếng Anh nào khác ngoài các mục trên (mã `OK`, `In...` là tiếng Việt).
- Tên các giá trị liệt kê hiển thị (`FeeType`, `CollectionStatus`, `PaymentRecordStatus`, `Role`, `Gender`, `MovementType`...) đều có `toString()` tiếng Việt và giao diện dùng chúng.
- Số tiền: 100% chỗ hiển thị trong màn hình, biên lai, thống kê, thông báo lỗi và tóm tắt sao lưu đi qua `Money.format` (trừ R-16).
- Ngày: không có ngày ISO hiện ra người dùng.
- Thông báo lỗi do `Ui.describe` tạo: lỗi không lường trước chỉ hiện câu chung tiếng Việt, chi tiết ghi log; `LoginFailedException` dùng một câu chung; lỗi theo trường hiện cạnh ô nhập.
<!-- <<< [S3-T32] kết thúc -->

<!-- >>> [S3-T33] bắt đầu: trạng thái xử lý các mục rà soát R-01 đến R-20 (áp dụng sửa, US-40) -->
## 3. Trạng thái xử lý (S3-T33)

Kết quả sau khi áp dụng: `./mvnw -o test` giữ nguyên 352 test xanh (chưa gồm các test hồi quy / quyền của T35 đến T38 làm sau); không đổi hành vi nghiệp vụ, chỉ đổi chữ hiển thị.
Cách bọc vùng: dòng cũ của Sprint 1 / 2 được tách vùng cũ, phiên bản mới nằm trong vùng `[S3-T33]` (mẫu của `MainFrame` Sprint 2). **Ngoại lệ:** các dòng thuộc vùng Sprint 3 của khối trước (`BackupService`, R-05 đến R-07) được **sửa tại chỗ trong vùng `[S3-T22]` / `[S3-T23]`**, không tách thành vùng `[S3-T33]`: tách sẽ để lại "lỗ" ở bước 22 / 23 (câu `throw` bị cắt đôi) vì bộ sinh commit chỉ suy ra phần xóa bằng so sánh với `sprint2_code`, mà các dòng này không có ở đó. Hệ quả: các bước 22 / 23 đã mang sẵn bản chữ mới; hành vi và phần chữ mà test kiểm vẫn như cũ.

| Mã | Trạng thái | Đã làm / lý do để lại |
|---|---|---|
| R-01 | Đã sửa | `ReceivablePanel.java`: ô "Cách làm tròn" dùng `description()` (vùng `[S3-T33]`) |
| R-02 | Đã sửa | `ReceivableExplanation.roundingNote`: bỏ mã `VND_HALF_UP`, chỉ nêu mô tả; `ReceivableExplainTest` AC-US20-01 đổi sang kiểm câu mô tả và kiểm **không** còn mã nội bộ (vùng thay thế `[S3-T33]`) |
| R-03 | Đã sửa | `ReceivableGenerateDialog.java`: nhãn "Quy tắc làm tròn (mặc định)" |
| R-04 | Đã sửa (chưa nhìn bằng mắt) | `Ui.useVietnameseStandardTexts()` đặt chữ tiếng Việt cho các khóa `OptionPane.*` và `FileChooser.*` của `UIManager`, gọi một lần ở `App.start` sau `setLookAndFeel`. **Chưa kiểm được bằng giao diện thật** (không có người mở màn hình): giao diện Windows có thể bỏ qua một số khóa của hộp chọn tệp; cần người thật mở hộp thoại Sao lưu / Khôi phục để xác nhận |
| R-05 | Đã sửa | `BackupService.restore`: bỏ `Chi tiết: ...` thô; chi tiết ghi `Logger`; giữ cụm "dữ liệu hiện tại được giữ nguyên" |
| R-06 | Đã sửa | `BackupService` (ghi và đọc tệp): thay chữ của hệ điều hành bằng gợi ý tiếng Việt, chi tiết ghi `Logger`; giữ cụm "Không ghi được tệp sao lưu" |
| R-07 | Đã sửa | `BackupService`: dùng `BackupSummary.label(...)` thay tên bảng |
| R-08 | Đã sửa | `PaymentReceiptDialog.java`: câu chung tiếng Việt, chi tiết ghi `Logger` |
| R-09 | Đã sửa | `HouseholdPanel`, `HouseholdSearchPanel`, `HouseholdDetailDialog` dùng `Money.formatNumber` ("72,5"); ô nhập của form sửa hộ **giữ nguyên** (đọc lại bằng `parseArea`) |
| R-10 | Đã sửa | `PaymentReceipt`: `dd/MM/uuuu HH:mm`; không test nào kiểm chuỗi cũ |
| R-11 | Đã sửa | Cột "Người thu" ở `PaymentPanel` và `PaymentHistoryPanel` |
| R-12 | Đã sửa | Ba câu báo trùng (số căn hộ, tên đăng nhập, khoản thu) thêm câu cách khắc phục; các test dùng `contains` nên không đổi |
| R-13 | **Để lại** | Lỗi khởi động còn kèm "Chi tiết kỹ thuật": ứng dụng chưa ghi nhật ký ra tệp nên đây là cách duy nhất để người cài đặt chẩn đoán cấu hình MySQL; chỉ hiện lúc khởi động, không có câu SQL hay stack trace của nghiệp vụ. Đề xuất ghi chờ PO / nhóm (ghi nhật ký ra tệp rồi mới bỏ chi tiết) |
| R-14 | **Để lại** | Hiếm gặp, 4 test kiểm đúng chuỗi, giá trị thấp |
| R-15 | **Để lại** | Hai tên có lý do khác nhau; chờ PO |
| R-16 | **Để lại (không phải lỗi)** | Cần 4 chữ số thập phân |
| R-17 | **Để lại** | Chờ PO về "đ" hay "VND" |
| R-18, R-19, R-20 | **Để lại** | Xem lý do ở bảng mục 2 |

Chưa làm được trong khối này: chạy thử theo kịch bản người dùng không chuyên (AC-US40-04) và nhìn bằng mắt các màn hình; đó là việc của S3-T34 (người thật).
<!-- <<< [S3-T33] kết thúc -->
