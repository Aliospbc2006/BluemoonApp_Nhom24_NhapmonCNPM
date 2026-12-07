# Ghi chú mã Sprint 3

> File chung của mọi khối việc Sprint 3. **Mỗi khối nối thêm phần của mình, không xóa phần của khối trước.** Mỗi khối có: bảng task → file, API công khai khối sau cần dùng,
> các mục "Sửa trong vùng S1/S2" và điều chưa làm được.
>
> Môi trường kiểm thử: **H2 chế độ MySQL (`TestApp`), chưa chạy trên MySQL 8 thật** (máy không có MySQL). SQL đã viết theo cú pháp chung của hai bên nhưng chưa được kiểm chứng trên MySQL.
>
> Quy ước đánh dấu: `[S3-Txx]`, không lồng vùng. Khi phải thêm mã vào giữa một vùng S1/S2 (hoặc giữa vùng S3 của task trước), **tách** vùng cũ bằng cặp `<<<` / `>>>` rồi đặt vùng mới ở giữa. Nền tảng Sprint 2 xem `Ghi_Chu_Ma_S2.md`.

<!-- >>> [S3-T01][S3-T02][S3-T03][S3-T04] bắt đầu: phần ghi chú mã của khối 1 (US-27 tìm hộ gia đình) -->
## 1. Khối 1 – Tìm hộ gia đình (S3-T01 đến S3-T04): task → file

| Task | Việc | File tạo / sửa |
|---|---|---|
| S3-T01 | Danh sách tất cả hộ theo thứ tự số căn hộ tự nhiên + màn hình Tìm kiếm | `Backend/.../service/HouseholdSearchService.java` (`listAll`, so sánh tự nhiên), `HouseholdSearchRow.java`; `Backend/.../app/AppContext.java` (trường `householdSearch` và lắp ráp, hai vùng riêng); `Frontend/.../ui/HouseholdSearchPanel.java`; `Frontend/.../ui/MainFrame.java` (thay chỗ giữ chỗ "Tìm kiếm", xem mục 1.3) |
| S3-T02 | Tìm theo số căn hộ và tên chủ hộ, không phân biệt hoa thường và dấu; thông báo không tìm thấy | `HouseholdSearchService.search`, `noResultMessage`; `Backend/.../service/SearchText.java` (chuẩn hóa chữ, dùng chung); `HouseholdSearchPanel.java` (ô tìm, nút Tìm, xử lý bấm Tìm; vùng `[S3-T02]`) |
| S3-T03 | Cột tổng số tiền còn nợ trong từng dòng | `Backend/.../dao/HouseholdSearchDao.java` (một truy vấn tổng hợp); `HouseholdSearchService` (`attachOutstanding`, vùng `[S3-T03]` chèn trong `rows`); `HouseholdSearchRow` (`totalOutstanding`); `HouseholdSearchPanel` (cột "Tổng còn nợ", dùng `Money.format`) |
| S3-T04 | Test AC-US27-01..04 và tài liệu S3 khởi đầu | `Backend/src/test/.../service/HouseholdSearchTest.java` (12 test); `docs/Ghi_Chu_Ma_S3.md`, `Ket_Qua_Kiem_Thu_S3.md`, `Luu_Y_Cho_PO_S3.md`, `Ma_Tran_Vai_Tro_S3.md` |

### 1.1 API công khai (khối sau cần dùng)

| API | Ý nghĩa |
|---|---|
| `AppContext.householdSearch` (`HouseholdSearchService`) | Dịch vụ tìm hộ. Mọi hàm kiểm tra quyền ở tầng service (`HOUSEHOLD_VIEW`; thêm `FEE_VIEW` vì có số nợ). |
| `listAll()` → `List<HouseholdSearchRow>` | Tất cả hộ theo thứ tự số căn hộ **tự nhiên** (`2A` trước `10A`, `A-9` trước `A-10`, không phân biệt hoa thường; bằng nhau thì theo mã hộ). Rỗng nếu chưa có hộ. |
| `search(String query)` → `List<HouseholdSearchRow>` | Hộ có số căn hộ **hoặc** tên chủ hộ CHỨA từ khóa; không phân biệt hoa thường và dấu (kể cả `đ`); số căn hộ còn khớp khi bỏ gạch và khoảng trắng (`a101` khớp `A-101`). Từ khóa rỗng hoặc null = `listAll()`. `%` và `_` là chữ thường. Cùng thứ tự với `listAll()`. |
| `HouseholdSearchService.noResultMessage(String query)` | Thông báo khi không có hộ nào phù hợp (AC-US27-03), nêu từ khóa. |
| `HouseholdSearchRow` | `household()`, `id()`, `apartmentNumber()`, `ownerName()`, `totalOutstanding()` (không bao giờ null trong kết quả của service; 0 nếu không nợ). Chỉ service tạo được dòng. |
| `SearchText.fold(String)`, `SearchText.compact(String)` | Chuẩn hóa chữ để so khớp (bỏ dấu, `đ`→`d`, hạ chữ thường, gộp khoảng trắng; `compact` giữ chữ và số). **Tìm nhân khẩu (S3-T19) nên gọi lại hàm này** để mọi nơi tìm kiếm cùng một quy tắc. |
| `HouseholdSearchDao.totalOutstandingByHousehold(Connection)` → `Map<mã hộ, tổng nợ>` | Một câu SQL tổng hợp cho mọi hộ; hộ không nợ không có trong map. Khối thống kê / hộ chưa đóng (S3-T09, T12) có thể tham khảo cách viết, nhưng nợ theo khoản thu vẫn nên gọi `PaymentService.outstandingDues` / `PaymentDao.outstanding`. |

### 1.2 Quy tắc nợ trong cột "Tổng còn nợ" (cùng quy tắc với `PaymentService`)

Tổng, trên các khoản phải thu của khoản thu **bắt buộc**, của `max(phải đóng − tổng thanh toán còn hiệu lực, 0)`; thanh toán đã hủy không tính; khoản tự nguyện không bao giờ là nợ;
khoản phải thu của khoản thu đã ngừng áp dụng **vẫn tính** (giống `PaymentService.outstandingDues`, xem `Luu_Y_Cho_PO_S2.md` C6). Test `ac_us27_01_outstanding_equals_payment_service_for_every_household`
đối chiếu với `PaymentService.totalOutstanding` cho từng hộ. Truy vấn tổng hợp chạy MỘT lần cho mỗi lần tải danh sách (không truy vấn riêng từng hộ).

### 1.3 Sửa trong vùng S1 / S2 (gộp vào bảng chung)

| File | Thay đổi | Ghi chú |
|---|---|---|
| `Frontend/.../ui/MainFrame.java` | Bỏ 4 dòng chỗ giữ chỗ "Tìm kiếm" (dòng mở vùng `[S1-T48]`, `if`, `addScreen` với `PlaceholderPanel`, dấu `}`) | Thay bằng vùng `[S3-T01]` (màn hình `HouseholdSearchPanel`, cùng khóa `"search"`, cùng quyền `HOUSEHOLD_VIEW`, có `Reloadable`); vùng `[S1-T48]` mở lại ngay dưới cho màn hình Thống kê (vẫn là chỗ giữ chỗ cho S3-T13) |
| `Backend/.../app/AppContext.java` | Thêm hai vùng `[S3-T01]` (trường `householdSearch`; dòng lắp ráp) | Không sửa dòng S1/S2 nào; các service Sprint 3 sau thêm vùng của mình ngay dưới hai vùng này |

Màn hình Hộ gia đình (Sprint 1, `HouseholdPanel`) giữ nguyên, kể cả cách sắp thứ tự theo chữ (`HouseholdService.search`); thứ tự tự nhiên chỉ áp dụng cho màn hình Tìm kiếm mới.

### 1.4 Chưa làm được / giới hạn

- Giao diện `HouseholdSearchPanel` chỉ biên dịch, **chưa được mở lên bấm thử bằng tay** (không có người thật trong lần làm này). Test chạy ở tầng service trên H2.
- Chưa chạy `HouseholdSearchDao` trên MySQL 8 thật (câu SQL chỉ dùng `CASE`, `COALESCE`, bảng dẫn xuất và `LEFT JOIN`, cú pháp chung của hai hệ).
- Lọc theo từ khóa làm trong Java sau khi đọc toàn bộ hộ (để không phân biệt dấu, việc `LIKE` của MySQL/H2 không làm được đồng nhất); với khoảng 500 hộ là vừa phải, đo thời gian ở S3-T31.
- Màn hình chưa có nút mở "tổng quan khoản thu của hộ" (S3-T06) và chưa tìm nhân khẩu (S3-T19, S3-T20).
<!-- <<< [S3-T01][S3-T02][S3-T03][S3-T04] kết thúc -->

<!-- >>> [S3-T05][S3-T06][S3-T07][S3-T08] bắt đầu: phần ghi chú mã của khối 2 (US-29 xem khoản thu và lịch sử thanh toán của một hộ) -->
## 2. Khối 2 – Khoản thu và lịch sử thanh toán của một hộ (S3-T05 đến S3-T08): task → file

| Task | Việc | File tạo / sửa |
|---|---|---|
| S3-T05 | Truy vấn trạng thái từng khoản thu của một hộ và lịch sử thanh toán của hộ | `Backend/.../service/HouseholdFeeOverviewService.java` (`overview`, `paymentHistory`, `noFeeMessage`, `noPaymentMessage`), `HouseholdFeeOverview.java`, `HouseholdFeeLine.java`, `HouseholdPaymentRow.java`; `Backend/.../app/AppContext.java` (trường `householdFees` và dòng lắp ráp, hai vùng `[S3-T05]` riêng, ngay dưới vùng `[S3-T01]`). **Không thêm DAO / câu SQL mới**: dựa hoàn toàn vào `PaymentService` |
| S3-T06 | Màn hình tổng quan khoản thu của hộ, mở từ màn hình Tìm kiếm hộ | `Frontend/.../ui/HouseholdFeeOverviewPanel.java` (bảng: khoản thu, kỳ, phải đóng, đã nộp, còn lại, trạng thái, ghi chú; dòng tổng), `HouseholdFeeOverviewDialog.java` (hộp thoại có hai thẻ), `HouseholdSearchPanel.java` (nút "Khoản thu và thanh toán", hàm `showFees`, hai vùng `[S3-T06]` chèn vào giữa vùng `[S3-T01]`) |
| S3-T07 | Danh sách lịch sử thanh toán của hộ, thanh toán đã hủy đánh dấu rõ | `Frontend/.../ui/HouseholdPaymentHistoryPanel.java`; `HouseholdFeeOverviewDialog.java` (thẻ "Lịch sử thanh toán", vùng `[S3-T07]` chèn giữa hai vùng `[S3-T06]`) |
| S3-T08 | Test AC-US29-01..03 | `Backend/src/test/.../service/HouseholdFeeOverviewTest.java` (11 test); phần này của `Ket_Qua_Kiem_Thu_S3.md`, `Luu_Y_Cho_PO_S3.md`, `Ma_Tran_Vai_Tro_S3.md` |

### 2.1 API công khai (khối sau cần dùng)

| API | Ý nghĩa |
|---|---|
| `AppContext.householdFees` (`HouseholdFeeOverviewService`) | Dịch vụ xem khoản thu / lịch sử thanh toán của MỘT hộ. Mọi hàm kiểm tra `HOUSEHOLD_VIEW` **và** `FEE_VIEW` ở tầng service; hộ không tồn tại ném `NotFoundException("Không tìm thấy hộ gia đình.")`. |
| `overview(long householdId)` → `HouseholdFeeOverview` | `household()`, `lines()`, `totalDue()`, `totalPaid()`, `totalRemaining()` (chỉ khoản BẮT BUỘC), `totalVoluntary()` (tổng đóng góp tự nguyện còn hiệu lực), `isEmpty()`. Dòng bắt buộc theo thứ tự sinh khoản phải thu, rồi dòng tự nguyện. |
| `HouseholdFeeLine` | Bọc một `FeeBalance` của `PaymentService`: `feeName()`, `period()`, `voluntary()`, `amountDue()`, `paid()`, `remaining()` (null với khoản tự nguyện), `statusLabel()` ("Đã đóng" / "Đóng một phần" / "Chưa đóng", hoặc `VOLUNTARY_LABEL` = "Tự nguyện (không bắt buộc)"), `cancelledCount()`, `cancelledAmount()`, `cancelledNote()` ("1 thanh toán đã hủy (362.500 đ), không tính là đã đóng"). `balance()` trả bản gốc `FeeBalance`. |
| `paymentHistory(long householdId)` → `List<HouseholdPaymentRow>` | Mọi thanh toán của hộ, **kể cả đã hủy**, mới nhất trước (cùng thứ tự `PaymentService.history`). `HouseholdPaymentRow`: `payment()` (ngày nộp `paidOn`, số tiền `amount`, người thu `recordedBy`, hình thức, khoản thu, kỳ), `cancelled()`, `statusLabel()` ("Còn hiệu lực" / "Đã hủy"), `cancellation()` (bản ghi hủy, null nếu còn hiệu lực), `editCount()`, `note()` ("Hủy: lý do (người, thời điểm)" hoặc "Đã sửa n lần"). |
| `HouseholdFeeOverviewService.noFeeMessage(apartment)`, `noPaymentMessage()` | Thông báo cho hộ chưa có khoản thu / chưa có thanh toán nào. |

Chỗ nối cho khối sau: khối US-30 / US-31 có thể dùng lại `HouseholdFeeLine` hoặc gọi thẳng `PaymentService` như dưới đây; màn hình tổng quan chỉ mở từ Tìm kiếm hộ (`HouseholdFeeOverviewDialog(owner, context, householdId)`, gói `vn.bluemoon.ui`, cùng gói nên màn hình khác trong gói gọi được).

### 2.2 Cách tính (tái sử dụng, không viết lại quy tắc)

- Dòng bắt buộc: `PaymentService.balancesOfHousehold` (đọc `PaymentDao.mandatoryBalances`: phải đóng từ `receivables.amount_due`, đã nộp = tổng thanh toán `ACTIVE`, còn lại = phải đóng trừ đã nộp không âm, trạng thái do `CollectionStatus.of`). **Thanh toán đã hủy không bao giờ được cộng vào "đã nộp"** nên không được tính là đã đóng (AC-US29-03); số liệu trùng với `PaymentService.totalOutstanding` và cột "Tổng còn nợ" của màn hình Tìm kiếm (có test đối chiếu cho cả 5 hộ).
- Số thanh toán đã hủy của từng dòng lấy từ `PaymentService.history` (lọc `CANCELLED`): khoản bắt buộc ghép theo mã khoản phải thu, khoản tự nguyện ghép theo khoản thu. Thanh toán đã hủy của khoản tự nguyện đã ngừng áp dụng (không còn dòng nào) được thêm một dòng 0 để việc hủy vẫn thấy được.
- Lịch sử: `PaymentService.history(hộ, null)` kèm `PaymentService.revisions(hộ, null)` (lý do, người, thời điểm hủy; số lần sửa). Màn hình **chỉ xem**; sửa / hủy / biên lai vẫn ở màn hình Lịch sử thanh toán của Sprint 2.
- `overview` và `paymentHistory` gọi nhiều lần `PaymentService` nên các lần đọc là các giao dịch riêng, không cùng một ảnh chụp dữ liệu: nếu có người hủy thanh toán đúng giữa hai lần đọc, số trên một lần hiển thị có thể lệch một nhịp (đủ ở quy mô một hộ, mở lại hộp thoại / bấm Tải lại là khớp).

### 2.3 Sửa trong vùng S1 / S2 (gộp vào bảng chung)

| File | Thay đổi | Ghi chú |
|---|---|---|
| `Frontend/.../ui/HouseholdSearchPanel.java` | Không có dòng S1/S2; **tách vùng `[S3-T01]` của khối 1 hai chỗ** (sau nút "Chi tiết" và sau hàm `showDetail`) để chèn vùng `[S3-T06]` | Không sửa hay xóa dòng nào của khối 1, chỉ thêm |
| `Backend/.../app/AppContext.java` | Thêm hai vùng `[S3-T05]` (trường `householdFees`; dòng lắp ráp) và dòng `import` | Không sửa dòng S1/S2 nào |

### 2.4 Chưa làm được / giới hạn

- Ba màn hình Swing (`HouseholdFeeOverviewPanel`, `HouseholdPaymentHistoryPanel`, `HouseholdFeeOverviewDialog`) chỉ biên dịch, **chưa được mở lên bấm thử bằng tay** (không có người thật trong lần làm này). Test chạy ở tầng service trên H2.
- Chưa có nút mở từ hộp thoại "Chi tiết hộ" (`HouseholdDetailDialog`, mã Sprint 1, giữ nguyên); chỉ mở từ Tìm kiếm hộ. Nếu PO muốn mở từ cả chi tiết hộ: thêm một nút gọi `new HouseholdFeeOverviewDialog(...)` (cùng gói `ui`).
- Chưa lọc lịch sử theo khoản thu / kỳ / khoảng ngày (là US-30, ngoài khối này).
- Chưa chạy trên MySQL 8 thật; khối này không thêm câu SQL nào (chỉ dùng lại các truy vấn đã có của Sprint 2).
<!-- <<< [S3-T05][S3-T06][S3-T07][S3-T08] kết thúc -->

<!-- >>> [S3-T09][S3-T10][S3-T11] bắt đầu: phần ghi chú mã của khối 3a (US-31 danh sách hộ chưa đóng) -->
## 3. Khối 3a – Hộ chưa đóng (S3-T09 đến S3-T11): task → file

| Task | Việc | File tạo / sửa |
|---|---|---|
| S3-T09 | Truy vấn các hộ còn số tiền lớn hơn 0 của một khoản thu bắt buộc và kỳ, loại khoản tự nguyện | `Backend/.../service/UnpaidHouseholdService.java` (`list`, ba hàm thông báo), `UnpaidHouseholdRow.java`, `UnpaidHouseholdList.java`; `Backend/.../app/AppContext.java` (trường `unpaidHouseholds` và dòng lắp ráp, hai vùng `[S3-T09]` riêng). **Không thêm DAO / câu SQL mới**: gọi `PaymentService.outstandingDues` |
| S3-T10 | Màn hình "Hộ chưa đóng" có bộ lọc khoản thu và kỳ | `Frontend/.../ui/UnpaidHouseholdPanel.java`; `Frontend/.../ui/MainFrame.java` (vùng `[S3-T10]` mới, menu "Hộ chưa đóng", đặt trước vùng `[S3-T01]`) |
| S3-T11 | Test AC-US31-01..03 | `Backend/src/test/.../service/UnpaidHouseholdTest.java` (8 test); phần này của `Ket_Qua_Kiem_Thu_S3.md`, `Luu_Y_Cho_PO_S3.md`, `Ma_Tran_Vai_Tro_S3.md` |

### 3.1 API công khai (khối sau cần dùng)

| API | Ý nghĩa |
|---|---|
| `AppContext.unpaidHouseholds` (`UnpaidHouseholdService`) | Dịch vụ hộ chưa đóng. Kiểm tra `HOUSEHOLD_VIEW` **và** `FEE_VIEW` ở tầng service. |
| `list(long feeId)` → `UnpaidHouseholdList` | Mỗi khoản thu đã gắn với MỘT kỳ (cùng tên khác kỳ là hai khoản thu khác nhau), nên "khoản thu và kỳ" là một `feeId`. `fee()`, `rows()` (theo số căn hộ tự nhiên như màn hình Tìm kiếm), `totalRemaining()`, `isEmpty()`, `emptyMessage()` (null nếu có hộ). Khoản thu tự nguyện luôn cho danh sách rỗng. Khoản thu không tồn tại: `NotFoundException("Không tìm thấy khoản thu.")`. |
| `UnpaidHouseholdRow` | Bọc một `FeeBalance`: `householdId()`, `apartmentNumber()`, `ownerName()`, `amountDue()`, `paid()`, `remaining()` (luôn > 0), `status()` (Chưa đóng hoặc Đóng một phần). |
| `UnpaidHouseholdService.voluntaryMessage(fee)`, `noReceivableMessage(fee)`, `allPaidMessage(fee)` | Ba thông báo khi danh sách rỗng: khoản tự nguyện (AC-US31-03), chưa sinh khoản phải thu, mọi hộ đã đóng đủ (AC-US31-02). |

### 3.2 Cách tính (tái sử dụng, không viết lại quy tắc nợ)

`list` gọi `PaymentService.outstandingDues(feeId)` (đọc `PaymentDao.outstanding`, chỉ khoản bắt buộc, chỉ thanh toán còn hiệu lực), rồi chỉ sắp xếp. Vì vậy thanh toán đã hủy không được tính là đã đóng,
thanh toán đã sửa tính theo số tiền hiện hành, và số liệu trùng với màn hình Thanh toán, cột "Tổng còn nợ" của Tìm kiếm hộ và Thống kê (`FeeStatisticsService`, mục 4). Khi danh sách rỗng, một truy vấn
`PaymentService.balancesOfFee` phân biệt "chưa sinh khoản phải thu" với "mọi hộ đã đóng đủ".

### 3.3 Sửa trong vùng S1 / S2 (gộp vào bảng chung)

| File | Thay đổi | Ghi chú |
|---|---|---|
| `Frontend/.../ui/MainFrame.java` | Thêm vùng `[S3-T10]` (menu "Hộ chưa đóng") ngay trên vùng `[S3-T01]` | Không sửa dòng S1/S2 nào |
| `Backend/.../app/AppContext.java` | Thêm hai vùng `[S3-T09]` (trường `unpaidHouseholds`; dòng lắp ráp) và dòng `import` | Không sửa dòng S1/S2 nào |

### 3.4 Chưa làm được / giới hạn

- `UnpaidHouseholdPanel` chỉ biên dịch, **chưa được mở lên bấm thử bằng tay** (không có người thật trong lần làm này). Test chạy ở tầng service trên H2.
- Hộ chưa có khoản phải thu cho khoản thu đó (chưa bấm "Sinh khoản phải thu") không có trong danh sách (xem `Luu_Y_Cho_PO_S3.md` mục 3.3).
- Chưa có nút "Nhắc / xuất danh sách" (ngoài phạm vi US-31); chưa chạy trên MySQL 8 thật (khối này không thêm SQL).
<!-- <<< [S3-T09][S3-T10][S3-T11] kết thúc -->

<!-- >>> [S3-T12][S3-T13][S3-T14][S3-T15] bắt đầu: phần ghi chú mã của khối 3b (US-32 thống kê thu phí) -->
## 4. Khối 3b – Thống kê thu phí (S3-T12 đến S3-T15): task → file

| Task | Việc | File tạo / sửa |
|---|---|---|
| S3-T12 | Tổng phải thu / đã thu / còn lại theo khoản thu và theo tháng; quyền `REPORT_VIEW` | `Backend/.../service/FeeStatisticsService.java`, `CollectionFigures.java`, `FeeCollectionStat.java`, `MonthCollectionStat.java`; `Permission.java` (hằng `REPORT_VIEW`, vùng riêng), `PermissionMatrix.java` (Thủ quỹ thêm `REPORT_VIEW`, khối `static` riêng); `AppContext.java` (trường `feeStatistics`, dòng lắp ráp, hai vùng `[S3-T12]`); `Backend/src/test/.../PermissionTest.java` (tập quyền mong đợi của Thủ quỹ thêm `REPORT_VIEW`, vùng `[S3-T12]`) |
| S3-T13 | Màn hình Thống kê thu phí dạng bảng, thay chỗ giữ chỗ "Thống kê" | `Frontend/.../ui/FeeStatisticsPanel.java` (hai thẻ: theo khoản thu và kỳ, theo tháng; dòng tổng); `Frontend/.../ui/MainFrame.java` (vùng `[S3-T13]` thay chỗ giữ chỗ, cùng khóa `"stats"`) |
| S3-T14 | Đối chiếu thống kê với danh sách thanh toán trên dữ liệu trình diễn | `Backend/src/test/.../service/FeeStatisticsReconciliationTest.java` (2 test; ghi `Backend/target/doi_chieu_thong_ke_s3_*.txt`); biên bản nháp trong `Ket_Qua_Kiem_Thu_S3.md` |
| S3-T15 | Test AC-US32-01..03 | `Backend/src/test/.../service/FeeStatisticsTest.java` (8 test) |

### 4.1 API công khai (khối sau cần dùng)

| API | Ý nghĩa |
|---|---|
| `AppContext.feeStatistics` (`FeeStatisticsService`) | Mọi hàm kiểm tra `REPORT_VIEW` **và** `FEE_VIEW` ở tầng service. Chưa đăng nhập: `AuthenticationRequiredException`. |
| `byFee()` → `List<FeeCollectionStat>` | Mỗi khoản thu (kể cả đã ngừng áp dụng và khoản chưa có khoản phải thu: số 0) một dòng; kỳ mới nhất trước, kỳ không theo tháng sau cùng; cùng kỳ theo tên rồi mã. `fee()`, `figures()`, `voluntary()`, `month()` (null nếu kỳ không dạng tháng). |
| `forFee(long feeId)` → `FeeCollectionStat` | Một khoản thu; không tồn tại: `NotFoundException`; chưa có dữ liệu: `CollectionFigures.ZERO`. |
| `byMonth()` → `List<MonthCollectionStat>` | Cộng các khoản thu cùng THÁNG CỦA KỲ ("MM/yyyy" hoặc "M/yyyy", tháng 1-12); tháng mới nhất trước; kỳ không có dạng tháng (ví dụ "Đợt Tết 2027") gom vào dòng `OTHER_LABEL` cuối cùng. `month()`, `label()`, `feeCount()`, `figures()`. |
| `forMonth(YearMonth)` → `MonthCollectionStat` | Một tháng; tháng chưa có khoản thu nào cho số liệu 0, không lỗi. |
| `total()` → `CollectionFigures` | Cộng mọi khoản thu. |
| `FeeStatisticsService.monthOf(String kỳ)` | Hàm dùng chung đọc tháng từ kỳ (null nếu không dạng tháng). |
| `CollectionFigures` | `totalDue()`, `mandatoryCollected()`, `voluntaryCollected()`, `totalCollected()` (= hai khoản trước cộng lại), `totalRemaining()`, `receivableCount()`, `paidCount()`, `partialCount()`, `unpaidCount()`, `owingCount()` (đóng một phần + chưa đóng), `contributionCount()`, `plus(...)`, `ZERO`. Phải thu / còn lại / số khoản chỉ tính khoản BẮT BUỘC; khoản tự nguyện chỉ có số đã thu và số lượt đóng góp. |
| `Permission.REPORT_VIEW` ("Xem thống kê thu phí") | Quản trị (mọi quyền) và Thủ quỹ; xem `Ma_Tran_Vai_Tro_S3.md`. Khối US-33 (thống kê đợt tự nguyện) và US-34 (thống kê nhân khẩu) nên dùng lại quyền này. |

### 4.2 Cách tính

- Hai truy vấn tổng hợp cho MỌI khoản thu cùng lúc: `PaymentDao.mandatoryBalances(null, null, null)` và `PaymentDao.voluntaryContributions(null, null)`, nên không truy vấn riêng từng khoản thu / hộ. Cả hai chỉ cộng thanh toán `ACTIVE`:
  thanh toán đã hủy không bao giờ tính, thanh toán đã sửa tính theo số tiền hiện hành (sửa ghi đè `payments.amount`, giá trị cũ nằm ở `payment_revisions`).
- Đã thu = thanh toán bắt buộc + đóng góp tự nguyện còn hiệu lực = tổng mọi thanh toán còn hiệu lực trong danh sách thanh toán (AC-US32-02; test đối chiếu ở S3-T14). Còn lại = cộng từng khoản phải thu `max(phải đóng − đã nộp, 0)`, trùng `PaymentService.outstandingDues`.
- Ba số đếm "đã đóng / đóng một phần / chưa đóng" đếm theo khoản phải thu (một hộ trong một khoản thu và kỳ); với MỘT khoản thu đó chính là số hộ.
- Các hàm công khai đọc lại số liệu mỗi lần gọi (hai lần đọc: danh sách khoản thu rồi số dư), không cùng một ảnh chụp: nếu có người ghi thanh toán đúng giữa hai lần đọc số có thể lệch một nhịp; bấm "Tải lại" là khớp.

### 4.3 Sửa trong vùng S1 / S2 (gộp vào bảng chung)

| File | Thay đổi | Ghi chú |
|---|---|---|
| `Frontend/.../ui/MainFrame.java` | Bỏ 3 dòng chỗ giữ chỗ "Thống kê" (dòng mở vùng `[S1-T48]`, `addScreen` với `PlaceholderPanel` hai dòng, dấu đóng vùng) | Thay bằng vùng `[S3-T13]` (màn hình `FeeStatisticsPanel`, cùng khóa `"stats"`, có `Reloadable`); menu chỉ hiện với `REPORT_VIEW`. Nhánh `show("stats")` khi không có `HOUSEHOLD_VIEW` (mã S1) trở thành không làm gì nếu thiếu `REPORT_VIEW`; hiện cả hai vai trò đều có `HOUSEHOLD_VIEW` nên không xảy ra. `PlaceholderPanel` không còn dùng ở đâu nhưng giữ nguyên file |
| `Backend/.../service/PermissionMatrix.java` | Thêm khối `static` riêng (vùng `[S3-T12]`) thêm `REPORT_VIEW` vào tập của Thủ quỹ | Không sửa dòng S1 nào |
| `Backend/.../service/Permission.java` | Thêm hằng `REPORT_VIEW` ở vùng `[S3-T12]` | Không sửa dòng S1 nào |
| `Backend/src/test/.../PermissionTest.java` | Hằng `TREASURER_ALLOWED` (vùng `[S1-T45][S1-T49]`) viết lại trong vùng `[S3-T12]` có thêm `REPORT_VIEW`; vùng `[S1-T45][S1-T49]` tách đôi | Bắt buộc vì test duyệt mọi `Permission` đối chiếu với tập quyền Thủ quỹ |
| `Backend/.../app/AppContext.java` | Thêm hai vùng `[S3-T12]` (trường `feeStatistics`; dòng lắp ráp) và dòng `import` | Không sửa dòng S1/S2 nào |

### 4.4 Chưa làm được / giới hạn

- `FeeStatisticsPanel` chỉ biên dịch, **chưa được mở lên bấm thử bằng tay**; không có biểu đồ (theo yêu cầu). Màn hình hiện mọi khoản thu và mọi tháng trong hai bảng, chưa có ô chọn một khoản thu / một tháng; "một khoản thu và một kỳ được chọn" của AC-US32-01 được đáp ứng bằng dòng của khoản thu đó trong bảng (và `forFee` / `forMonth` ở tầng service).
- "Theo tháng" là tháng của KỲ khoản thu, chưa phải tháng nộp tiền (xem `Luu_Y_Cho_PO_S3.md` mục 4.2). Chưa xuất file báo cáo.
- Chưa chạy trên MySQL 8 thật; khối này không thêm SQL (dùng lại hai truy vấn của Sprint 2).
<!-- <<< [S3-T12][S3-T13][S3-T14][S3-T15] kết thúc -->

<!-- >>> [S3-T16][S3-T17][S3-T18][S3-T19][S3-T20][S3-T21] bắt đầu: phần ghi chú mã của khối 4 (US-33 thống kê đợt đóng góp tự nguyện, US-28 tìm nhân khẩu) -->
## 5. Khối 4 – Đợt đóng góp tự nguyện và tìm nhân khẩu (S3-T16 đến S3-T21): task → file

| Task | Việc | File tạo / sửa |
|---|---|---|
| S3-T16 | Tổng số tiền và danh sách hộ đóng góp (hộ, số tiền, ngày) của từng đợt tự nguyện, không tính thanh toán đã hủy | `Backend/.../service/ContributionStatisticsService.java` (`periods`, `forFee`, hai hàm thông báo), `ContributionSummary.java`, `ContributionReport.java`, `ContributionRow.java`; `Backend/.../app/AppContext.java` (trường `contributions` và dòng lắp ráp, hai vùng `[S3-T16]` riêng). **Không thêm DAO / câu SQL mới**: dùng `PaymentDao.voluntaryContributions` và `PaymentDao.list` |
| S3-T17 | Màn hình Thống kê đợt đóng góp (menu mới "Đóng góp tự nguyện", cùng quyền `REPORT_VIEW`) | `Frontend/.../ui/ContributionStatisticsPanel.java`; `Frontend/.../ui/MainFrame.java` (vùng `[S3-T17]` mới). **Không sửa `FeeStatisticsPanel`** (tránh xung đột với khối 3b) |
| S3-T18 | Test AC-US33-01..02 | `Backend/src/test/.../service/ContributionStatisticsTest.java` (9 test) |
| S3-T19 | `ResidentSearchService` tìm nhân khẩu theo họ tên và thông tin cơ bản, kèm hộ gia đình | `Backend/.../service/ResidentSearchService.java` (`search`, `noResultMessage`, `idNumberText`), `ResidentSearchRow.java`; `AppContext.java` (trường `residentSearch` và dòng lắp ráp, hai vùng `[S3-T19]` riêng); dùng lại `SearchText` và `HouseholdSearchService.naturalCompare` |
| S3-T20 | Màn hình Tìm nhân khẩu (menu mới "Tìm nhân khẩu", quyền `RESIDENT_VIEW`) | `Frontend/.../ui/ResidentSearchPanel.java`; `MainFrame.java` (vùng `[S3-T20]` mới) |
| S3-T21 | Test AC-US28-01..02 | `Backend/src/test/.../service/ResidentSearchTest.java` (9 test) |

### 5.1 API công khai (khối sau cần dùng)

| API | Ý nghĩa |
|---|---|
| `AppContext.contributions` (`ContributionStatisticsService`) | Mọi hàm kiểm tra `REPORT_VIEW` **và** `FEE_VIEW` ở tầng service. Chưa đăng nhập: `AuthenticationRequiredException`. |
| `periods()` → `List<ContributionSummary>` | MỌI đợt tự nguyện (kể cả đã ngừng áp dụng và đợt chưa có đóng góp: số 0), hạn gần nhất trước (thứ tự của `FeeService.list`), bằng MỘT truy vấn tổng hợp. `fee()`, `total()`, `contributorCount()` (số hộ), `paymentCount()` (số lần), `isEmpty()`. |
| `forFee(long feeId)` → `ContributionReport` | `fee()`, `total()`, `contributors()` (`List<ContributionRow>`, theo số căn hộ tự nhiên), `contributorCount()`, `isEmpty()`, `emptyMessage()` (null nếu có người đóng góp). Khoản thu không tồn tại: `NotFoundException("Không tìm thấy khoản thu.")`; khoản thu BẮT BUỘC: `ValidationException` (khóa `fee`). |
| `ContributionRow` | Một HỘ (không phải một thanh toán): `householdId()`, `apartmentNumber()`, `ownerName()`, `total()` (tổng các lần còn hiệu lực), `paymentCount()`, `firstPaidOn()`, `lastPaidOn()`, `hasMultiplePayments()`. |
| `ContributionStatisticsService.noContributionMessage(fee)`, `notVoluntaryMessage(fee)` | Thông báo đợt chưa có đóng góp; thông báo khi chọn nhầm khoản bắt buộc. |
| `AppContext.residentSearch` (`ResidentSearchService`) | Kiểm tra `RESIDENT_VIEW` ở tầng service. |
| `search(String query)` → `List<ResidentSearchRow>` | Nhân khẩu có HỌ TÊN chứa từ khóa, hoặc ngày sinh (dd/MM/yyyy) hay số căn hộ (kể cả khi bỏ gạch, `b202` khớp `B-202`) chứa từ khóa; không phân biệt hoa thường và dấu (kể cả `đ`). Từ khóa rỗng hoặc null = mọi nhân khẩu. `%` và `_` là chữ thường. Kể cả người đã rời đi. Kết quả theo họ tên (không dấu), cùng tên thì theo số căn hộ tự nhiên rồi mã nhân khẩu. **Không tìm theo số giấy tờ.** |
| `ResidentSearchRow` (record) | `residentId()`, `fullName()`, `dateOfBirth()`, `gender()`, `relationToOwner()`, `status()` (cư trú hôm nay), `householdId()`, `apartmentNumber()`, `ownerName()`, `householdText()`, và **`idNumberText()`** (chữ HIỂN THỊ số giấy tờ). Dòng KHÔNG chứa số giấy tờ thật. |
| `ResidentSearchService.noResultMessage(query)` | Thông báo "Không tìm thấy nhân khẩu nào phù hợp với ..." (AC-US28-02). |

### 5.2 Điểm nối cho S3-T26 / S3-T27 (che số giấy tờ)

Việc hiển thị số giấy tờ của màn hình tìm nhân khẩu gom về **MỘT hàm**: `ResidentSearchService.idNumberText(Resident)` (hàm `private`, vùng `[S3-T19]` riêng, ngay dưới hàm tạo). Hiện trả số đã lưu, rỗng nếu chưa có.
S3-T26 / S3-T27 chỉ cần thay hàm này trong vùng của mình (bọc phiên bản mới trong vùng `[S3-T26]` / `[S3-T27]`, xóa bản cũ): có `context` (quyền `ID_VIEW_FULL`) sẵn trong service. Giao diện (`ResidentSearchPanel`, cột "Số giấy tờ") chỉ đọc `row.idNumberText()` nên **không phải sửa**.
`ResidentSearchRow` cố ý không có trường số giấy tờ thật nên mọi đường hiển thị đều đi qua hàm trên. Test `ResidentSearchTest.empty_query_lists_everyone_and_id_number_is_not_searchable` chỉ kiểm tra đuôi số (`0001`) và chuỗi rỗng cho người không có số, nên vẫn đúng sau khi che; S3-T28 nên bổ sung test che / quyền riêng.
Các danh sách nhân khẩu cũ (Sprint 1: `ResidentTablePanel`, `ResidentService.listAll`) **không hiển thị số giấy tờ trong bảng** (chỉ hộp thoại sửa nhân khẩu có số, dành cho người có `RESIDENT_EDIT`): S3-T26 cần quyết định có che trong hộp thoại sửa hay không.

### 5.3 Cách tính

- Đợt đóng góp: `periods()` gộp `PaymentDao.voluntaryContributions(null, null)` (một truy vấn, chỉ thanh toán `ACTIVE`) theo khoản thu; `forFee` đọc `PaymentDao.list(null, feeId)` (một truy vấn) rồi **chỉ giữ thanh toán `ACTIVE`** và gộp theo hộ (tổng, số lần, ngày sớm nhất / muộn nhất). Thanh toán đã hủy không tính; thanh toán đã sửa tính theo số tiền và ngày hiện hành. Test đối chiếu với danh sách thanh toán, `PaymentService.balanceOf` và `FeeStatisticsService.forFee` / `total` (US-32): cùng số liệu.
- Hộ chưa đóng góp không có dòng và không là nợ (AC-US33-02): `PaymentService.outstandingDues` và `UnpaidHouseholdService.list` của đợt tự nguyện luôn rỗng (có test).
- Tìm nhân khẩu: đọc mọi hộ và mọi nhân khẩu bằng `ResidentViewBuilder.forAll` (cùng bộ dựng trạng thái cư trú với màn hình Nhân khẩu: vài truy vấn, không truy vấn theo từng nhân khẩu), rồi lọc trong Java bằng `SearchText` (cùng lý do với tìm hộ: `LIKE` của MySQL và H2 không bỏ dấu đồng nhất). Đo thời gian với khoảng 500 hộ ở S3-T31.

### 5.4 Sửa trong vùng S1 / S2 (gộp vào bảng chung)

| File | Thay đổi | Ghi chú |
|---|---|---|
| `Frontend/.../ui/MainFrame.java` | Thêm hai vùng mới `[S3-T17]` (menu "Đóng góp tự nguyện") và `[S3-T20]` (menu "Tìm nhân khẩu"), đặt ngay dưới vùng `[S3-T13]` | Không sửa dòng S1/S2/S3 nào có sẵn. Màn hình "Nhân khẩu" (Sprint 1, có ô tìm theo tên hoặc căn hộ không bỏ dấu) giữ nguyên |
| `Backend/.../app/AppContext.java` | Thêm bốn vùng (`[S3-T16]` và `[S3-T19]`: trường; dòng lắp ráp) và hai dòng `import` | Không sửa dòng S1/S2 nào |

### 5.5 Chưa làm được / giới hạn

- Hai màn hình Swing (`ContributionStatisticsPanel`, `ResidentSearchPanel`) chỉ biên dịch, **chưa được mở lên bấm thử bằng tay** (không có người thật trong lần làm này). Test chạy ở tầng service trên H2.
- Màn hình đợt đóng góp chỉ hiện danh sách theo hộ; chưa có danh sách từng lần đóng góp riêng lẻ (số tiền và ngày của từng lần), chưa xuất file báo cáo.
- Màn hình tìm nhân khẩu chưa có nút xem lịch sử biến động của người đó (đã có ở màn hình Nhân khẩu); có nút "Chi tiết hộ" mở hộp thoại chi tiết hộ của Sprint 1 (ẩn nếu không có `HOUSEHOLD_VIEW`).
- Chưa chạy trên MySQL 8 thật; khối này không thêm SQL (dùng lại hai truy vấn của Sprint 2). Chưa đo hiệu năng trên dữ liệu lớn (S3-T31).
<!-- <<< [S3-T16][S3-T17][S3-T18][S3-T19][S3-T20][S3-T21] kết thúc -->












