# Các điểm cần PO quyết định – Sprint 3 – BẢN NHÁP

> Đề xuất do người viết mã soạn. **Chưa được Product Owner (Thanh Tuấn) xác nhận.** Mọi giá trị "mặc định đã chọn" dưới đây chỉ là ĐỀ XUẤT để mã chạy được;
> khi PO đổi ý chỉ cần sửa ở chỗ được nêu. Các khối việc sau của Sprint 3 **nối thêm phần của mình vào cuối file**, mỗi khối một vùng đánh dấu riêng.

<!-- >>> [S3-T02][S3-T03] bắt đầu: điểm cần PO quyết định của khối 1 (US-27 tìm hộ gia đình) -->
## Khối 1 – Tìm hộ gia đình (US-27)

### 1.1 Cách khớp từ khóa (AC-US27-01, AC-US27-02) — chờ PO xác nhận
Đã chọn: khớp khi số căn hộ **hoặc** tên chủ hộ **chứa** từ khóa ở bất kỳ vị trí nào (không chỉ đầu chuỗi), **không phân biệt hoa thường và dấu tiếng Việt** (gõ "nguyen" tìm được "Nguyễn", "dang" tìm được "Đặng").
Số căn hộ còn khớp khi bỏ dấu gạch và khoảng trắng: "a101" và "a 101" tìm được "A-101". Hệ quả: từ khóa ngắn như "1" khớp mọi căn hộ có chữ số 1; kết quả luôn theo thứ tự số căn hộ nên hộ khớp chính xác không được đẩy lên đầu.
Phương án khác: chỉ khớp chính xác số căn hộ, hoặc xếp hộ khớp chính xác lên đầu. Nơi sửa: `HouseholdSearchService.matches` và `search`.

### 1.2 Chỉ tìm theo tên CHỦ HỘ (AC-US27-02)
Đã chọn: "tên chủ hộ" là cột `owner_name` của bảng hộ gia đình. Tên các nhân khẩu khác trong hộ **không** được tìm ở màn hình này (việc tìm nhân khẩu là US-28, S3-T19 đến T21).

### 1.3 Thứ tự "theo số căn hộ" (AC-US27-04) — chờ PO xác nhận
Đã chọn: thứ tự **tự nhiên** (số được so theo giá trị: "2A" trước "10A", "A-9" trước "A-10"; không phân biệt hoa thường; chữ số đứng trước chữ ở cùng vị trí). AC chỉ nói "theo thứ tự số căn hộ".
Màn hình Hộ gia đình của Sprint 1 vẫn sắp theo thứ tự chữ (`ORDER BY apartment_number`), nên hai màn hình có thể khác thứ tự khi số căn hộ có số chữ số khác nhau (ví dụ "A-9" và "A-10"). Dữ liệu trình diễn không bị ảnh hưởng.
Nơi sửa: `HouseholdSearchService.naturalCompare` và `BY_APARTMENT`.

### 1.4 "Tổng số tiền còn nợ hiện tại" gồm những gì (AC-US27-01) — chờ PO xác nhận
Đã chọn, thống nhất với `PaymentService` của Sprint 2: chỉ khoản thu **bắt buộc**; mỗi khoản = phải đóng trừ thanh toán còn hiệu lực (thanh toán đã hủy không tính); **mọi kỳ** của hộ cộng lại (không giới hạn theo tháng);
khoản tự nguyện không phải nợ; khoản phải thu của khoản thu **đã ngừng áp dụng vẫn được tính** (cùng giả định C6 trong `Luu_Y_Cho_PO_S2.md`: nếu PO quyết định loại thì phải sửa ở CẢ `PaymentDao.mandatoryBalances` / `outstanding` và `HouseholdSearchDao.totalOutstandingByHousehold`).
Hộ chưa có khoản phải thu nào (chưa sinh) hiển thị nợ 0, giống `PaymentService.totalOutstanding`.

### 1.5 Quyền xem số nợ trong kết quả tìm hộ
Đã chọn: không thêm quyền mới. `HouseholdSearchService` yêu cầu `HOUSEHOLD_VIEW` (tìm hộ) **và** `FEE_VIEW` (có số nợ). Hiện Thủ quỹ và Quản trị có cả hai nên không đổi gì; nếu PO tạo vai trò chỉ được xem hộ mà không được xem khoản thu thì cần quyết định: ẩn cột nợ hay cho vai trò đó xem nợ.
Xem `Ma_Tran_Vai_Tro_S3.md`.

### 1.6 Hiệu năng (NFR-006.2, mục tiêu 3 giây, chưa chốt)
Từ khóa được lọc trong Java sau khi đọc toàn bộ hộ, và tổng nợ tính bằng một truy vấn tổng hợp cho mọi hộ. Chưa đo trên dữ liệu lớn: việc đo (khoảng 500 hộ, trên H2 chứ chưa phải MySQL) thuộc S3-T31.
<!-- <<< [S3-T02][S3-T03] kết thúc -->

<!-- >>> [S3-T05][S3-T06][S3-T07] bắt đầu: điểm cần PO quyết định của khối 2 (US-29 xem khoản thu và lịch sử thanh toán của một hộ) -->
## Khối 2 – Khoản thu và lịch sử thanh toán của một hộ (US-29)

### 2.1 Khoản thu nào có dòng trong tổng quan (AC-US29-01) — chờ PO xác nhận
Đã chọn: dòng cho (a) mỗi khoản phải thu BẮT BUỘC của hộ, mỗi kỳ một dòng, **kể cả khoản thu đã ngừng áp dụng** (nợ đã phát sinh vẫn phải thấy, cùng giả định C6 trong `Luu_Y_Cho_PO_S2.md`), và (b) mỗi khoản TỰ NGUYỆN đang áp dụng hoặc hộ đã đóng góp.
Khoản bắt buộc mà hộ **chưa có khoản phải thu** (chưa bấm "Sinh khoản phải thu") **không có dòng**: màn hình không biết hộ "phải đóng" bao nhiêu. Nếu PO muốn hiện dòng "Chưa sinh khoản phải thu", cần chọn quy tắc (hộ nào thuộc đối tượng của khoản thu nào) trước.

### 2.2 Khoản tự nguyện trong màn hình tổng quan — chờ PO xác nhận
Đã chọn: khoản tự nguyện hiện dòng với "Phải đóng" và "Còn lại" là "-", cột Đã nộp là tổng đã đóng góp, trạng thái ghi "Tự nguyện (không bắt buộc)" (AC-US21-01: không có số tiền bắt buộc và số còn thiếu; không có Đã đóng / Đóng một phần / Chưa đóng vì không phải nợ). Mọi hộ đều thấy dòng của các đợt tự nguyện đang áp dụng (đã nộp 0 đ nếu chưa đóng góp). Dòng tổng chỉ cộng khoản bắt buộc; tổng đóng góp tự nguyện hiện riêng.
AC-US29-01 chỉ nêu ba trạng thái; nếu PO muốn bỏ khoản tự nguyện khỏi màn hình này thì chỉ cần lọc `lines` ở `HouseholdFeeOverviewService.overview`.

### 2.3 Thanh toán đã hủy hiển thị thế nào (AC-US29-03) — chờ PO xác nhận
Đã chọn: ở **lịch sử** thanh toán đã hủy vẫn có mặt, in nghiêng và làm mờ, cột "Tình trạng" = "Đã hủy", cột "Ghi chú" = "Hủy: lý do (người hủy, thời điểm)". Ở **tổng quan** số đã nộp / còn lại / trạng thái chỉ tính thanh toán còn hiệu lực; cột "Ghi chú" của dòng nêu "n thanh toán đã hủy (số tiền), không tính là đã đóng". Thanh toán đã hủy là bản ghi cuối cùng, không khôi phục được (quy tắc của Sprint 2, US-26).

### 2.4 "Người thu" (AC-US29-02) — chờ PO xác nhận
Đã chọn: "người thu" là tài khoản ghi nhận thanh toán (`payments.recorded_by`, tên đăng nhập, ví dụ `thu.quy`; dữ liệu trình diễn ghi `demo`). Họ tên đầy đủ của người thu chưa được hiển thị vì thanh toán chỉ lưu tên đăng nhập. Nếu PO muốn hiện họ tên, cần nối thêm bảng tài khoản (hoặc lưu họ tên lúc ghi).

### 2.5 Quyền, phạm vi lịch sử, nơi mở màn hình
- Quyền: không thêm quyền mới; `HouseholdFeeOverviewService` yêu cầu `HOUSEHOLD_VIEW` **và** `FEE_VIEW` (Thủ quỹ và Quản trị đều có cả hai; xem `Ma_Tran_Vai_Tro_S3.md`). US-29 là việc của "thủ quỹ".
- Lịch sử là **toàn bộ** thanh toán của hộ (mọi khoản thu, mọi kỳ, cả đã hủy), mới nhất trước, chưa phân trang; lọc theo khoản thu / kỳ / ngày là US-30 (chưa làm trong khối này).
- Màn hình mở từ nút "Khoản thu và thanh toán" của màn hình Tìm kiếm hộ (chọn một hộ rồi bấm). Chưa có nút trong hộp thoại "Chi tiết hộ". Nếu PO muốn cả hai nơi: ghi lại để khối sau thêm nút.
- Chưa chạy thử giao diện bằng tay; việc PO nghiệm thu US-29 (S3-T46) là việc của con người.
<!-- <<< [S3-T05][S3-T06][S3-T07] kết thúc -->

<!-- >>> [S3-T09][S3-T10] bắt đầu: điểm cần PO quyết định của khối 3a (US-31 danh sách hộ chưa đóng) -->
## Khối 3a – Hộ chưa đóng (US-31)

### 3.1 "Khoản thu và kỳ" là một khoản thu — chờ PO xác nhận
Mỗi khoản thu của Sprint 2 đã gắn với MỘT kỳ ("Phí dịch vụ" kỳ 11/2026 và "Phí dịch vụ" kỳ 12/2026 là hai khoản thu khác nhau). Đã chọn: bộ lọc có hai ô, "Khoản thu" (tên) rồi "Kỳ" (các kỳ của tên đó), cùng chọn ra một khoản thu; chưa có lựa chọn "mọi kỳ".
Nếu PO muốn xem nợ cộng dồn mọi kỳ của một tên khoản thu, cần thêm một hàm tổng hợp theo tên (ghi để khối sau).

### 3.2 "Chưa đóng hoặc còn nợ" gồm những hộ nào (AC-US31-01) — chờ PO xác nhận
Đã chọn: mọi hộ có số tiền còn lại lớn hơn 0, tức cả hộ **chưa đóng** lẫn hộ **đóng một phần**, kèm số tiền còn lại (và số phải đóng, đã nộp, trạng thái). Hộ đã đóng đủ (còn lại bằng 0) không có mặt (AC-US31-02). Thanh toán đã hủy không được tính là đã đóng; thanh toán đã sửa tính theo số tiền hiện hành (cùng quy tắc nợ với Sprint 2).

### 3.3 Hộ chưa có khoản phải thu — chờ PO xác nhận
Hộ chưa được "sinh khoản phải thu" cho khoản thu đó không xuất hiện trong danh sách (hệ thống chưa biết hộ phải đóng bao nhiêu). Khi chưa sinh cho hộ nào, màn hình hiện thông báo "Chưa có khoản phải thu nào..." chỉ dẫn sinh khoản phải thu. Nếu một số hộ được sinh còn các hộ khác chưa, hộ chưa sinh vẫn không hiện; cần PO quyết định nếu muốn cảnh báo riêng.

### 3.4 Khoản thu đã ngừng áp dụng và khoản tự nguyện
- Khoản thu đã ngừng áp dụng vẫn chọn được và vẫn liệt kê hộ còn nợ (nợ đã phát sinh không mất đi; cùng giả định C6 trong `Luu_Y_Cho_PO_S2.md`).
- Khoản tự nguyện chọn được nhưng luôn cho danh sách rỗng kèm thông báo (AC-US31-03); hộ chưa đóng góp không bị coi là nợ.
- Quyền: `HOUSEHOLD_VIEW` và `FEE_VIEW` (không thêm quyền mới); người dùng nghiệp vụ là "thành viên Ban quản trị" trong US-31, Thủ quỹ và Quản trị đều dùng được. Xem `Ma_Tran_Vai_Tro_S3.md`.
- Chưa chạy thử giao diện bằng tay; việc PO nghiệm thu US-31 là việc của con người.
<!-- <<< [S3-T09][S3-T10] kết thúc -->

<!-- >>> [S3-T12][S3-T13] bắt đầu: điểm cần PO quyết định của khối 3b (US-32 thống kê thu phí) -->
## Khối 3b – Thống kê thu phí (US-32)

### 4.1 Quyền xem thống kê `REPORT_VIEW` — chờ PO xác nhận
Đã thêm quyền mới `Permission.REPORT_VIEW` ("Xem thống kê thu phí"): **Quản trị hệ thống và Thủ quỹ** (ĐỀ XUẤT). US-32 nói người dùng là "thành viên Ban quản trị" nhưng hệ thống chỉ có hai vai trò; cả hai cần xem số thu. Nếu PO chỉ cho Quản trị, chỉ cần bỏ khối `static` `[S3-T12]` trong `PermissionMatrix` và sửa `PermissionTest`. Quyền được kiểm ở tầng service (kèm `FEE_VIEW`), menu "Thống kê" chỉ hiện với `REPORT_VIEW`.

### 4.2 "Theo tháng" nghĩa là gì — chờ PO xác nhận
Đã chọn: **tháng của kỳ khoản thu** (kỳ có dạng "11/2026"), vì "còn phải thu" chỉ có ý nghĩa theo từng khoản phải thu của một kỳ. Các kỳ không có dạng tháng/năm (ví dụ "Đợt Tết 2027", "Quý 4/2026") được gom vào một dòng **"Kỳ khác (không theo tháng)"** ở cuối.
Hệ quả: thanh toán nộp ngày 31/10 cho kỳ 11/2026 được tính vào tháng 11/2026, không phải tháng 10. Phương án khác: tính "đã thu theo tháng" theo **ngày nộp tiền** (`paid_on`), khi đó "còn lại" không có nghĩa theo tháng nộp; nếu PO muốn, thêm một bảng "Thu theo ngày nộp" riêng.
Nơi sửa: `FeeStatisticsService.monthOf` (cách đọc kỳ) và `byMonth`.

### 4.3 Khoản tự nguyện trong thống kê — chờ PO xác nhận
Đã chọn: khoản tự nguyện có dòng trong bảng "Theo khoản thu và kỳ" chỉ với số **đã thu** (đóng góp còn hiệu lực) và số hộ đóng góp, cột phải thu, còn lại và số hộ chưa đóng hiện "-" (không phải nợ, AC-US21-01). Số đóng góp **được cộng vào "Tổng số đã thu"** để tổng bằng tổng các thanh toán còn hiệu lực trong danh sách thanh toán (AC-US32-02); dòng tổng ghi riêng phần tự nguyện.
Phương án khác: chỉ thống kê khoản bắt buộc (khi đó tổng thống kê nhỏ hơn tổng danh sách thanh toán đúng bằng số tự nguyện). Thống kê riêng từng đợt tự nguyện kèm danh sách hộ đóng góp là US-33 (khối sau).

### 4.4 "Số hộ chưa đóng" và các số đếm — chờ PO xác nhận
AC-US32-01 nêu "số hộ đã đóng, chưa đóng". Đã chọn hiển thị BA số: **Đã đóng** (còn lại bằng 0), **Đóng một phần**, **Chưa đóng** (chưa nộp đồng nào); "chưa đóng đủ" = đóng một phần + chưa đóng, khớp với danh sách hộ chưa đóng của US-31 (cùng số dòng, cùng tổng còn lại; có test).
Với một khoản thu, số đếm là số hộ; với một tháng gồm nhiều khoản thu, số đếm là số **khoản phải thu** (hộ × khoản thu), nên cột ghi "Số khoản phải thu".

### 4.5 Phạm vi số liệu
- Tổng cộng cộng mọi kỳ và mọi khoản thu, kể cả khoản thu đã ngừng áp dụng (nợ và tiền đã thu vẫn là thật).
- Khoản thu bắt buộc chưa sinh khoản phải thu cho hiện số 0, không báo lỗi (AC-US32-03); khi chưa có khoản thu nào, các bảng trống và dòng tổng là 0 đ.
- Thanh toán đã hủy không tính; thanh toán đã sửa tính theo số tiền hiện hành (cần PO xác nhận, cùng quy tắc OQ-14 trong `Luu_Y_Cho_PO_S2.md` mục D1).
- Hiệu năng: hai truy vấn tổng hợp cho mọi khoản thu; chưa đo trên dữ liệu lớn (thuộc S3-T31, đo trên H2 chứ chưa phải MySQL). Chưa chạy thử giao diện bằng tay.
<!-- <<< [S3-T12][S3-T13] kết thúc -->

<!-- >>> [S3-T16][S3-T17][S3-T19][S3-T20] bắt đầu: điểm cần PO quyết định của khối 4 (US-33 thống kê đợt đóng góp tự nguyện, US-28 tìm nhân khẩu) -->
## Khối 4 – Đợt đóng góp tự nguyện (US-33) và tìm nhân khẩu (US-28)

### 5.1 Quyền xem thống kê đợt đóng góp — chờ PO xác nhận
Đã chọn: dùng lại `REPORT_VIEW` của khối 3b (Quản trị và Thủ quỹ, ĐỀ XUẤT, xem mục 4.1) cùng `FEE_VIEW`, kiểm ở tầng service (`ContributionStatisticsService`); menu "Đóng góp tự nguyện" chỉ hiện với `REPORT_VIEW`. Nếu PO đổi `REPORT_VIEW` (ví dụ chỉ Quản trị) thì màn hình này đổi theo, không cần sửa gì thêm.

### 5.2 "Người đóng góp" là hộ, và cột "ngày" — chờ PO xác nhận
US-33 nói "các hộ đã đóng góp cùng số tiền của họ". Đã chọn: **mỗi hộ MỘT dòng**, số tiền là tổng các lần hộ đó đóng góp còn hiệu lực, kèm số lần. Cột "Ngày đóng góp" hiện ngày đó nếu đóng một lần; đóng nhiều lần thì hiện ngày gần nhất kèm ngày lần đầu (ví dụ "03/11/2026 (gần nhất; lần đầu 02/11/2026)").
Phương án khác: mỗi LẦN đóng góp một dòng (hộ, số tiền, ngày từng lần). Chưa làm vì AC nói theo hộ; nếu PO cần thì thêm một hàm đọc `PaymentDao.list` (đã có sẵn dữ liệu trong `forFee`).
Cũng chưa có tên người nộp: thanh toán chỉ gắn với hộ, không ghi người trong hộ đã nộp tiền (cùng giới hạn như "người thu" ở mục 2.4).

### 5.3 Cách tính đóng góp — chờ PO xác nhận
Giống mọi nơi khác (US-21, US-26, US-32): chỉ thanh toán CÒN HIỆU LỰC; thanh toán đã hủy không tính (hộ chỉ có đóng góp đã hủy thì rời khỏi danh sách); thanh toán đã sửa tính theo số tiền và ngày hiện hành. Đợt đã ngừng áp dụng vẫn xem được (tiền đã đóng góp là thật). Đợt chưa có ai đóng góp: tổng 0 đ, danh sách rỗng, thông báo "chưa có khoản đóng góp nào" (không báo lỗi).

### 5.4 Hộ chưa đóng góp không bị đánh dấu nợ (AC-US33-02)
Màn hình không có cột trạng thái và không liệt kê hộ chưa đóng góp; dưới bảng luôn có dòng ghi "Hộ không có trong danh sách là hộ chưa đóng góp; đóng góp tự nguyện không phải là khoản nợ." Có test xác nhận danh sách nợ (`PaymentService.outstandingDues`) và danh sách hộ chưa đóng (US-31) của đợt tự nguyện luôn rỗng, và tổng nợ của hộ không đổi theo đợt tự nguyện.
Chọn một khoản thu BẮT BUỘC ở màn hình này không xảy ra (ô chọn chỉ có đợt tự nguyện); gọi thẳng service bị từ chối kèm hướng dẫn xem màn hình "Thống kê".

### 5.5 Nơi đặt màn hình đợt đóng góp
Đã chọn: **menu riêng "Đóng góp tự nguyện"** thay vì thêm thẻ vào màn hình Thống kê, để không sửa `FeeStatisticsPanel` của khối 3b (ít xung đột). Nếu PO muốn gộp thành một thẻ trong "Thống kê": chuyển nội dung `ContributionStatisticsPanel` thành thẻ thứ ba của `FeeStatisticsPanel` và bỏ menu.

### 5.6 Tìm nhân khẩu: tìm theo những gì — chờ PO xác nhận
AC-US28-01 nêu "họ tên hoặc thông tin cơ bản". Đã chọn: khớp khi **họ tên** chứa từ khóa (không phân biệt hoa thường và dấu), hoặc **ngày sinh** (dạng dd/MM/yyyy, gõ "12/03/1980" hoặc "1980"), hoặc **số căn hộ** của hộ chứa từ khóa (`b202` khớp `B-202`). Đã cố ý **không** tìm theo: số giấy tờ, quan hệ với chủ hộ, tên chủ hộ (một từ khóa như "hộ" khớp mọi chủ hộ, "Nguyễn" khớp mọi người trong hộ của chủ hộ họ Nguyễn: nhiều kết quả không phải người cần tìm).
**Số giấy tờ không được tìm**: US-35 yêu cầu che số giấy tờ, nên nếu cho tìm theo số thì người chỉ thấy bản che (Thủ quỹ) vẫn dò ra số đầy đủ. Nếu PO muốn tìm theo số giấy tờ, chỉ cho người có quyền xem đầy đủ (S3-T27 `ID_VIEW_FULL`) và so cả số; nơi sửa: `ResidentSearchService.matches`.
Từ khóa rỗng trả về mọi nhân khẩu (màn hình mở ra là thấy tất cả, như Tìm kiếm hộ). Người đã rời đi vẫn có trong kết quả kèm trạng thái "Đã rời đi" (vẫn nằm trong lịch sử, AC-US11-03); nếu PO muốn mặc định ẩn người đã rời đi thì lọc theo `status()`.
Kết quả theo họ tên (không dấu), không phải theo số căn hộ như tìm hộ: người cần tìm là một con người, hộ chỉ là thông tin kèm theo.

### 5.7 Quyền và thông tin hộ trong kết quả
Đã chọn: chỉ cần `RESIDENT_VIEW` (đúng yêu cầu của khối; Thủ quỹ và Quản trị đều có); kết quả kèm số căn hộ và tên chủ hộ của hộ chứa nhân khẩu mà không đòi thêm `HOUSEHOLD_VIEW` (giống `ResidentService.listAll` của Sprint 1 đã kèm số căn hộ). Nếu PO tách vai trò chỉ được xem nhân khẩu mà không được xem hộ thì cần quyết định: ẩn tên chủ hộ hay đòi cả hai quyền. Nút "Chi tiết hộ" chỉ hiện với `HOUSEHOLD_VIEW`.

### 5.8 Số giấy tờ trong kết quả (liên quan US-35, S3-T26 / S3-T27)
Khối này **hiện số giấy tờ nguyên văn** (nếu nhân khẩu có) ở cột "Số giấy tờ"; việc che (đề xuất `*****6789`) và phân quyền xem đầy đủ do T26 / T27 làm sau, chỉ phải thay MỘT hàm `ResidentSearchService.idNumberText` (xem `Ghi_Chu_Ma_S3.md` mục 5.2). Trong lúc chờ, cột này lộ số giấy tờ đầy đủ cho cả Thủ quỹ: **không nên phát hành bản này trước khi T26 và T27 xong**.
- Chưa chạy thử giao diện hai màn hình mới bằng tay; việc PO nghiệm thu US-33 và US-28 (S3-T46 trở đi) là việc của con người.
<!-- <<< [S3-T16][S3-T17][S3-T19][S3-T20] kết thúc -->








