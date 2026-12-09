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

<!-- >>> [S3-T22][S3-T23][S3-T24][S3-T25] bắt đầu: phần ghi chú mã của khối 5 (US-38 sao lưu và khôi phục dữ liệu) -->
## 6. Khối 5 – Sao lưu và khôi phục dữ liệu (S3-T22 đến S3-T25): task → file

| Task | Việc | File tạo / sửa |
|---|---|---|
| S3-T22 | Sao lưu MỌI bảng bằng MỘT thao tác vào một tệp có dấu thời gian; menu Hệ thống > "Sao lưu dữ liệu..."; quyền `BACKUP_RESTORE` | `Backend/.../service/BackupService.java` (`TABLES`, `backup`, `writeBackup`, `fileName`), `BackupFormat.java` (định dạng tệp, bộ ghi, thoát chuỗi), `BackupSummary.java`, `BackupResult.java`; `Permission.java` (hằng `BACKUP_RESTORE`, vùng riêng); `AppContext.java` (trường `backups` và dòng lắp ráp); `Frontend/.../ui/BackupActions.java` (`backup`); `MainFrame.java` (mục menu) |
| S3-T23 | Khôi phục có xác nhận, một giao dịch; phiên đăng nhập kết thúc sau khôi phục | `BackupService.preview`, `restore`, `RESTORE_WARNING`; `BackupFormat.parse` (bộ đọc và kiểm tra); `BackupActions.restore`; `MainFrame.java` (mục "Khôi phục dữ liệu...") |
| S3-T24 | Sao lưu theo lịch (tùy chọn) | `Backend/.../service/BackupScheduler.java`; `Backend/.../config/BackupSchedule.java`; `AppConfig.backupSchedule()` và `backupDir()`; `AppContext.backupScheduler`; `Frontend/.../ui/App.java` (`startScheduledBackup`); `bluemoon.local.properties.example`; `.gitignore` |
| S3-T25 | Test AC-US38-01..04 | `Backend/src/test/.../service/BackupRestoreTest.java` (13 test), `BackupSchedulerTest.java` (6 test); `docs/Ket_Qua_Kiem_Thu_S3.md` |

**Về thẻ của `Permission.BACKUP_RESTORE`:** đề bài đặt việc thêm quyền ở T24, nhưng `BackupService.backup` (T22) đã phải kiểm quyền và menu (T22) đã phải gọi `session.can(...)`, mà mỗi vùng phải biên dịch được ở bước của nó. Vì vậy vùng khai báo hằng ở `Permission.java` mang thẻ **`[S3-T22]`**. `PermissionMatrix` **không đổi mã**: Quản trị đã có `EnumSet.allOf`, Thủ quỹ không được liệt kê quyền này. `PermissionTest` không phải sửa vì test duyệt mọi `Permission.values()` và tự suy ra ô cấm của Thủ quỹ từ tập `TREASURER_ALLOWED`.

### 6.1 API công khai (khối sau cần dùng)

| API | Ý nghĩa |
|---|---|
| `AppContext.backups` (`BackupService`) | Mọi hàm công khai kiểm `Permission.BACKUP_RESTORE` ở tầng service. Chưa đăng nhập: `AuthenticationRequiredException`; Thủ quỹ: `AccessDeniedException`. |
| `BackupService.TABLES` | Danh sách MỌI bảng theo thứ tự khóa ngoại (bảng cha trước). **Thêm bảng mới ở sprint sau thì phải thêm vào đây**; test `backup_table_list_equals_real_tables` so với bảng thật của CSDL nên quên thì test đỏ. Script 12 (chỉ mục, T30) không thêm bảng nên không ảnh hưởng. |
| `backup(Path directory)` → `BackupResult` | Tạo thư mục nếu chưa có; ghi `bluemoon_backup_yyyyMMdd_HHmmss.bmbak` (đồng hồ của ứng dụng, múi giờ Việt Nam); trùng giây thì thêm `_2`, `_3`. `BackupResult`: `file()`, `fileName()`, `summary()`. |
| `BackupSummary` | `createdAt()`, `rowCounts()` (map bảng → số bản ghi, theo thứ tự `TABLES`), `rowCount(bảng)`, `totalRows()`, `totalCollected()` (tổng cột `amount` của thanh toán còn hiệu lực, bằng `FeeStatisticsService.total().totalCollected()`), `describe()` (chữ tiếng Việt, tiền theo `Money.format`). |
| `preview(Path)` → `BackupSummary` | Đọc và kiểm tra TOÀN BỘ tệp (không đổi dữ liệu, không kết thúc phiên); cho người dùng xem trước khi xác nhận. Tệp sai: `ValidationException` (khóa `file`). |
| `restore(Path, boolean confirmed)` → `BackupSummary` | `confirmed = false`: `ValidationException` (khóa `confirm`, kèm cảnh báo), không đổi gì. Thành công: **kết thúc phiên đăng nhập** (`SessionContext.end()`). Lỗi: CSDL và phiên giữ nguyên. |
| `BackupService.RESTORE_WARNING` | Đoạn cảnh báo (ba dòng) mà giao diện hiện trước khi người dùng xác nhận. |
| `BackupScheduler` | `isDue(lịch, lần sao lưu gần nhất, bây giờ)` (hàm thuần, `static`), `latestBackupTime(Path)` (đọc dấu thời gian trong TÊN tệp), `start()`, `stop()`, `lastError()`. `runIfDue(now)` chỉ dùng trong gói. |
| `AppConfig.backupSchedule()` → `BackupSchedule` (`OFF`, `DAILY`), `AppConfig.backupDir()` → `Path` | Cấu hình `backup.schedule` (mặc định `daily`) và `backup.dir` (mặc định `backups`). Giá trị `backup.schedule` lạ: `IllegalArgumentException` tiếng Việt ngay khi tạo `AppContext`. |

### 6.2 Định dạng tệp sao lưu (`BackupFormat`)

Văn bản UTF-8, mỗi dòng một bản ghi, các trường cách nhau bằng dấu tab, KHÔNG dùng thư viện ngoài (không JSON, không ZIP):
`BLUEMOON-BACKUP<TAB>1`, `created<TAB>thời điểm`, rồi với từng bảng theo thứ tự khóa ngoại: `table<TAB>tên`, `columns<TAB>tên:KIỂU...`, các dòng `row<TAB>giá trị...`, `endtable<TAB>tên<TAB>số bản ghi`; dòng cuối `end<TAB>sha256=<mã băm của mọi byte đứng trước>`.
Kiểu theo mã `java.sql.Types` (không theo tên kiểu vì H2 và MySQL đặt tên khác): `INT` (BIGINT, INTEGER...), `DEC` (DECIMAL, ghi bằng `toPlainString` nên giữ số chữ số lẻ: `12.30`), `STR`, `DATE`, `TS` (DATETIME, đọc bằng `LocalDateTime` nên không lệch múi giờ). Kiểu khác thì sao lưu dừng ngay chứ không bỏ cột lặng lẽ.
Chuỗi thoát: `\\`, `\t`, `\n`, `\r`; **NULL là `\N`** nên chữ `\N` thật được ghi `\\N`; chuỗi rỗng là trường rỗng. Dấu nháy, dấu chấm phẩy, Unicode và emoji đi qua nguyên vẹn (không dùng câu lệnh SQL làm định dạng nên không có vấn đề thoát dấu nháy hay tách câu lệnh theo dấu chấm phẩy như `SchemaLoader.splitStatements`). Ký tự không mã hóa được UTF-8 bị từ chối khi ghi (không bị thay bằng dấu hỏi).
Mã băm SHA-256 phát hiện tệp bị cắt, sửa hoặc hỏng **do sơ ý**; nó KHÔNG chống người cố ý sửa rồi tính lại mã băm (không có khóa bí mật).

### 6.3 Cách làm

- **Sao lưu nhất quán:** một kết nối, `autocommit` tắt, mức cô lập `REPEATABLE READ`, đọc 11 bảng bằng `SELECT * ... ORDER BY 1`; MySQL InnoDB cho một ảnh chụp duy nhất nên thanh toán ghi giữa chừng không làm tệp vi phạm khóa ngoại (H2 mặc định READ COMMITTED, ảnh chụp chặt chẽ chỉ có ở MySQL; xem `Luu_Y_Cho_PO_S3.md` mục 6.8). Tệp được ghi vào `<tên>.bmbak.tmp` (quyền `rw-------` nếu hệ điều hành hỗ trợ POSIX) rồi đổi tên; lỗi thì xóa tệp tạm, không bao giờ có tệp dở dang mang tên thật.
- **Khôi phục:** (1) đọc và kiểm tra tệp trong bộ nhớ (dấu hiệu nhận dạng, phiên bản, mã băm, UTF-8, đủ và đúng thứ tự 11 bảng, số cột, số bản ghi, từng giá trị đúng kiểu, còn ít nhất một tài khoản Quản trị để không ai bị khóa ngoài), (2) MỘT giao dịch: kiểm tra tập cột của từng bảng bằng cột thật của CSDL, `DELETE` theo thứ tự NGƯỢC khóa ngoại, `INSERT` theo thứ tự khóa ngoại (lô 500 dòng), đối chiếu số bản ghi từng bảng và tổng số tiền đã thu, rồi commit. Lỗi ở bất cứ bước nào: quay lui, CSDL giữ nguyên (test chèn lỗi khóa ngoại ở bảng thứ 10 SAU khi đã xóa mọi bảng chứng minh điều này).
- **Không dùng `TRUNCATE`, `ALTER`, `SET FOREIGN_KEY_CHECKS`:** trên MySQL các lệnh này tự commit nên phá tính "một giao dịch".
- **Bộ đếm tự tăng:** chèn id tường minh. Đã kiểm trên H2 (chế độ MySQL) bằng test: sau khôi phục vào CSDL trống, hộ / nhân khẩu / tài khoản / thanh toán / dòng lịch sử mới đều có id lớn hơn id cũ lớn nhất. MySQL InnoDB cũng đẩy `AUTO_INCREMENT` lên theo id tường minh (chưa chạy trên MySQL thật; xem Luu_Y mục 6.8).
- **Phiên đăng nhập:** khôi phục thay cả bảng tài khoản nên tài khoản đang đăng nhập có thể không còn hoặc khác. Sau khôi phục thành công `restore` gọi `session.end()`; giao diện báo thành công rồi gọi lại `App.showLogin` (đúng thao tác của "Đăng xuất").
- **Sao lưu theo lịch:** `App.start` gọi `context.backupScheduler.start()` sau khi CSDL sẵn sàng. Luồng nền kiểu daemon (`ScheduledExecutorService`, một luồng), kiểm tra lần đầu sau 5 giây rồi mỗi giờ; đến hạn (chưa có bản nào trong ngày dương lịch, tính từ dấu thời gian trong tên tệp của `backup.dir`) thì sao lưu. Móc tắt (`Runtime.addShutdownHook`) gọi `stop()` (chờ tối đa 15 giây cho lượt đang chạy). Lỗi của lượt nền chỉ được ghi log và `lastError()`, không làm luồng dừng.
- **Ngoại lệ kiểm quyền duy nhất:** `BackupScheduler` gọi hàm nội bộ `BackupService.writeBackup` (cùng gói, không kiểm phiên) vì tác vụ nền chạy từ lúc mở ứng dụng, khi chưa ai đăng nhập; quyền của nó là cấu hình `backup.schedule` trong file cục bộ. Mọi hàm công khai của `BackupService` vẫn kiểm quyền. Test `scheduled_backup_is_a_system_job_while_manual_backup_still_needs_the_permission` ghi nhận điều này.

### 6.4 Sửa trong vùng S1 / S2 (gộp vào bảng chung)

| File | Thay đổi | Ghi chú |
|---|---|---|
| `Backend/.../service/Permission.java` | Thêm hằng `BACKUP_RESTORE` trong vùng `[S3-T22]` riêng (giữa vùng `[S3-T12]` và `[S1-T46][S1-T47]`) | Không sửa dòng cũ |
| `Backend/.../app/AppContext.java` | Bốn vùng mới (`[S3-T22]`, `[S3-T24]`: trường và dòng lắp ráp) và hai `import` | Không sửa dòng S1/S2/S3 nào có sẵn |
| `Backend/.../config/AppConfig.java` | Vùng `[S3-T24]` mới (hai getter và hai hằng) đặt giữa vùng `[S1-T07][S1-T12][S1-T16]` và `[S1-T03]` | Mặc định đặt trong getter; không sửa hàm tạo |
| `Frontend/.../ui/MainFrame.java` | Hai vùng mới `[S3-T22]`, `[S3-T23]` trong `systemMenu`, giữa vùng `[S1-T46]` và `[S1-T04]` | Không phải tách vùng cũ |
| `Frontend/.../ui/App.java` | Tách vùng `[S1-T02][S1-T04]` của `start`, chèn vùng `[S3-T24]` một dòng gọi `startScheduledBackup()`; thêm vùng `[S3-T24]` chứa hàm đó sau `start` | Cùng bộ thẻ cũ cho hai nửa vùng |
| `Backend/src/main/resources/bluemoon.local.properties.example`, `.gitignore` | Vùng `[S3-T24]` mới ở cuối file | `.gitignore` bỏ qua `backups/`, `*.bmbak`, `*.bmbak.tmp` |

### 6.5 Chưa làm được / giới hạn

- Hai thao tác Swing (`BackupActions.backup`, `BackupActions.restore`) và hai mục menu **chỉ biên dịch, chưa được mở lên bấm thử bằng tay**. Chạy trên luồng giao diện (con trỏ chờ) nên với CSDL rất lớn sẽ treo cửa sổ trong lúc chạy; dữ liệu cỡ vài trăm hộ chỉ mất dưới một giây.
- Chưa chạy trên MySQL 8 thật (máy không có MySQL): chưa kiểm `getObject(i, LocalDate.class / LocalDateTime.class)`, `REPEATABLE READ` của ảnh chụp, bộ đếm `AUTO_INCREMENT` và `ORDER BY 1` trên MySQL; mã chỉ dùng API JDBC chuẩn.
- Không mã hóa, không nén tệp sao lưu; không tự xóa bản sao lưu cũ; không có màn hình cấu hình lịch (chỉ sửa file cấu hình); chưa có thông báo trên giao diện khi sao lưu tự động thất bại (chỉ log).
- Chỉ sao lưu dữ liệu 11 bảng, không sao lưu cấu trúc bảng (script `Database/*.sql` chạy lại khi khởi động), người dùng MySQL, hay file cấu hình `bluemoon.local.properties`.
<!-- <<< [S3-T22][S3-T23][S3-T24][S3-T25] kết thúc -->

<!-- >>> [S3-T26][S3-T27][S3-T28] bắt đầu: phần ghi chú mã của khối 6 (US-35 che số giấy tờ tùy thân) -->
## 7. Khối 6 – Che số giấy tờ tùy thân (S3-T26 đến S3-T28): task → file

| Task | Việc | File tạo / sửa |
|---|---|---|
| S3-T26 | Một hàm che số giấy tờ dùng chung (4 ký tự cuối) và áp dụng ở mọi danh sách nhân khẩu và kết quả tìm kiếm | `Backend/.../service/IdNumberMask.java` (`mask`, `maskedCopy`); `Backend/.../service/ResidentViewBuilder.java` (dựng `ResidentView` từ bản che, vùng `[S3-T26]` tách giữa vùng `[S1-T28][S1-T39]`); `Frontend/.../ui/ResidentFormDialog.java` (ô số giấy tờ của form sửa lấy số từ `ResidentService.get`, vùng `[S3-T26]` tách giữa vùng `[S1-T33]`) |
| S3-T27 | `Permission.ID_VIEW_FULL` (chỉ Quản trị), kiểm ở tầng service; nút "Xem số giấy tờ" có xác nhận | `Permission.java` (hằng, vùng `[S3-T27]` riêng); `ResidentService.java` (`get` thay bằng bản có kiểm quyền; `update` dùng `keepStoredIdNumber`); `Frontend/.../ui/ResidentTablePanel.java` (nút và hàm `showIdNumber`); `ResidentFormDialog.java` (ô số giấy tờ chỉ đọc nếu không có `ID_VIEW_FULL`). `PermissionMatrix` và `PermissionTest` **không đổi mã** (xem dưới) |
| S3-T28 | Test AC-US35-01..03 | `Backend/src/test/.../service/IdNumberMaskTest.java` (10 test); phần này của `Ket_Qua_Kiem_Thu_S3.md`, `Luu_Y_Cho_PO_S3.md`, `Ma_Tran_Vai_Tro_S3.md` |

### 7.1 API công khai (khối sau cần dùng)

| API | Ý nghĩa |
|---|---|
| `IdNumberMask.mask(String)` | MỘT hàm che duy nhất. Giữ `VISIBLE_TAIL` = 4 ký tự cuối, mỗi ký tự còn lại thành `*` (số 9 chữ số: `*****6789`; 12 chữ số: `********6789`). Số có không quá 4 ký tự: che hết (`****`). `null`, rỗng, chỉ khoảng trắng: chuỗi rỗng. Che rồi che lại không đổi. Mọi nơi MỚI hiển thị số giấy tờ trong danh sách phải gọi hàm này (đừng viết hàm che thứ hai). |
| `IdNumberMask.maskedCopy(Resident)` | Bản sao nhân khẩu với số đã che; số `null` vẫn `null`. |
| `ResidentService.get(long)` | **Hồ sơ một nhân khẩu**: số ĐẦY ĐỦ với vai trò có `ID_VIEW_FULL` (Quản trị), bản che với vai trò khác (Thủ quỹ). Đây là NƠI DUY NHẤT của tầng service trả số đầy đủ cho người dùng. Chưa đăng nhập: `AuthenticationRequiredException`. |
| `ResidentService.listAll`, `listByHousehold`, `HouseholdService.getDetail`, `ResidentSearchService.search` | **Luôn là bản che, kể cả với Quản trị** (AC-US35-01 không phân vai trò). Đều đi qua `ResidentViewBuilder.build` nên không đường nào bỏ sót. |
| `Permission.ID_VIEW_FULL` ("Xem đầy đủ số giấy tờ tùy thân") | Chỉ Quản trị (`EnumSet.allOf`); Thủ quỹ không được liệt kê. Xem `Ma_Tran_Vai_Tro_S3.md`. Khối US-36 (nhật ký) nên ghi lại mỗi lần `get` của người có quyền nếu PO muốn truy vết việc xem số đầy đủ (hiện không ghi). |

### 7.2 Cách làm và vì sao

- **Che ở một chỗ thượng nguồn:** `ResidentViewBuilder.build` là nơi duy nhất dựng danh sách nhân khẩu cho `ResidentService`, `HouseholdService` (chi tiết hộ) và `ResidentSearchService`. Dòng dựng `ResidentView` nay nhận `IdNumberMask.maskedCopy(r)`. Hệ quả: `ResidentView.resident().idNumber()` trong mọi danh sách là bản che; không có dòng nào của dịch vụ khác phải sửa.
- **`ResidentSearchService.idNumberText` KHÔNG sửa mã** (khác điều Ghi chú mục 5.2 dự kiến): vì thượng nguồn đã che nên hàm nhận số đã che và trả đúng chữ đó. Lý do không thay hàm: nó nằm trong vùng `[S3-T19]` và quy ước vùng cấm xóa mã S3 của bước trước (bước sinh commit T19 đến T25 sẽ thiếu hàm). **Lời giải thích trong javadoc của hàm đó ("hiện để nguyên số đã lưu...") nay lỗi thời nhưng cố ý để nguyên** vì nằm trong vùng T19; thông tin đúng là mục này. Test `IdNumberMaskTest` kiểm kết quả cuối (kết quả tìm kiếm chỉ có bản che) nên nếu ai đổi bộ dựng danh sách mà làm mất việc che thì test đỏ.
- **`get` là hồ sơ, danh sách là danh sách:** AC-US35-02/03 nói "mở một nhân khẩu / mở hồ sơ nhân khẩu" tức `ResidentService.get`; AC-US35-01 nói "danh sách hoặc kết quả tìm kiếm". Vì vậy chỉ `get` phân quyền; nút "Xem số giấy tờ" và form sửa (Quản trị) gọi `get`.
- **Form sửa nhân khẩu:** dòng trong danh sách giờ chỉ có bản che nên `ResidentFormDialog` không điền số từ dòng đó mà gọi `context.residents.get(id)`. Nếu không có `ID_VIEW_FULL` ô số giấy tờ chỉ đọc; nếu form vẫn gửi đúng bản che của số đang lưu thì `ResidentService.update` (hàm phụ `keepStoredIdNumber`) giữ nguyên số đang lưu thay vì báo "phải gồm 9 hoặc 12 chữ số". Hiện chỉ Quản trị có `RESIDENT_EDIT` nên nhánh này chỉ chạy nếu PO tách vai trò (có test ở tầng service).
- **Trạng thái ở bước T26 (trước T27):** `ResidentService.get` còn là bản Sprint 1 (trả số đầy đủ cho mọi người có `RESIDENT_VIEW`); T27 mới kiểm quyền. Sau T27 trạng thái cuối đúng như bảng 7.1.
- **Xuất dữ liệu (AC-US35-02):** ứng dụng chưa có chức năng xuất danh sách nhân khẩu. Đường duy nhất tạo tệp chứa dữ liệu cá nhân là **sao lưu** (`BackupService`, `BACKUP_RESTORE`, chỉ Quản trị): Thủ quỹ bị `AccessDeniedException` và không có tệp nào được tạo (test). Khi US-36 hoặc sau này thêm xuất dữ liệu, chức năng mới phải kiểm `ID_VIEW_FULL` hoặc dùng `IdNumberMask`.

### 7.3 Rà soát nơi số giấy tờ lộ ra (grep `idNumber`, `id_number`, `CCCD`, `giấy tờ` trên `Backend/src/main`, `Frontend/src/main`, `Database`)

| Nơi | Trạng thái | Ghi chú |
|---|---|---|
| `dao/ResidentDao` (`COLUMNS`, `insert`, `update`, `map`) | Đọc / ghi số đầy đủ | Nội bộ, chỉ service gọi. Không có DAO nào ghi log số này |
| `model/Resident`, `service/ResidentForm` | Mang số đầy đủ khi vào / ra service | Bản ra danh sách đã che (`maskedCopy`) |
| `service/ResidentValidator` | Kiểm tra 9 hoặc 12 chữ số | Thông báo lỗi "Số CCCD/CMND phải gồm 9 hoặc 12 chữ số." **không lặp lại số đã nhập** (test) |
| `ResidentViewBuilder.build` | **Che (T26)** | Nguồn của `listAll`, `listByHousehold`, `getDetail`, `search` |
| `ResidentService.listAll` / `listByHousehold` | Bản che | Không lọc theo số giấy tờ (chỉ họ tên và số căn hộ) |
| `ResidentService.get` | Đầy đủ nếu có `ID_VIEW_FULL`, che nếu không (**T27**) | Nơi duy nhất trả số đầy đủ |
| `ResidentService.add` / `update` | Trả lại chính số người gọi vừa nhập | Chỉ người có `RESIDENT_EDIT` (hiện chỉ Quản trị). Không lộ số của người khác |
| `MovementService.recordArrival` | Trả lại số người gọi vừa nhập | Cần `MOVEMENT_RECORD` và `RESIDENT_EDIT` (Quản trị). `record`, `history` không đụng số |
| `HouseholdService.getDetail` | Bản che | Qua `ResidentViewBuilder` |
| `ResidentSearchService.search`, `ResidentSearchRow.idNumberText` | Bản che; **không tìm theo số** | Xem mục 7.2 |
| `TemporaryPeriodService` | Đọc nhân khẩu nội bộ, không trả số | |
| `BackupService` (`SELECT *` mọi bảng) | **Số đầy đủ trong tệp sao lưu** | Không đổi (cần đủ dữ liệu để khôi phục). Chỉ Quản trị tạo / đọc được qua ứng dụng; tệp chưa mã hóa: xem `Luu_Y_Cho_PO_S3.md` mục 6.1 và 7.4 |
| `Database/90_du_lieu_gia.sql` | 6 số giả (`001080000001`...) | Dữ liệu trình diễn, không phải dữ liệu thật |
| `ResidentSearchPanel` (cột "Số giấy tờ") | Bản che | Chỉ đọc `row.idNumberText()` |
| `ResidentTablePanel` / `ResidentPanel` / `HouseholdDetailDialog` | **Không có cột số giấy tờ**; nút "Xem số giấy tờ" chỉ hiện với `ID_VIEW_FULL`, có xác nhận, số lấy từ `get` | Hộp thoại chi tiết hộ dùng chung `ResidentTablePanel` |
| `ResidentFormDialog` | Số đầy đủ lấy từ `get` (Quản trị); ô chỉ đọc nếu không có quyền | Form thêm mới trống |
| `MovementDialog`, `TemporaryPeriodDialog` | Không hiển thị số | |
| Nhật ký / thông báo lỗi | `Ui.showError` ghi log ngoại lệ; thông báo lỗi nghiệp vụ không chứa số | Lỗi CSDL kiểu "giá trị quá dài" (có thể chứa giá trị) không xảy ra vì `ResidentValidator` chặn số khác 9 hoặc 12 chữ số trước khi lưu (cột 20 ký tự) |
| `Receipt` / thanh toán | Không có số giấy tờ | Đã kiểm bằng grep |

### 7.4 Sửa trong vùng S1 / S2 (gộp vào bảng chung)

| File | Thay đổi | Ghi chú |
|---|---|---|
| `Backend/.../service/ResidentViewBuilder.java` | Thay 2 dòng `result.add(new ResidentView(r, ...` bằng vùng `[S3-T26]` (cùng câu lệnh, `r` thành `IdNumberMask.maskedCopy(r)`); vùng `[S1-T28][S1-T39]` tách đôi | Bản cũ xóa, bản mới trong vùng |
| `Frontend/.../ui/ResidentFormDialog.java` | Thay 1 dòng `idNumber.setText(existing.idNumber()...)` bằng vùng `[S3-T26]` (lấy từ `get`); thêm vùng `[S3-T27]` (ô chỉ đọc); vùng `[S1-T33]` tách thành hai chỗ; thêm `import Permission` | |
| `Backend/.../service/ResidentService.java` | `get` (vùng `[S1-T47]`) thay bằng vùng `[S3-T27]` có kiểm quyền; một dòng `validate` trong `update` thay bằng vùng `[S3-T27]` (vùng `[S1-T34]` tách đôi); thêm hàm phụ `keepStoredIdNumber` | |
| `Backend/.../service/Permission.java` | Thêm hằng `ID_VIEW_FULL` ở vùng `[S3-T27]` riêng (giữa vùng `[S3-T22]` và `[S1-T46][S1-T47]`) | Không sửa dòng cũ |
| `Frontend/.../ui/ResidentTablePanel.java` | Vùng `[S3-T27]` thêm nút trong `buttons()` (vùng `[S1-T48]` tách đôi) và vùng `[S3-T27]` chứa `showIdNumber` | |
| `PermissionMatrix`, `PermissionTest` | **Không sửa**: Quản trị đã có `EnumSet.allOf`, Thủ quỹ không được liệt kê quyền mới nên `ac_us05_matrix_every_cell` tự đúng (tập `TREASURER_ALLOWED` không chứa `ID_VIEW_FULL`); ô Quản trị có / Thủ quỹ không của `ID_VIEW_FULL` được `IdNumberMaskTest` kiểm riêng | Giống `BACKUP_RESTORE` ở mục 6 |

### 7.5 Chưa làm được / giới hạn

- Nút "Xem số giấy tờ", hộp thoại xác nhận, ô chỉ đọc và việc form sửa lấy số từ `get` **chỉ biên dịch, chưa được mở lên bấm thử bằng tay** (không có người thật trong lần làm này). Test chạy ở tầng service trên H2.
- Việc xem số đầy đủ chưa được ghi nhật ký (US-36 là khối sau).
- Tệp sao lưu vẫn chứa số đầy đủ và không mã hóa (xem `Luu_Y_Cho_PO_S3.md`).
- Không có chức năng xuất danh sách nhân khẩu để kiểm "việc xuất bị từ chối" ngoài sao lưu; test dùng sao lưu làm đại diện cho "xuất dữ liệu cá nhân".
- Danh sách nhân khẩu cũ vẫn không có cột số giấy tờ; Quản trị xem số của MỘT người qua nút hoặc form sửa, không xem được số của cả danh sách (đề xuất: cố ý).
<!-- <<< [S3-T26][S3-T27][S3-T28] kết thúc -->

<!-- >>> [S3-T29] bắt đầu: phần ghi chú mã của khối 7 (US-39), task T29 bộ dữ liệu trình diễn lớn -->
## 8. Khối 7 – Dữ liệu lớn, chỉ mục và đo thời gian phản hồi (S3-T29 đến S3-T31, US-39)

### 8.1 S3-T29 – Bộ dữ liệu trình diễn lớn: task → file

| Việc | File tạo / sửa |
|---|---|
| Script dữ liệu (kết quả được commit, KHÔNG sửa tay) | `Database/92_du_lieu_lon.sql` (khoảng 5.200 dòng, 1,6 MB) |
| Chương trình sinh script (Node.js, tất định) | `tools/gen_large_demo.js` |
| Hàm nạp, từ chối nạp trùng | `Backend/.../db/SchemaLoader.java`: `LARGE_DEMO_SCRIPT`, `LARGE_DEMO_APARTMENT_PATTERN`, `loadLargeDemoData(Database)` (vùng `[S3-T29]` sau `loadDemoData`) |
| Cờ dòng lệnh `--demo-large` | `Frontend/.../ui/App.java` (đọc cờ trong `main`, nạp trong `start`; vùng `[S1-T02][S1-T04]` tách hai chỗ) |
| Test | `Backend/src/test/.../service/LargeDemoDataTest.java` (9 test), `LargeDemoTestData.java` (hàm dựng sẵn dữ liệu cho test) |

**Nội dung bộ dữ liệu** (mọi tên, số điện thoại, số giấy tờ, số tiền đều bịa đặt; tên ghép họ phổ biến với tên tự đặt như "Mẫu", "Thử", "Phỏng", "Nghiệm"):

| Bảng | Số dòng | Ghi chú |
|---|---:|---|
| `households` | 500 | Số căn hộ `T1-0101` đến `T5-2005` (5 tòa x 20 tầng x 5 căn), không trùng nhau, không trùng `A-101`... của dữ liệu giả nhỏ; diện tích 45,50 đến 105,75 m2 cộng thêm theo tầng (bội của 0,25) |
| `residents` | 2.000 | 2 đến 6 người mỗi hộ (trung bình 4); người đầu tiên là chủ hộ và trùng `owner_name`; một phần người lớn có số giấy tờ giả 12 chữ số (không trùng nhau) |
| `fees` | 6 | 4 khoản BẮT BUỘC: Phí vệ sinh 09/2026, 10/2026, 11/2026 (theo m2) và Phí an ninh 11/2026 (cố định 85.000 đ); 2 đợt TỰ NGUYỆN: Quỹ khuyến học (Đợt Trung thu 2026, Đợt Tết 2027) |
| `fee_price_versions` | 5 | Phí vệ sinh 11/2026 có hai phiên bản (3.000 rồi 3.200 đ/m2) |
| `receivables` | 2.000 | 4 khoản bắt buộc x 500 hộ, tổng phải đóng **400.150.000 đ**; sinh bằng một câu `INSERT ... SELECT` cho mỗi khoản thu, chụp diện tích và đơn giá đúng như `ReceivableService.generate` |
| `payments` | 2.640 | **2.225 còn hiệu lực (tổng 283.880.000 đ)** và **415 đã hủy**; gồm thanh toán đủ một / hai lần, một phần, đã hủy, và đóng góp tự nguyện (không có khoản phải thu, vài lượt đã hủy) |
| `payment_revisions` | 415 | Một dòng `CANCEL` cho mỗi thanh toán đã hủy (lý do và giá trị cũ), một câu `INSERT ... SELECT` |

Mười kịch bản thanh toán xoay vòng theo `(7 x thứ tự hộ + 3 x thứ tự khoản thu) mod 10`, mỗi kịch bản đúng 200 khoản phải thu: (0, 1, 2) đóng đủ một lần; (3) đã hủy một lần ghi nhầm rồi đóng đủ; (4, 5) đóng 40%; (6) đóng đủ trong hai lần;
(7) đóng 50% rồi 20%; (8) có thanh toán rồi hủy, thành chưa đóng; (9) chưa đóng. Kết quả: 1.000 khoản **Đã đóng**, 600 **Đóng một phần**, 400 **Chưa đóng** (trên 500 khoản của Phí vệ sinh 11/2026: 250 / 150 / 100). Không khoản nào nộp vượt số phải đóng (test).
Ngày nộp nằm trong khoảng 05/09/2026 đến 02/11/2026, trước "hôm nay" của đồng hồ kiểm thử (03/11/2026). Khoản tự nguyện: một phần tư số hộ đóng góp đợt Trung thu, một phần năm đóng góp đợt Tết.
Dữ liệu KHÔNG có biến động, tạm trú / tạm vắng và tài khoản: mọi nhân khẩu có trạng thái "Đang cư trú".

**Cách sinh lại** (trong thư mục `sprint3_code`, cần Node.js): `node tools/gen_large_demo.js` ghi đè `Database/92_du_lieu_lon.sql` (`--stdout` để in ra màn hình). Chương trình không dùng số ngẫu nhiên hay giờ hiện tại: chạy hai lần cho hai file giống hệt (đã so MD5).
Đổi quy mô thì sửa hằng số ở đầu chương trình rồi cập nhật các hằng số trong `LargeDemoTestData` theo dòng "Tổng cộng" ở đầu file sinh ra (cả hai chỗ phải khớp, test `counts_match_the_generated_header` kiểm).

**Quy ước script** (test `script_follows_the_portable_conventions`): chỉ `INSERT` thuần, mỗi câu kết thúc bằng `;` ở cuối dòng và đó là dấu `;` duy nhất của dòng, chỉ chú thích cả dòng `-- `, không `;` trong chuỗi; không `ON DUPLICATE KEY` và không `MERGE INTO` (cú pháp riêng một bên).
Hộ nạp theo lô 50 hộ một câu (`VALUES` nhiều dòng); nhân khẩu và thanh toán tra khóa ngoại bằng `INSERT ... SELECT ... WHERE apartment_number = '...'` (điều kiện chỉ so cột với chuỗi hằng, cùng kiểu với `91_du_lieu_gia_s2.sql`, nên không phát sinh xung đột collation của MySQL như khi so hai cột).
Nhận biết hộ của bộ lớn bằng `apartment_number LIKE 'T_-____'`.

**API khối sau cần biết**

| API | Ý nghĩa |
|---|---|
| `SchemaLoader.loadLargeDemoData(Database)` | Nạp bộ dữ liệu lớn trong MỘT giao dịch (lỗi thì không đổi gì). Chạy được trên CSDL trống lẫn sau `loadDemoData`. Ném `IllegalStateException` nếu đã có hộ khớp `LARGE_DEMO_APARTMENT_PATTERN` ("đã có dữ liệu giả lớn") hoặc nếu trùng khoản thu / số căn hộ với dữ liệu đang có ("chưa có gì được ghi"). KHÔNG nằm trong `loadDemoData`, nên các test đếm dữ liệu giả cũ (5 hộ, 10 nhân khẩu...) không đổi |
| `--demo-large` (ứng dụng) | Nạp bộ lớn khi khởi động; kết hợp được với `--demo` (nạp bộ nhỏ trước). Nạp lần hai: ứng dụng báo lỗi và thoát, giống `--demo` |
| `LargeDemoTestData.treasurer()` (chỉ test) | `TestApp` mới đã nạp bộ lớn và đăng nhập Thủ quỹ (mất khoảng 1,5 đến 3 giây); `fee(app, tên, kỳ)`, `scalar(app, sql)`; hằng số `HOUSEHOLDS`, `RESIDENTS`... Khối hồi quy (T35 đến T37) có thể dùng lại |

Không test cũ nào phải sửa (336 test cũ vẫn xanh); `SchemaAndSeedTest.demo_data_loads_once` vẫn đúng 5 hộ vì bộ lớn có hàm nạp riêng.
<!-- <<< [S3-T29] kết thúc -->

<!-- >>> [S3-T30] bắt đầu: phần ghi chú mã của khối 7 (US-39), task T30 chỉ mục -->
### 8.2 S3-T30 – Chỉ mục cho cột được tìm kiếm / lọc: task → file

| Việc | File tạo / sửa |
|---|---|
| Script chỉ mục số 12 | `Database/12_chi_muc.sql` (7 câu `CREATE INDEX`) |
| Bộ nạp kiểm tra tồn tại rồi mới tạo | `Backend/.../db/SchemaLoader.java`: `INDEX_SCRIPTS_S3` (danh sách riêng, ngay sau `SCHEMA_SCRIPTS_S2_E`), `createIndexes`, `indexExists`, `isIndexAlreadyExists`; vòng lặp riêng trong `createSchema` (chạy SAU mọi danh sách tạo bảng) |
| Test | `Backend/src/test/.../db/IndexSchemaTest.java` (6 test) |

**Bẫy MySQL / H2 và cách tránh.** MySQL 8 không có `CREATE INDEX IF NOT EXISTS` (H2 có), nên viết như vậy sẽ chạy tốt ở kiểm thử H2 nhưng làm ứng dụng hỏng lúc khởi động với MySQL thật. Vì `createSchema` chạy MỖI lần khởi động ứng dụng nên script chỉ mục phải chạy lại được. Cách làm:
1. `12_chi_muc.sql` chỉ chứa câu `CREATE INDEX tên ON bảng (cột, ...)` thuần, một câu một dòng (test `script_has_no_if_not_exists` cấm `IF NOT EXISTS`, `DROP INDEX`, `ALTER TABLE`).
2. `SchemaLoader.createIndexes` tách từng câu, đọc tên chỉ mục và bảng bằng biểu thức chính quy (câu sai dạng thì báo lỗi cấu hình, không chạy bừa), gọi `indexExists` rồi mới chạy câu `CREATE INDEX` nếu chưa có.
3. `indexExists` dùng `DatabaseMetaData.getIndexInfo(connection.getCatalog(), null, bảng, false, false)` (có ở cả hai hệ), so tên không phân biệt hoa thường và thử tên bảng nguyên văn / viết hoa / viết thường (H2 lưu tên viết hoa, MySQL giữ nguyên).
4. Lưới an toàn: nếu câu `CREATE INDEX` vẫn báo "tên chỉ mục đã tồn tại" (MySQL mã 1061, H2 mã 42111) thì bỏ qua (`isIndexAlreadyExists`), phòng khi siêu dữ liệu của MySQL trả về khác dự kiến.
5. Chạy ngoài giao dịch (DDL của MySQL tự commit).

**Chỉ mục đã có (không tạo lại)** và **chỉ mục mới**:

| Bảng.cột | Trước S3-T30 | S3-T30 |
|---|---|---|
| `households.apartment_number` | UNIQUE `uq_households_apartment` | giữ nguyên |
| `households.owner_name` | không | **`ix_households_owner_name`** |
| `residents.household_id`, `movements.resident_id`, `temporary_periods.resident_id`, `payment_revisions.payment_id` | khóa ngoại (InnoDB và H2 tự tạo chỉ mục) | giữ nguyên |
| `residents.full_name` | không | **`ix_residents_full_name`** |
| `receivables.household_id` | UNIQUE (household_id, fee_id, period_key) | giữ nguyên |
| `receivables` (fee_id, period_key) | chỉ khóa ngoại `fee_id` | **`ix_receivables_fee_period`** |
| `payments.household_id`, `fee_id`, `receivable_id` | khóa ngoại | giữ nguyên |
| `payments` (receivable_id, payment_status) | chỉ khóa ngoại `receivable_id` | **`ix_payments_receivable_status`** (phục vụ hai truy vấn con "tổng đã nộp" và "số lần nộp" của `PaymentDao.mandatoryBalances`) |
| `payments.paid_on` | không | **`ix_payments_paid_on`** |
| `payments` (fee_id, period_label) | chỉ khóa ngoại `fee_id` | **`ix_payments_fee_period`** |
| `fees.period_key` | UNIQUE (name_key, period_key) dẫn đầu bằng `name_key` | **`ix_fees_period`** |

Test `every_searched_column_has_a_leading_index` kiểm mỗi cột trong danh sách trên là cột đầu của ít nhất một chỉ mục; `every_declared_index_exists` kiểm 7 chỉ mục có đúng bảng và cột; `create_schema_is_repeatable` chạy `createSchema` hai lần và `createIndexes` thêm một lần mà số chỉ mục không đổi;
`missing_index_is_recreated` bỏ một chỉ mục rồi chạy lại để thấy được tạo lại (chứng tỏ nhánh "kiểm tra tồn tại" chạy thật).
Số script tiếp theo còn trống: **13**.

**Giới hạn cần biết.** (a) CHƯA kiểm trên MySQL 8 thật: cả cách `getIndexInfo` trả về tên chỉ mục trên MySQL, mã lỗi 1061 và việc MySQL tự bỏ chỉ mục ngầm của khóa ngoại khi có chỉ mục ghép dẫn đầu cùng cột. (b) Chỉ mục KHÔNG giúp so khớp "chứa chuỗi": tìm hộ dùng `LIKE '%từ khóa%'` (`HouseholdDao.search`) và lọc trong Java sau khi bỏ dấu
(`HouseholdSearchService.matches`, `ResidentSearchService.matches`), nên `ix_households_owner_name` và `ix_residents_full_name` chủ yếu giúp sắp xếp và nối bảng; tìm theo từ khóa vẫn quét toàn bảng (500 hộ, 2.000 nhân khẩu: vài chục mili giây). Nếu dữ liệu lớn hơn nhiều, cần đổi cách tìm (cột đã chuẩn hóa không dấu + `LIKE 'từ khóa%'`, hoặc chỉ mục toàn văn): CHƯA làm, ghi vào `Luu_Y_Cho_PO_S3.md` mục 8.3.
<!-- <<< [S3-T30] kết thúc -->

<!-- >>> [S3-T31] bắt đầu: phần ghi chú mã của khối 7 (US-39), task T31 đo thời gian phản hồi -->
### 8.3 S3-T31 – Đo thời gian phản hồi: task → file

| Việc | File |
|---|---|
| Test đo, ghi số thật ra `Backend/target/response-time-s3.txt` | `Backend/src/test/.../service/ResponseTimeTest.java` (1 test) |
| Biên bản nháp | `docs/Ket_Qua_Kiem_Thu_S3.md` mục "Khối 7" |

**Cách đo.** Nạp bộ dữ liệu lớn (mục 8.1) rồi, với mỗi lượt: một lần chạy đầu (nguội) ghi riêng, tiếp theo 30 lần tuần tự (AC-US39 "chạy 30 lần"), sau đó 3 luồng cùng bắt đầu một lúc, mỗi luồng 30 lần (90 mẫu; tương ứng "tối đa 3 người dùng đồng thời").
Trung vị, p95 (hạng gần nhất) và lớn nhất tính trên các mẫu; test đòi ít nhất 95% số lần trong 3.000 ms, tức đúng mục tiêu, KHÔNG đặt ngưỡng khắt khe hơn để máy chậm không làm đỏ test; số đo thật nằm trong file báo cáo.
Các lượt đo (13): tìm hộ theo số căn hộ, tìm hộ theo tên (nhiều kết quả), danh sách tất cả hộ, tìm nhân khẩu, danh sách tất cả nhân khẩu, hộ chưa đóng (hai khoản thu), danh sách thanh toán lọc theo khoản thu và theo hộ, tổng quan khoản thu của một hộ, thống kê theo khoản thu, thống kê theo tháng, thống kê đợt tự nguyện.

**Điểm chậm.** Không có: mọi lượt có p95 dưới 100 ms (chậm nhất là danh sách tất cả nhân khẩu, trung vị khoảng 50 ms), cách xa mục tiêu 3 giây, nên KHÔNG có tối ưu nào trong vùng `[S3-T31]` (không có mã sản xuất đổi ở bước này). Đã rà tìm N+1: `HouseholdSearchService` gom nợ bằng MỘT truy vấn tổng hợp; `ResidentSearchService` tải toàn bộ nhân khẩu, biến động và tạm trú bằng ba truy vấn; thống kê và hộ chưa đóng dùng các truy vấn tổng hợp của `PaymentDao`, không truy vấn theo từng hộ.
Còn lọc trong Java (tìm hộ và tìm nhân khẩu tải hết rồi lọc): chấp nhận được ở quy mô này, ghi nhận ở mục 8.2(b).

**Tác dụng của chỉ mục (T30) chưa chứng minh được.** Trên H2 với bộ dữ liệu lớn, đã thử đo bằng một test tạm (đã xóa, không thuộc bộ test): trung vị 80 lần sau 40 lần khởi động, ba vòng "có 7 chỉ mục mới, bỏ 7 chỉ mục, tạo lại bằng `createSchema`". Hộ chưa đóng: có chỉ mục 4,7 / 3,6 / 2,8 ms, không có 2,4 / 1,9 / 2,3 ms;
thống kê theo khoản thu: 9,3 / 8,9 / 8,4 ms so với 9,1 / 8,4 / 7,9 ms; các lượt khác chênh lệch lẫn trong nhiễu. Kết luận: trên H2 các chỉ mục mới **không làm nhanh hơn**, riêng danh sách hộ chưa đóng còn chậm hơn vài mili giây ở hai vòng đầu (không rõ nguyên nhân; chưa điều tra, có thể H2 chọn kế hoạch truy vấn khác; số đo cũng giảm dần qua các vòng nên có phần do khởi động JIT).
Giữ lại các chỉ mục vì AC-US39 yêu cầu và chi phí thấp, nhưng giá trị của chúng chỉ nên được đánh giá lại trên MySQL thật với dữ liệu lớn hơn; nếu số đo trên MySQL cũng không có lợi thì nên bỏ `ix_payments_receivable_status` trước tiên.

**Điều chưa đo / không chứng minh được**: thời gian dựng bảng Swing và vẽ màn hình; MySQL 8 thật (đĩa, mạng, bộ nhớ đệm); ba người dùng thật ở ba máy (test dùng ba luồng chung một phiên Thủ quỹ); khối lượng lớn hơn 500 hộ. Chi tiết ở `Ket_Qua_Kiem_Thu_S3.md`.
<!-- <<< [S3-T31] kết thúc -->

<!-- >>> [S3-T29][S3-T30][S3-T31] bắt đầu: bảng sửa trong vùng S1 / S2 của khối 7 -->
### 8.4 Sửa trong vùng S1 / S2 (gộp vào bảng chung)

| File | Thay đổi | Ghi chú |
|---|---|---|
| `Backend/.../db/SchemaLoader.java` | Chỉ THÊM: bốn vùng (`[S3-T30]` danh sách `INDEX_SCRIPTS_S3` ngay sau `SCHEMA_SCRIPTS_S2_E`, `[S3-T30]` vòng lặp `createIndexes` trong `createSchema`, `[S3-T29]` và `[S3-T30]` hàm sau `loadDemoData`) và import | Không sửa dòng cũ; vùng S1/S2 không phải tách |
| `Frontend/.../ui/App.java` | Một dòng cũ `SwingUtilities.invokeLater(() -> start(Arrays.asList(args).contains("--demo")))` thay bằng vùng `[S3-T29]` (đọc cờ `--demo-large`, cùng câu lệnh cũ); thêm vùng `[S3-T29]` gọi `loadLargeDemoData` trong `start` và vùng `[S3-T29]` khai báo `loadLargeDemo`; vùng `[S1-T02][S1-T04]` tách hai chỗ; thêm `import java.util.List` | Điểm nối cho cờ dòng lệnh |
| `AppContext`, `Permission`, `PermissionMatrix`, `MainFrame` | **Không sửa** | Khối này không thêm service, quyền hay màn hình |
<!-- <<< [S3-T29][S3-T30][S3-T31] kết thúc -->

<!-- >>> [S3-T38] bắt đầu: ghi chú mã của khối 8 (rà soát chữ, hồi quy, rà soát phân quyền) -->
## 9. Khối 8 – Rà soát chữ, hồi quy ba sprint, rà soát phân quyền (S3-T32 đến S3-T38): task → file

| Task | File | Nội dung |
|---|---|---|
| S3-T32 | `docs/Ra_Soat_Chu_Va_Thong_Bao_S3.md` | Danh sách R-01 đến R-20 (chỉ ghi nhận, không sửa mã) |
| S3-T33 | `Frontend/.../ui/ReceivablePanel.java`, `ReceivableGenerateDialog.java`, `PaymentReceiptDialog.java`, `HouseholdPanel.java`, `HouseholdDetailDialog.java`, `HouseholdSearchPanel.java`, `PaymentPanel.java`, `PaymentHistoryPanel.java`, `Ui.java`, `App.java`; `Backend/.../service/ReceivableExplanation.java`, `PaymentReceipt.java`, `BackupService.java`, `HouseholdService.java`, `AccountService.java`, `FeeService.java`; test `ReceivableExplainTest` | Sửa theo R-01 đến R-12; bản thay thế của test chuỗi cũ; chi tiết ở `Ra_Soat_Chu_Va_Thong_Bao_S3.md` |
| S3-T35 | `Backend/src/test/.../service/RegressionSprint1Test.java` | 15 test hồi quy Sprint 1 + 1 test lỗi bị tắt (L-01) lúc khối 8; **khối 9 đã sửa L-01 và gỡ `@Disabled`: nay 16 test, 16 xanh** |
| S3-T36 | `Backend/src/test/.../service/RegressionSprint2Test.java` | 9 test hồi quy Sprint 2 với `assertDebtConsistent` (năm đường tính nợ) |
| S3-T37 | `Backend/src/test/.../service/RegressionSprint3Test.java` | 12 test hồi quy Sprint 3; hàm `snapshot` chụp mọi con số trên các màn hình |
| S3-T35 đến T37 | `docs/Ket_Qua_Hoi_Quy_S3.md` | Bản nháp kết quả chạy thật, lỗi L-01, quan sát O-01 đến O-05 |
| S3-T38 | `Backend/src/test/.../service/PermissionAuditTest.java` | 10 test: gọi thật 69 hàm service (khối 9: 70, thêm `backups.previewDetails`) với 3 trạng thái, ma trận, hàm nội bộ, menu và nút giao diện |
| S3-T38 | `Frontend/.../ui/MainFrame.java` (vùng `[S3-T13]`, `[S3-T17]`), `HouseholdSearchPanel.java` (vùng `[S3-T06]`) | Ba điều kiện quyền của giao diện cho khớp service (xem `Ma_Tran_Vai_Tro_S3.md` mục 8.3) |
| S3-T38 | `docs/Ma_Tran_Vai_Tro_S3.md` (khối 8), `docs/Ket_Qua_Kiem_Thu_S3.md` (khối 8) | Ma trận hợp nhất có cột "hàm service kiểm quyền"; báo cáo rà soát |

### 9.1 Quy ước sửa mã S3 do task S3 khác viết (tại chỗ, không tách vùng)

Ba sửa của T38 và nhiều sửa của T33 nằm trong vùng của một task S3 CŨ. Đã sửa **tại chỗ trong vùng đó**, kèm chú thích "Rà soát S3-T33 / S3-T38" ở cuối dòng, thay vì tách vùng cũ thành hai vùng quanh một vùng mới như đã làm với mã S1, S2. Lý do: bước dựng lịch sử commit lấy phần xóa bằng cách so với `sprint2_code`; với mã S3 hoàn toàn mới thì không có gì để xóa, nên tách vùng chỉ làm lịch sử rối (lỗ hổng ở các bước giữa). Vì vậy `tools/check_regions_s3.js` không đòi mã T33, T38 trong vùng riêng; vùng `[S3-T38]` có mặt ở `PermissionAuditTest` và các tệp tài liệu.

### 9.2 Thiết kế của `PermissionAuditTest`

- Phản chiếu `AppContext.class.getFields()`: mọi trường kiểu trong gói `vn.bluemoon.service` (trừ `SessionContext` và `BackupScheduler`), mọi hàm công khai KHÔNG tĩnh. Khóa của hàm là `tênTrường.tênHàm(kiểuThamSố,...)`, ví dụ `payments.history(Long,Long)`.
- Thêm một hàm công khai vào service mà không thêm vào bảng `REQUIRED` của test thì `every_public_service_function_is_in_the_permission_table` đỏ; hàm cố ý không kiểm quyền thêm vào `NO_PERMISSION_BY_DESIGN` (có lý do), hàm nhận `Connection` thêm vào `INTERNAL_WITH_CONNECTION`.
- Thêm kiểu tham số mới thì hàm `dummy(Class)` ném lỗi nêu rõ cần thêm giá trị mẫu.
- Thêm vai trò mới: bổ sung hằng quyền của vai trò đó và vòng lặp kiểm; khi đó hai quyền chung của Thủ quỹ và Quản trị mới phân biệt được (giới hạn nêu ở `Ma_Tran_Vai_Tro_S3.md` mục 8.4).
- Phần giao diện đọc `Frontend/.../MainFrame.java` bằng biểu thức chính quy; nếu thư mục Frontend không có (chạy riêng Backend) thì test được bỏ qua bằng `Assumptions` thay vì đỏ.

### 9.3 Điểm nối cho các khối sau (T39 đến T45)

| Cần làm | Ở đâu | Test đã chờ sẵn |
|---|---|---|
| **[ĐÃ LÀM ở khối 9, mục 10]** Sửa L-01 (S3-T39): kiểm ngày sinh với biến động và tạm trú / tạm vắng đã ghi | `ResidentService.update` (vùng `[S1-T34]`, đã có `[S3-T27]` bên trong): đọc `MovementDao.findByResident` và `TemporaryPeriodDao.findByResident` trong cùng giao dịch, thêm lỗi trường `dateOfBirth` | `RegressionSprint1Test.l01_...`: gỡ dòng `@Disabled` |
| Thống nhất ô tìm cũ với ô tìm mới (quan sát O-05, S3-T41), CHỈ nếu PO đồng ý | `HouseholdDao.search` (hộ), `ResidentService.listAll(keyword)`: dùng `SearchText.fold` và `SearchText.compact` như `HouseholdSearchService` và `ResidentSearchService` | chưa có test; viết kèm khi làm (so kết quả `households.search("a101")` với `householdSearch.search("a101")`) |
| Thêm hàm service mới ở T39 đến T41 | Thêm mục vào bảng `REQUIRED` của `PermissionAuditTest` và một dòng vào `Ma_Tran_Vai_Tro_S3.md` mục 8.1 | `PermissionAuditTest.every_public_service_function_is_in_the_permission_table` sẽ đỏ nếu quên |
| Thêm menu hoặc nút gắn quyền ở giao diện | Cập nhật `SCREEN_LOADS` hoặc danh sách `expected` ở `ui_button_permissions_are_the_audited_ones` | `PermissionAuditTest` (hai test giao diện) |
| Khi sửa chữ ở T39 đến T41 | Đối chiếu `Ra_Soat_Chu_Va_Thong_Bao_S3.md` (R-13 đến R-20 còn để lại) | `RegressionSprint3Test.us40_...` kiểm chữ không lộ mã kỹ thuật |
<!-- <<< [S3-T38] kết thúc -->

<!-- >>> [S3-T39] bắt đầu: ghi chú mã khối 9, phần S3-T39 (sửa L-01) -->
## 10. Khối 9 – Sửa sau review Opus 5.5 (S3-T39 đến S3-T41)

Khối 9 sửa các lỗi THẬT do review của Opus 5.5 và hồi quy khối 8 tìm ra. Tên mã: **L-01** (hồi quy khối 8), **F-01 đến F-06** (lỗi của review), **O-1 đến O-7** (quan sát của review; không đánh số lại O-01 đến O-05 của `Ket_Qua_Hoi_Quy_S3.md`, đó là dãy khác). **Cách sửa mã:** mã Sprint 2 được sửa bằng cách bọc phần thay thế trong vùng `[S3-T39]` / `[S3-T40]` / `[S3-T41]` MỚI (tách vùng S1/S2 cũ ra hai bên, không lồng vùng); mã S3 của task trước (T12, T24) sửa TẠI CHỖ trong vùng cũ kèm chú thích "Rà soát S3-T41"; mã và test hoàn toàn mới nằm trong vùng mới. Phần khai báo cấp tệp (package, import, khai báo lớp, dấu đóng) nằm ngoài vùng.

### 10.1 S3-T39 – L-01 (ngày sinh nhân khẩu) và O-6

| Mã | Việc | File |
|---|---|---|
| L-01 | `ResidentService.update` từ chối ngày sinh SAU ngày hiệu lực của một biến động hoặc SAU ngày bắt đầu của một đợt tạm trú / tạm vắng đã ghi: `ValidationException` ở trường `dateOfBirth`, thông báo nêu ngày và loại, dữ liệu cũ giữ nguyên. Hai DAO đọc trong cùng giao dịch (`MovementDao.findByResident`, `TemporaryPeriodDao.findByResident`). Ngày sinh được lấy trực tiếp từ form để vẫn kiểm được khi trường khác cũng sai (lỗi được gộp). Ngày BẰNG ngày hiệu lực hợp lệ; chỉ xét ngày bắt đầu của tạm trú / tạm vắng | `Backend/.../service/ResidentService.java` (hai trường `movements`, `periods` và khởi tạo ở hàm dựng; vùng `[S3-T39]` giữa `[S3-T27]` và `[S1-T34]` trong `update`; hàm riêng `rejectBirthDateAfterRecordedDates`) |
| L-01 (test) | Bật lại test hồi quy (gỡ `@Disabled`, kiểm trường `dateOfBirth` chứa "01/10/2026"); thêm 4 test biên | `RegressionSprint1Test.java` (sửa tại chỗ), `ResidentBirthDateGuardTest.java` (mới) |
| O-6 | Javadoc cũ ở `ResidentSearchService` và chữ ở `ResidentSearchPanel` nói số giấy tờ có thể hiện đầy đủ; thực tế cột LUÔN là bản che (do `ResidentViewBuilder`), chỉ `ResidentService.get` với `ID_VIEW_FULL` trả số đầy đủ. Đã sửa chữ cho đúng, không đổi hành vi | `ResidentSearchService.java`, `Frontend/.../ui/ResidentSearchPanel.java` |
| O-05 (cũ) | **KHÔNG sửa** (hai ô tìm cũ so khớp khác ô tìm mới): chờ PO, theo chỉ đạo khối 9 | `Luu_Y_Cho_PO_S3.md` mục 9.6 |

Không thêm hàm service công khai nào ở T39 (không phải sửa `PermissionAuditTest`, quyền của `update` giữ `RESIDENT_EDIT`).
<!-- <<< [S3-T39] kết thúc -->

<!-- >>> [S3-T40] bắt đầu: ghi chú mã khối 9, phần S3-T40 (không có lỗi) -->
### 10.2 S3-T40 – Khoản thu, thanh toán: KHÔNG có lỗi

Review không tìm ra lỗi ở nhóm này, hồi quy khối 8 cũng không (năm đường tính nợ nhất quán). Vì vậy **khối 9 không sửa mã nào của S3-T40**; chỉ thêm test bảo vệ `Backend/src/test/.../service/FeeLedgerGuardTest.java` (3 test: năm đường nợ nhất quán sau chuỗi thao tác và sau sao lưu rồi khôi phục, làm tròn tiền ở biên 0,5 đồng và phần dư 1 đồng, khoản tự nguyện không bao giờ là nợ). Ghi rõ để người đọc không đi tìm một thay đổi mã không tồn tại.
<!-- <<< [S3-T40] kết thúc -->

<!-- >>> [S3-T41] bắt đầu: ghi chú mã khối 9, phần S3-T41 (sao lưu, khôi phục, thống kê) -->
### 10.3 S3-T41 – Sao lưu, khôi phục, thống kê

| Mã | Vấn đề của review | Cách sửa | File |
|---|---|---|---|
| F-01 | `BackupScheduler.tick()` chỉ bắt `RuntimeException`; một `Error` làm luồng định kỳ chết im lặng, Quản trị không biết bản sao lưu đã ngừng | `tick()` (nay cấp gói để test gọi) bắt `Throwable`, ghi `lastError` (tên lớp nếu không có thông điệp), đặt cờ `checkedOnce` ở `finally`. Thêm `warningAt(LocalDateTime)` / `warning()` trả cảnh báo TIẾNG VIỆT, không lộ chi tiết kỹ thuật, khi lịch là hằng ngày và (đang có `lastError`, hoặc đã kiểm tra ít nhất một lượt mà bản sao lưu mới nhất cũ hơn một ngày hoặc không có). Giao diện (`MainFrame.watchBackupWarning`) chỉ cho người có quyền sao lưu / khôi phục: chữ đỏ ở thanh trạng thái kèm chú giải, làm mới mỗi 5 phút, và một hộp thoại cảnh báo MỘT lần mỗi phiên làm việc | `BackupScheduler.java` (sửa tại chỗ vùng T24, thêm vùng `[S3-T41]`), `Frontend/.../ui/MainFrame.java` |
| F-02 | Tệp sao lưu (chứa số giấy tờ đầy đủ, mã băm mật khẩu) trên Windows không có quyền chủ sở hữu riêng | Tệp tạm tạo trong thư mục đích rồi đổi tên, chỉ chủ sở hữu: POSIX `rw-------`, nếu không thì ACL Windows còn đúng một mục của chủ sở hữu (đã thử thật bằng `icacls`). Thư mục chỉ bị thu quyền khi ứng dụng TỰ tạo (không đổi quyền thư mục có sẵn của người dùng). Không đặt được quyền thì ghi cảnh báo vào nhật ký chứ không làm hỏng sao lưu | `BackupService.java` (`prepareDirectory`, `createPrivateTempFile`, `restrictToOwner`) |
| F-03 | Javadoc và thông báo hứa "chống sửa" trong khi mã băm SHA-256 không có khóa bí mật | Javadoc `BackupFormat` và thông báo nói đúng: chỉ phát hiện hỏng, cắt cụt, ghi dở do vô ý, KHÔNG chống người cố ý sửa rồi ký lại. Xem trước liệt kê tài khoản trong tệp (tên đăng nhập, vai trò, trạng thái; không hiện mã băm mật khẩu) để Quản trị thấy trước khi khôi phục; hộp thoại thêm cảnh báo chỉ khôi phục tệp tin cậy. **Chưa làm HMAC** (cần khóa bí mật và đổi định dạng): chờ PO | `BackupFormat.java`, `BackupPreview.java` (mới), `BackupService.previewDetails` (hàm công khai mới), `BackupActions.java` |
| F-04 | Tệp ký lại có thể khôi phục thành CSDL không còn Quản trị nào hoạt động, khóa hết mọi người | `load()` yêu cầu tệp có ít nhất một tài khoản ADMIN không bị vô hiệu hóa (đọc bảng `account_status`); không thì từ chối ở xem trước và khôi phục, dữ liệu cũ giữ nguyên | `BackupService.java` (`disabledAccountIds`) |
| F-05 | Hai lượt `writeBackup` đồng thời cùng giây có thể ghi đè nhau | Khóa tĩnh `WRITE_LOCK`; tệp tạm `Files.createTempFile` trong thư mục đích; `Files.move` KHÔNG ghi đè, nếu trùng tên thì thử hậu tố `_2`, `_3`, ...; không để lại tệp tạm | `BackupService.java` (`moveIntoPlace`) |
| F-06 | `--demo-large` chạy lần hai (dữ liệu đã có) làm ứng dụng chết với lỗi | `App` bắt `IllegalStateException` của bước nạp (`loadLargeDemoOrExplain`), hiện hộp thoại THÔNG TIN "... Ứng dụng vẫn tiếp tục với dữ liệu hiện có." rồi mở màn đăng nhập | `Frontend/.../ui/App.java` (vùng `[S3-T29]` sửa tại chỗ) |
| O-3 | Khôi phục đọc lại tệp, có thể khác tệp Quản trị đã xem trước | `BackupService` nhớ đường dẫn tuyệt đối và mã băm của tệp đã xem trước; khôi phục từ chối tệp đã đổi nội dung kể từ lúc xem trước ("hãy xem trước lại"); tệp chưa xem trước không bị chặn; xóa dấu sau khi khôi phục thành công | `BackupService.java` (`lastPreview`, `requireSameAsPreview`), `BackupFormat.Parsed.hash` |
| O-7 | Màn Thống kê gọi `byFee`, `byMonth`, `total` ba lần, giữa các lần có thể có thanh toán nên bảng và dòng tổng lệch | `FeeStatisticsService.monthsOf(List)` và `totalOf(List)` (hàm TĨNH thuần, không kiểm quyền, nên không vào bảng quyền) tính từ MỘT danh sách `byFee()`; `total()` và `byMonth()` giữ nguyên chữ ký và gọi các hàm đó; `FeeStatisticsPanel.reload` gọi `byFee()` một lần | `FeeStatisticsService.java` (sửa tại chỗ vùng T12), `Frontend/.../ui/FeeStatisticsPanel.java` |
| O-5 | `HouseholdSearchService.rows()` đòi `FEE_VIEW`, nên vai trò thiếu `FEE_VIEW` không dùng được cả màn tìm hộ | **Không sửa**: đổi quyền của màn tìm hộ là quyết định phân quyền (ảnh hưởng ma trận), không nhỏ; với hai vai trò hiện có không ai gặp. Ghi ở `Luu_Y_Cho_PO_S3.md` mục 10 | không có |
| O-1, O-2, O-4 | O-1 khôi phục tệp quá 256 MB bị từ chối; O-2 khi khôi phục chỉ so TÊN cột, không so kiểu; O-4 phiên đăng nhập trên máy khác vẫn còn sau khôi phục | **Không sửa** (giới hạn đã biết, theo chỉ đạo). Ghi ở `Luu_Y_Cho_PO_S3.md` mục 10 và `Ket_Qua_Kiem_Thu_S3.md` | không có |

**Hàm service công khai mới (đã vào `PermissionAuditTest.REQUIRED` và `Ma_Tran_Vai_Tro_S3.md` mục 8.1):** `BackupService.previewDetails(Path)` đòi `BACKUP_RESTORE`. `FeeStatisticsService.monthsOf` / `totalOf` là hàm tĩnh nên bộ phản chiếu của test không xét (bảng 8.1 ghi chú riêng). `BackupScheduler.warningAt` / `warning` không nằm trong `AppContext` nên không phải hàm service có phiên.

**Vùng tệp test (đều `[S3-T41]` trừ ghi chú):** `BackupHardeningTest` (6 test), `BackupSchedulerGuardTest` (4), `FeeStatisticsSnapshotTest` (2); `PermissionAuditTest` thêm một dòng trong vùng `[S3-T41]` (tách vùng `[S3-T38]` làm hai).

### 10.4 Điểm nối cho khối tài liệu T42 đến T45

| Khối tài liệu | Điểm nối trong mã / tài liệu của khối 9 |
|---|---|
| T42, T43 (hướng dẫn sử dụng, ảnh chụp, nếu có) | Hộp thoại xem trước khôi phục nay liệt kê tài khoản và cảnh báo tin cậy (`BackupActions`); thanh trạng thái có cảnh báo sao lưu tự động đỏ cho Quản trị (`MainFrame.watchBackupWarning`); `--demo-large` chạy lần hai hiện hộp thoại thông tin (`App`). Các màn này chưa được chụp ảnh hay chạy bằng mắt |
| T44 (hướng dẫn vận hành) | Cảnh báo "bản sao lưu cũ hơn một ngày" chỉ có khi lịch là HẰNG NGÀY; tệp sao lưu chỉ chủ sở hữu đọc được; không tự xóa bản cũ |
| T45 (tổng kết, kiểm thử) | Số liệu cuối ở `Ket_Qua_Kiem_Thu_S3.md` mục khối 9; L-01 đã sửa nên 0 bỏ qua; danh sách chưa làm ở `Luu_Y_Cho_PO_S3.md` mục 10 |
<!-- <<< [S3-T41] kết thúc -->

<!-- >>> [S3-T44] bắt đầu: ghi chú mã khối 10, tài liệu T42 đến T45 -->
## 11. Khối 10: tài liệu T42–T45

Khối 10 chỉ có **tài liệu**, không sửa mã Java, SQL hay cấu hình. Mọi chữ trong tài liệu về màn hình, nút, thông báo và khóa cấu hình được đối chiếu trực tiếp với mã (`Frontend/.../ui/*.java`, `Backend/.../service/*.java`, `AppConfig`, `SchemaLoader`, `App`) lúc viết; **giao diện chưa từng được mở bằng mắt**, nên các tài liệu đều ghi rõ là bản nháp.

### 11.1 Task → file

| Task | File | Nội dung chính | Vùng |
|---|---|---|---|
| S3-T42 | `docs/Huong_Dan_Su_Dung.md` (mới) | Hướng dẫn cho Quản trị và Thủ quỹ theo từng màn hình: đăng nhập, hộ, nhân khẩu, che và xem số giấy tờ, khoản thu, sinh khoản phải thu, thanh toán và biên lai, tìm kiếm, hộ chưa đóng, thống kê, đóng góp tự nguyện, tìm nhân khẩu, sao lưu và khôi phục, quản lý tài khoản, lỗi thường gặp | cả file |
| S3-T43 | `docs/Huong_Dan_Cai_Dat.md` (mới) | JDK 17+, MySQL 8, Maven Wrapper; tạo CSDL; thứ tự `Database/*.sql` kể cả `12_chi_muc.sql` và `92_du_lieu_lon.sql`; khóa trong `bluemoon.local.properties`; tài khoản Quản trị đầu tiên; cờ `--demo`, `--demo-large`; sao lưu, khôi phục, quyền tệp; xử lý sự cố | cả file |
| S3-T44 | `README.md` (thay toàn bộ bản Sprint 1 cũ) | Tổng quan, chức năng theo vai trò, kiến trúc, build và chạy, tài liệu liên quan, hạn chế đã biết (10 story chưa xếp Sprint), điểm chờ PO, giấy phép (chưa có) | cả file |
| S3-T45 | `docs/Ket_Qua_Kiem_Thu_Cuoi_S3.md` (mới) | Số liệu kiểm thử cuối chạy lại, giới hạn của kiểm thử, kết quả theo story, thời gian phản hồi, danh sách lỗi và việc còn mở kèm mức độ đề xuất | cả file |

### 11.2 Chỗ mã và tài liệu cũ lệch nhau, thấy khi viết (không sửa mã)

| Chỗ | Mã làm gì | Xử lý |
|---|---|---|
| README Sprint 1 cũ | Ghi "5 lần sai liên tiếp trong 15 phút", `--demo` chỉ 5 hộ và 10 nhân khẩu, script `01` đến `05`, "Mã nguồn Sprint 1" | Mã: khóa **15 phút sau** 5 lần sai liên tiếp; `--demo` nạp thêm `91_du_lieu_gia_s2.sql` (khoản thu, khoản phải thu, thanh toán); có `06` đến `12`, `90`, `91`, `92`. README mới đã sửa |
| `--demo` và `--demo-large` | `--demo` khi đã có hộ: hộp thoại lỗi rồi **thoát** (`App.fatal`, `System.exit(1)`); `--demo-large` khi đã nạp: hộp thoại **thông tin** rồi chạy tiếp (F-06) | Hai cờ cư xử khác nhau; ghi ở `Huong_Dan_Cai_Dat.md` mục 9 và `Ket_Qua_Kiem_Thu_Cuoi_S3.md` (mục việc còn mở). Không sửa mã theo chỉ đạo |
| Ô tìm của màn Hộ gia đình, Nhân khẩu | Chỉ không phân biệt hoa thường, **không bỏ dấu** (là quan sát O-05, chờ PO); màn Tìm kiếm và Tìm nhân khẩu bỏ dấu | `Huong_Dan_Su_Dung.md` mục 4, 5 dặn dùng màn Tìm kiếm khi cần tìm không dấu |
| Nhãn "Tìm theo họ tên:" của màn Tìm nhân khẩu | Mã còn khớp **ngày sinh** (dd/MM/yyyy) và **số căn hộ** | `Huong_Dan_Su_Dung.md` mục 17 nói đúng theo mã |
| Javadoc của `MainFrame` (lớp) | Vẫn gọi "Khoản thu, Tìm kiếm, Thống kê" là chỗ giữ chỗ, trong khi các màn đã có thật | Chỉ là chú thích cũ; không sửa (không sửa mã Java ở khối này) |
| Dòng T45 của mục 10.4 phía trên viết "số liệu cuối ở `Ket_Qua_Kiem_Thu_S3.md`" | Số liệu cuối của cả Sprint 3 nay nằm ở file riêng `Ket_Qua_Kiem_Thu_Cuoi_S3.md` | Không sửa dòng cũ (thuộc vùng `[S3-T41]`); README mục 6 đã trỏ đúng |

### 11.3 Khi mã đổi thì cập nhật tài liệu nào

| Nếu đổi | Sửa tài liệu |
|---|---|
| Tên nút, cột, thông báo trên màn hình | `Huong_Dan_Su_Dung.md` (các câu trong ngoặc kép lấy nguyên văn từ mã) |
| Khóa cấu hình trong `AppConfig`, giá trị mặc định, thứ tự hay tên file trong `Database/`, cờ dòng lệnh trong `App` | `Huong_Dan_Cai_Dat.md` mục 3, 4, 6 |
| Ma trận quyền (`PermissionMatrix`) | `Huong_Dan_Su_Dung.md` mục 1, `README.md` mục 2, `Ma_Tran_Vai_Tro_S3.md` |
| Thêm task, story được xếp vào Sprint | `README.md` mục 7, `Ket_Qua_Kiem_Thu_Cuoi_S3.md` |
| Chạy lại kiểm thử | `Ket_Qua_Kiem_Thu_Cuoi_S3.md` mục 1 và 5 (số liệu) |

### 11.4 Chưa làm, chưa kiểm chứng

- Chưa có ảnh chụp màn hình trong tài liệu (giao diện chưa chạy bằng mắt).
- Chưa có người thật làm theo `Huong_Dan_Cai_Dat.md` trên một máy sạch với MySQL 8; chưa chạy sao lưu, khôi phục trên MySQL thật.
- Các tiêu chí cần con người đánh giá (như AC-US40-04: người dùng đọc hiểu thông báo) chưa kiểm.
- README mới nêu các story chưa xếp Sprint lấy từ `docs/FINAL_DELIVERABLES.md` ở repo gốc (US-04, 09, 13, 15, 18, 24, 30, 34, 36, 37) và tiêu đề từ `deliverables/05_Epic_UserStory.xlsx`; không đối chiếu lại với bảng tính trong lúc viết ngoài việc đọc tiêu đề.
<!-- <<< [S3-T44] kết thúc -->

<!-- >>> [S3-T45] bắt đầu: ghi chú dựng lịch sử commit sau khi chạy kiểm tra từng bước -->
## 12. Ghi chú khi dựng thư mục bước (sprint3_steps)

Khi dựng 44 thư mục bước và biên dịch thử từng bước, có ba chỗ phải chỉnh lại thẻ vùng để mỗi bước tự biên dịch được (mã chạy không đổi):

- `BackupPreview.java` và hàm `BackupService.previewDetails` (sửa F-03 ở khối 9) mang thẻ `[S3-T23]` thay vì `[S3-T41]`, vì hộp thoại khôi phục của `BackupActions` (vùng T23) đã gọi chúng; phần sửa `BackupActions` nằm tại chỗ trong vùng T23 như các sửa rà soát khác.
- `AppConfig.backupDir()` và `DEFAULT_BACKUP_DIR` tách thành vùng `[S3-T22]` riêng (trước đây nằm chung vùng `[S3-T24]`), vì hộp chọn thư mục sao lưu của T22 dùng chúng.
- `PermissionTest.java`: vùng `[S1-T45][S1-T49]` được tách đôi để vùng `[S3-T12]` (Thủ quỹ có thêm quyền xem thống kê) nằm giữa hằng `TREASURER_ALLOWED`; `MainFrame.java`: vùng `[S3-T01]` đặt trước vùng `[S3-T10]` để các dòng cũ của Sprint 2 bị thay đúng chỗ.

Kết quả kiểm tra: cả 45 trạng thái (nền Sprint 2 và 44 bước) biên dịch được bằng `javac` (mã chính và test), và sau bước cuối mọi file giống hệt `sprint3_code/` (267 file). Việc này chỉ kiểm biên dịch, không chạy test từng bước; test đầy đủ chạy ở trạng thái cuối (418 test, 0 lỗi, 0 bỏ qua).
<!-- <<< [S3-T45] kết thúc -->
