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

<!-- >>> [S3-T22][S3-T23][S3-T24] bắt đầu: điểm cần PO quyết định của khối 5 (US-38 sao lưu và khôi phục dữ liệu) -->
## Khối 5 – Sao lưu và khôi phục dữ liệu (US-38)

### 6.1 Tệp sao lưu chứa mã băm mật khẩu và dữ liệu cá nhân — cần bảo vệ
Tệp sao lưu có MỌI bảng: mã băm và muối mật khẩu của mọi tài khoản (`accounts`), họ tên, ngày sinh, **số giấy tờ ĐẦY ĐỦ chưa che** (`residents.id_number`; việc che của US-35 chỉ áp dụng khi hiển thị, không áp dụng cho tệp sao lưu), thông tin liên hệ của chủ hộ, và toàn bộ thanh toán.
Hệ quả: (a) ai lấy được tệp có thể dò mật khẩu ngoại tuyến (PBKDF2, vẫn là tấn công khả thi với mật khẩu yếu) và đọc dữ liệu cá nhân; (b) tệp **không được mã hóa** và không được đưa lên Git (`.gitignore` đã bỏ qua `backups/`, `*.bmbak`); (c) tệp tạo ra có quyền `rw-------` trên hệ điều hành POSIX; **từ khối 9 (F-02) trên Windows tệp cũng được đặt quyền chỉ còn chủ sở hữu** (ACL), và thư mục cũng vậy nếu ứng dụng tự tạo ra nó; thư mục có sẵn do người dùng chọn thì KHÔNG bị đổi quyền. Nếu không đặt được quyền (ví dụ ổ đĩa không hỗ trợ ACL) thì ứng dụng ghi cảnh báo vào nhật ký và vẫn sao lưu, nên vẫn nên đặt `backup.dir` ở nơi chỉ Quản trị truy cập.
Đề xuất cho PO: đặt `backup.dir` ở nơi chỉ Quản trị truy cập; xem xét mã hóa tệp bằng mật khẩu hoặc dùng ổ đĩa mã hóa nếu sao lưu ra ngoài máy (chưa làm: cần quyết định quản lý khóa). Đây là rủi ro liên quan NFR bảo vệ dữ liệu cá nhân và US-35.

### 6.2 Sao lưu logic JDBC khác `mysqldump` — chờ PO xác nhận
Đã chọn: sao lưu bằng chính kết nối JDBC của ứng dụng (đọc từng bảng, ghi tệp định dạng riêng), vì `mysqldump` không có trên máy người dùng cuối và không chạy được trên H2 dùng để kiểm thử. Khác biệt cần biết:
- chỉ sao lưu DỮ LIỆU của 11 bảng của ứng dụng; không sao lưu cấu trúc bảng, chỉ mục, người dùng và quyền MySQL, cấu hình MySQL, file `bluemoon.local.properties`;
- tệp **chỉ khôi phục được bằng ứng dụng này** (không nạp được bằng `mysql < tệp`), và chỉ vào CSDL có cùng tập cột (tệp của phiên bản cấu trúc khác bị từ chối rõ ràng, không đoán mò);
- với kho dữ liệu lớn hoặc cần sao lưu vật lý / theo thời điểm (binlog), nên dùng thêm công cụ của MySQL; nếu PO muốn đổi sang `mysqldump`, nơi thay là `BackupService`.

### 6.3 Giá trị đề xuất chưa chốt — chờ PO xác nhận
| Mục | Giá trị đã chọn | Ghi chú |
|---|---|---|
| Lịch sao lưu tự động | `backup.schedule=daily` (mặc định trong `AppConfig` và file mẫu) | US-38 ghi "đề xuất: hằng ngày, chưa chốt". Đặt `off` để tắt. Nếu PO chọn mặc định `off` thì sửa `AppConfig.DEFAULT_BACKUP_SCHEDULE` và file mẫu. |
| Thế nào là "hằng ngày" | Mỗi ngày dương lịch (múi giờ Việt Nam) có tối đa MỘT bản tự động, làm khi ứng dụng đang chạy | Máy tắt cả ngày thì ngày đó không có bản. Không có giờ cố định (ví dụ 23:00) vì ứng dụng là phần mềm máy bàn, không chạy nền suốt ngày. |
| Thư mục sao lưu | `backup.dir=backups` (cạnh nơi chạy ứng dụng) | Đường dẫn tương đối tính từ thư mục chạy; nên đặt đường dẫn tuyệt đối trên ổ KHÁC ổ chứa MySQL, nếu không sự cố ổ đĩa mất cả hai. |
| Số bản giữ lại | Không giới hạn, không tự xóa bản cũ | Mỗi ngày một tệp sẽ chiếm dần ổ đĩa; PO cần chọn chính sách giữ (ví dụ 30 bản gần nhất) hoặc giao người dùng tự dọn. |
| Ai được sao lưu / khôi phục | Chỉ Quản trị hệ thống (`Permission.BACKUP_RESTORE`) | Thủ quỹ không thấy mục menu và bị chặn ở tầng service (AC-US38-04). Cần PO xác nhận cùng ma trận vai trò (OQ-04). |
| Tên tệp / phần mở rộng | `bluemoon_backup_yyyyMMdd_HHmmss.bmbak` (thêm `_2`, `_3` nếu trùng giây) | Tên theo đồng hồ ứng dụng (múi giờ Việt Nam). |

### 6.4 Sau khôi phục người dùng phải đăng nhập lại — chờ PO xác nhận
Khôi phục thay cả bảng tài khoản, nên tài khoản đang đăng nhập có thể không còn trong bản sao lưu hoặc có mật khẩu / vai trò khác. Đã chọn: khôi phục thành công thì **kết thúc phiên** và đưa về màn hình đăng nhập (đăng nhập bằng tài khoản có trong bản sao lưu). Nếu khôi phục thất bại thì giữ nguyên dữ liệu và phiên.
Phòng khóa mình ngoài hệ thống: tệp không có tài khoản Quản trị nào bị từ chối trước khi xóa bất cứ gì. Không kiểm tra thêm việc tài khoản Quản trị trong tệp có đang bị vô hiệu hóa hay không (nếu tất cả Quản trị trong tệp bị vô hiệu hóa thì không ai đăng nhập được; quản trị cơ sở dữ liệu phải sửa bảng `account_status` bằng tay).
Xác nhận: hộp thoại cảnh báo ba dòng (dữ liệu hiện tại bị thay thế hoàn toàn, thay đổi sau lúc sao lưu mất và không hoàn tác, phải đăng nhập lại), nút mặc định là "Hủy", kèm bản xem trước (thời điểm sao lưu, số bản ghi từng bảng, tổng tiền đã thu). Không bắt gõ lại mật khẩu hay gõ chữ xác nhận; nếu PO muốn mạnh hơn thì thêm trong `BackupActions.restore`.

### 6.5 Sao lưu tự động là tác vụ hệ thống
Bộ lập lịch chạy từ lúc mở ứng dụng (kể cả khi chưa ai đăng nhập) nên không thể kiểm quyền theo phiên; nó gọi hàm nội bộ không kiểm phiên, quyền của nó là cấu hình `backup.schedule` trong file cục bộ (người sửa được file này đã có quyền trên máy). Mọi thao tác bằng tay vẫn kiểm `BACKUP_RESTORE`. Bản tự động cũng chứa mã băm mật khẩu (mục 6.1).
Chỉ chạy khi ứng dụng đang mở; chưa có thông báo trên giao diện khi sao lưu tự động thất bại (chỉ ghi log). Nhiều máy cùng dùng một MySQL: mỗi máy tự sao lưu theo thư mục riêng của nó, có thể trùng ngày; chưa có khóa điều phối.

### 6.6 Khôi phục là THAY THẾ, không trộn
Đã chọn: xóa sạch rồi nạp lại đúng nội dung tệp; không có chế độ "trộn" hay "chỉ khôi phục một bảng". Mọi thay đổi sau thời điểm sao lưu (kể cả thanh toán mới) mất. Khuyến nghị cho PO: sao lưu một bản NGAY TRƯỚC khi khôi phục (chưa tự động hóa việc này); đóng các bản ứng dụng đang mở trên máy khác trước khi khôi phục (chưa có cơ chế khóa: người đang làm việc trong lúc khôi phục có thể gặp lỗi hoặc ghi đè dữ liệu vừa khôi phục).

### 6.7 Khôi phục cần cùng cấu trúc bảng
Tệp ghi tên cột; khôi phục so với cột thật của CSDL và từ chối nếu khác. Khi một sprint sau thêm cột hoặc bảng, tệp cũ sẽ không khôi phục được vào CSDL mới (chưa có cơ chế nâng cấp tệp); thêm bảng thì phải thêm vào `BackupService.TABLES` (có test canh).

### 6.8 Chưa kiểm chứng trên MySQL thật
Mọi kiểm thử chạy trên H2 chế độ MySQL. Điểm cần chạy thử trên MySQL 8 (S3-T46 trở đi, người thật): (1) sao lưu và khôi phục trọn vòng với dữ liệu trình diễn lớn (S3-T29); (2) `AUTO_INCREMENT` sau khôi phục: MySQL InnoDB tự đẩy bộ đếm lên theo id lớn nhất khi chèn id tường minh nên thêm bản ghi mới không trùng id (theo tài liệu MySQL, chưa thử); lệnh `DELETE` không làm bộ đếm lùi nên không xung đột; (3) ảnh chụp `REPEATABLE READ` khi đang có người ghi thanh toán (H2 mặc định READ COMMITTED nên test không chứng minh được tính nhất quán này); (4) một giao dịch khôi phục lớn không vượt giới hạn của MySQL (`innodb_buffer_pool`, `max_allowed_packet` với lô 500 dòng đã được giữ nhỏ).
<!-- <<< [S3-T22][S3-T23][S3-T24] kết thúc -->

<!-- >>> [S3-T26][S3-T27] bắt đầu: điểm cần PO quyết định của khối 6 (US-35 che số giấy tờ tùy thân) -->
## Khối 6 – Che số giấy tờ tùy thân (US-35)

### 7.1 Cách che: 4 ký tự cuối — chờ PO xác nhận
AC-US35-01 ghi "chỉ hiển thị 4 ký tự cuối (mục tiêu đề xuất, chưa chốt)". Đã chọn: giữ **4 ký tự cuối**, **mỗi ký tự bị che là một dấu `*`** (số 9 chữ số hiện `*****6789`, số 12 chữ số hiện `********6789`).
Hai điểm nhỏ cần PO biết: (a) số dài hiện nhiều dấu sao hơn số ngắn, nên người nhìn biết số có 9 hay 12 chữ số (nếu PO muốn giấu cả độ dài: dùng số dấu sao cố định, sửa ở `IdNumberMask.mask`); (b) số có **không quá 4 ký tự thì che hết** (`****`), vì hiện cả 4 ký tự của số 4 ký tự là lộ nguyên số (hệ thống hiện chỉ nhận số 9 hoặc 12 chữ số nên trường hợp này không xảy ra trong thực tế). Nhân khẩu chưa có số: ô để trống.
Nơi sửa: `IdNumberMask` (`VISIBLE_TAIL`, `MASK_CHAR`, `mask`).

### 7.2 Danh sách luôn che, kể cả với Quản trị; số đầy đủ chỉ ở hồ sơ — chờ PO xác nhận
AC-US35-01 áp dụng cho "danh sách hoặc kết quả tìm kiếm" không phân vai trò; AC-US35-02/03 nói việc xem đầy đủ khi "mở một nhân khẩu / mở hồ sơ nhân khẩu". Đã chọn: **mọi danh sách và kết quả tìm kiếm là bản che cho cả Quản trị**; số đầy đủ chỉ qua `ResidentService.get` (hồ sơ một nhân khẩu), tức hai nơi trên giao diện: **form sửa nhân khẩu** và nút **"Xem số giấy tờ"** (có hộp thoại xác nhận) ở màn hình Nhân khẩu và Chi tiết hộ.
Phương án khác: cho Quản trị thấy số đầy đủ ngay trong danh sách (khi đó AC-US35-01 chỉ đúng với Thủ quỹ; cần thêm cột và sửa `ResidentViewBuilder`). Danh sách Nhân khẩu của Sprint 1 vốn không có cột số giấy tờ nên không đổi hình dạng.

### 7.3 Ai được xem đầy đủ: `ID_VIEW_FULL` chỉ Quản trị — chờ PO xác nhận (cùng OQ-04)
Đã thêm quyền mới `Permission.ID_VIEW_FULL` ("Xem đầy đủ số giấy tờ tùy thân"): **Quản trị hệ thống có, Thủ quỹ không** (đề bài US-35 và BRIEF). Kiểm ở **tầng service** (`ResidentService.get`): Thủ quỹ gọi thẳng service cũng chỉ nhận bản che. Nếu PO muốn Thủ quỹ cũng xem được (ví dụ để đối chiếu khi thu phí): thêm `Permission.ID_VIEW_FULL` vào tập của Thủ quỹ trong `PermissionMatrix` và `PermissionTest.TREASURER_ALLOWED`.
Ghi chú vai trò sau này: nếu PO tạo vai trò có `RESIDENT_EDIT` mà không có `ID_VIEW_FULL`, người đó thấy ô số giấy tờ ở form sửa dạng chỉ đọc (bản che) và lưu form thì số đang lưu được giữ nguyên; không thể xóa hay đổi số của người khác qua form đó, nhưng có thể thêm nhân khẩu mới kèm số tự nhập. Cần PO xác nhận nếu muốn chặn cả việc nhập số ở form thêm.

### 7.4 Tệp sao lưu và việc "xuất" dữ liệu (AC-US35-02) — cần PO biết
- Ứng dụng **chưa có** chức năng xuất danh sách nhân khẩu. Việc xuất duy nhất tạo ra tệp chứa dữ liệu cá nhân là **sao lưu** (khối 5), chỉ Quản trị (`BACKUP_RESTORE`); Thủ quỹ bị từ chối và không tạo được tệp (test). Coi đó là phần "xuất bị từ chối" của AC-US35-02 trong phạm vi hiện có.
- **Tệp sao lưu chứa số giấy tờ ĐẦY ĐỦ** (và mã băm mật khẩu), không che, không mã hóa. Cố ý không đổi: khôi phục cần đủ dữ liệu. Rủi ro đã nêu ở mục 6.1; US-35 không giải quyết được vì tệp không phải màn hình. Đề xuất giữ nguyên: bảo vệ bằng quyền thư mục `backup.dir`, và mã hóa tệp là quyết định riêng của PO (chưa làm).
- Khi sau này thêm chức năng xuất (US-36 có nhắc "lần xuất dữ liệu"), chức năng đó phải kiểm `ID_VIEW_FULL` hoặc dùng `IdNumberMask`.

### 7.5 Xác nhận có lưu số giấy tờ hay không (OQ-08) — chờ PO
Mục tiêu "Xác nhận có lưu số giấy tờ hay không (OQ-08)" của US-35 là việc của PO, không phải của mã. Hệ thống hiện **vẫn lưu** số CCCD/CMND (tùy chọn, 9 hoặc 12 chữ số) ở bảng `residents` và dữ liệu trình diễn có 6 số giả. Nếu PO quyết định không lưu: bỏ ô số ở form và cột `id_number` (phải sửa cả script `03_nhan_khau.sql`, sao lưu và test), che số khi đó không còn cần.

### 7.6 Việc xem số đầy đủ chưa được ghi nhật ký
Mỗi lần Quản trị xem số đầy đủ (nút hoặc form sửa) hiện **không để lại dấu vết**. US-36 (nhật ký thao tác) là khối sau; nếu PO muốn truy vết ai đã xem số giấy tờ của ai, khối đó cần ghi một dòng cho mỗi lần gọi `ResidentService.get` của người có `ID_VIEW_FULL`.

### 7.7 Số giấy tờ không được tìm kiếm (nối mục 5.6 và 5.8)
Đã giữ: tìm nhân khẩu **không** tìm theo số giấy tờ (kể cả 4 ký tự cuối), nếu không người chỉ thấy bản che vẫn dò ra số. Điều kiện ở mục 5.8 ("không nên phát hành trước khi T26 và T27 xong") nay đã được đáp ứng ở tầng mã: số giấy tờ trong kết quả tìm kiếm và mọi danh sách là bản che; việc nghiệm thu giao diện là việc của con người.
- Chưa chạy thử giao diện (nút xem số, hộp thoại xác nhận, ô chỉ đọc) bằng tay; việc PO nghiệm thu US-35 là việc của con người.
<!-- <<< [S3-T26][S3-T27] kết thúc -->

<!-- >>> [S3-T29] bắt đầu: điểm cần PO quyết định của khối 7 (US-39 hiệu năng), phần dữ liệu lớn -->
## Khối 7 – Hiệu năng: dữ liệu lớn, chỉ mục, đo thời gian (US-39)

### 8.1 Quy mô và nội dung bộ dữ liệu lớn — chờ PO xác nhận
AC-US39-01 đề xuất "500 hộ, 2.000 nhân khẩu" (chưa chốt). Đã chọn đúng quy mô đó: 500 hộ (`T1-0101` đến `T5-2005`), 2.000 nhân khẩu, 2.000 khoản phải thu, 2.640 thanh toán (gồm 415 đã hủy); toàn bộ bịa đặt, không dữ liệu thật.
Hai điều PO nên biết: (a) bộ này có khoản thu của riêng nó (Phí vệ sinh, Phí an ninh, Quỹ khuyến học); nếu PO đã tạo khoản thu trùng tên và kỳ thì việc nạp bị từ chối bằng thông báo và không ghi gì. (b) Bộ này chỉ để trình diễn và đo hiệu năng, KHÔNG nên nạp vào CSDL dùng thật: cờ `--demo-large` chỉ nạp được khi chưa có hộ `T1-0101` trở đi, nhưng không có chức năng xóa bộ này đi.
Không có biến động, tạm trú, tài khoản trong bộ lớn. Phân bố trạng thái (1.000 đã đóng, 600 đóng một phần, 400 chưa đóng) do người viết mã tự chọn để các danh sách "hộ chưa đóng" đủ dài để đo; không phản ánh thực tế thu phí của tòa nhà.
Nạp lần hai bằng `--demo-large` làm ứng dụng báo lỗi rồi thoát (giống `--demo`); dùng cờ này một lần cho mỗi CSDL.
<!-- <<< [S3-T29] kết thúc -->

<!-- >>> [S3-T30] bắt đầu: điểm cần PO quyết định của khối 7 (US-39 hiệu năng), phần chỉ mục -->
### 8.2 Chỉ mục: chưa chạy trên MySQL thật
Đã thêm 7 chỉ mục (`Database/12_chi_muc.sql`: tên chủ hộ, họ tên nhân khẩu, khoản phải thu theo khoản thu và kỳ, thanh toán theo khoản phải thu và trạng thái, theo ngày nộp, theo khoản thu và kỳ, khoản thu theo kỳ). Các cột còn lại được tìm kiếm (số căn hộ, mã hộ, mã khoản thu) đã có chỉ mục từ khóa duy nhất hoặc khóa ngoại.
**Chưa được chạy trên MySQL 8 thật** (máy không có MySQL). Bộ nạp tránh `CREATE INDEX IF NOT EXISTS` (MySQL 8 không có) bằng cách hỏi `DatabaseMetaData.getIndexInfo` rồi mới tạo, và bỏ qua lỗi "tên chỉ mục đã tồn tại" (mã 1061) làm lưới an toàn; cả hai chỉ được kiểm trên H2.
Người chạy thử đầu tiên trên MySQL cần kiểm: (1) khởi động ứng dụng hai lần liên tiếp không lỗi; (2) `SHOW INDEX FROM payments` thấy `ix_payments_receivable_status`, `ix_payments_paid_on`, `ix_payments_fee_period` (và MySQL có thể tự bỏ chỉ mục ngầm của khóa ngoại `receivable_id`, `fee_id` vì đã có chỉ mục ghép dẫn đầu cùng cột, đó là bình thường); (3) không chạy trực tiếp file `12_chi_muc.sql` hai lần bằng công cụ dòng lệnh MySQL (lần hai báo "Duplicate key name", chỉ ứng dụng mới chạy lại được an toàn).
Thứ tự chạy: sau mọi script tạo bảng, mỗi lần khởi động ứng dụng.

### 8.3 Tìm kiếm vẫn quét toàn bảng — cần PO biết khi số hộ tăng
Tìm hộ và tìm nhân khẩu (bỏ dấu, không phân biệt hoa thường) hiện tải hết hộ / nhân khẩu rồi lọc trong Java (tìm hộ còn dùng `LIKE '%từ khóa%'` ở tầng DAO); chỉ mục không làm cách này nhanh hơn. Ở 500 hộ và 2.000 nhân khẩu tốn vài chục mili giây. Khi số hộ lên hàng chục nghìn thì cần đổi cách tìm (cột chuẩn hóa không dấu, hoặc chỉ mục toàn văn): chưa làm vì ngoài phạm vi US-39 và chưa cần ở quy mô của tòa nhà.
<!-- <<< [S3-T30] kết thúc -->

<!-- >>> [S3-T31] bắt đầu: điểm cần PO quyết định của khối 7 (US-39 hiệu năng), phần đo thời gian -->
### 8.4 Mục tiêu 3 giây và cách đo — chờ PO xác nhận
Mục tiêu "ít nhất 95% số lần chạy trong 3 giây, tối đa 3 người dùng đồng thời" là đề xuất chưa chốt của AC-US39. Đã đo đúng theo đó (30 lần mỗi lượt, 3 luồng đồng thời) ở **tầng service trên H2 trong bộ nhớ**: mọi lượt đều 100% trong 3 giây, chậm nhất p95 khoảng 80 ms (số liệu trong `Ket_Qua_Kiem_Thu_S3.md`, mục Khối 7).
Số này **không** chứng minh được mục tiêu trên máy người dùng thật: chưa tính dựng bảng Swing, chưa có MySQL thật qua đĩa và mạng nội bộ, chưa có ba máy thật. Việc đo lại trên MySQL và đo giao diện (bấm nút tới khi bảng hiện đủ) là việc của con người (nên làm cùng lần chạy thử MySQL ở mục 8.2).
Nếu PO muốn mục tiêu chặt hơn (ví dụ 1 giây) thì kết quả hiện tại vẫn đạt trên H2, nhưng nên đo lại trên MySQL trước khi cam kết.

### 8.5 Tác dụng của chỉ mục chưa chứng minh được
Thử trên H2 với bộ dữ liệu lớn cho thấy 7 chỉ mục mới không làm các truy vấn nhanh hơn (danh sách hộ chưa đóng còn chậm hơn vài mili giây khi có chỉ mục, chưa rõ nguyên nhân; số liệu ở `Ket_Qua_Kiem_Thu_S3.md` mục Khối 7). Giữ lại vì AC-US39 yêu cầu đánh chỉ mục và chi phí thấp; PO nên coi giá trị của chúng là CHƯA CHỨNG MINH cho tới khi đo trên MySQL thật, và nếu đo không có lợi thì bỏ chỉ mục trước tiên là `ix_payments_receivable_status`.
<!-- <<< [S3-T31] kết thúc -->

<!-- >>> [S3-T33] bắt đầu: điểm cần PO biết từ việc rà soát chữ và thông báo (khối 8, US-40) -->
## Khối 8 – Chữ, thông báo và hồi quy (US-40 và các điểm đã tìm thấy)

### 9.1 Diện tích hiện dạng "72,5" ở mọi danh sách — đề xuất, chờ PO
Trước đây các danh sách hộ hiện diện tích thô ("72.50"), màn hình khác hiện "72,5". Từ T33 mọi nơi dùng `Money.formatNumber` ("72,5"; "65" khi không có phần lẻ). Đây là quyết định hiển thị của người viết mã, chưa có AC nêu cụ thể (`Ra_Soat_Chu_Va_Thong_Bao_S3.md`, R-09). Số lưu và số tính tiền không đổi.

### 9.2 Chữ tiếng Việt của hộp thoại chuẩn Swing chưa được xem bằng mắt (R-04)
Nút "OK / Cancel / Yes / No" của hộp thoại và chữ của hộp chọn tệp được đặt sang tiếng Việt qua `UIManager` (`Ui.useVietnameseStandardTexts`, gọi một lần lúc khởi động). Việc này **chưa được mở giao diện thật để xem**: tùy giao diện Swing (Look and Feel) một số khóa có thể không có tác dụng. Cần người chạy ứng dụng nhìn các hộp thoại Xác nhận, Chọn tệp sao lưu, Khôi phục. Nếu một khóa không có tác dụng thì chữ đó vẫn hiện bằng tiếng Anh.

### 9.3 Giữ "Chi tiết kỹ thuật" khi không kết nối được MySQL lúc khởi động (R-13)
Thông báo lỗi khởi động còn kèm thông báo gốc của trình điều khiển để người cài đặt chẩn đoán cấu hình. Ứng dụng chưa ghi nhật ký ra tệp nên đây là chỗ duy nhất có thông tin đó. PO có muốn ẩn đi (người dùng cuối không thấy) hay giữ như hiện nay?

### 9.4 "đ" hay "VND" (R-17)
AC-US40-02 viết "đơn vị VND"; toàn ứng dụng viết "7.000 đ" từ Sprint 2. Giữ "đ" hay đổi toàn bộ sang "VND"? Đổi chỉ cần sửa `Money.format` nhưng ảnh hưởng mọi test so chuỗi tiền.

### 9.5 Tên ô "Số CCCD/CMND" và cột "Số giấy tờ" (R-15)
Ô nhập ở form nhân khẩu ghi "Số CCCD/CMND" (đúng loại giấy tờ được chấp nhận), các màn hình tìm ghi "Số giấy tờ". PO có muốn thống nhất một tên?
<!-- <<< [S3-T33] kết thúc -->

<!-- >>> [S3-T37] bắt đầu: điểm cần PO biết từ hồi quy ba sprint (khối 8): ô tìm cũ, phiên đang mở, ngày sinh và biến động -->
### 9.6 Ô tìm cũ khác ô tìm mới (quan sát O-05, không phải lỗi) — cần PO quyết định
Ô tìm của màn hình Hộ gia đình và Nhân khẩu (Sprint 1) phân biệt dấu gạch và dấu tiếng Việt ("A101" không ra "A-101", "mau" không ra "Mẫu"), còn màn hình Tìm kiếm và Tìm nhân khẩu (Sprint 3) thì không. AC Sprint 1 không yêu cầu bỏ dấu. Không có AC nào bị vi phạm nên KHÔNG ghi là lỗi. PO có muốn làm hai nơi giống nhau (nếu có, việc của S3-T41, dùng chung `SearchText`) hay giữ nguyên hành vi Sprint 1? Xem `Ket_Qua_Hoi_Quy_S3.md` mục 3.2.

### 9.7 Phiên đang mở không bị kết thúc khi tài khoản bị vô hiệu hóa hoặc hạ vai trò (O-01)
Đã ghi từ Sprint 2 (Javadoc của `AccountService.deactivate`: "phiên đang mở của tài khoản đó chỉ kết thúc khi người đó đăng xuất") và kiểm lại ở hồi quy: quản trị tự vô hiệu hóa (còn quản trị khác) hoặc tự hạ vai trò vẫn dùng đủ quyền Quản trị đến khi đăng xuất. Mỗi máy giữ phiên riêng trong bộ nhớ nên việc thu hồi phiên của người khác cần thêm cơ chế kiểm tra lại CSDL mỗi lần gọi. PO có cần không, hay chấp nhận cho một ứng dụng chạy trên máy nội bộ?

### 9.8 Quy tắc ngày sinh và biến động (L-01) — chờ PO xác nhận cách xử lý
Đề xuất khi sửa (S3-T39): sửa ngày sinh bị từ chối nếu ngày sinh mới sau ngày hiệu lực sớm nhất của biến động hoặc ngày bắt đầu sớm nhất của tạm trú / tạm vắng, kèm thông báo nêu ngày đó. Phương án khác: cho phép sửa nhưng yêu cầu sửa biến động trước (hiện chưa có chức năng sửa biến động). Xem `Ket_Qua_Hoi_Quy_S3.md` mục 1.1.

**Cập nhật khối 9: ĐÃ LÀM theo đề xuất trên** (S3-T39). Ngày sinh bằng đúng ngày hiệu lực vẫn cho; thông báo nêu ngày và loại bản ghi đang cản. PO vẫn có thể đổi sang phương án khác; hiện bị chặn thì người dùng không có đường sửa biến động sai (không có chức năng sửa biến động), chỉ có thể giữ nguyên ngày sinh.
<!-- <<< [S3-T37] kết thúc -->

<!-- >>> [S3-T41] bắt đầu: điểm cần PO biết sau khối 9 (sao lưu, khôi phục, thống kê, giới hạn đã biết) -->
## Khối 9 – Sau review Opus 5.5 (điểm chờ PO và giới hạn đã biết)

### 10.1 Mã băm của tệp sao lưu KHÔNG chống người cố ý sửa — chờ PO quyết định HMAC (F-03)
Tệp `.bmbak` có dòng mã băm SHA-256 ở cuối, nhưng không có khóa bí mật, nên ai sửa tệp có thể tính lại mã băm. Khối 9 sửa lời hứa sai: tài liệu và thông báo nay nói mã băm chỉ phát hiện tệp bị cắt cụt, ghi dở hoặc hỏng do vô ý. **Chưa làm HMAC** vì cần khóa bí mật (ai giữ, cất ở đâu, mất khóa thì sao) và đổi định dạng tệp. Giảm thiểu đã làm: xem trước liệt kê tài khoản trong tệp (F-03), khôi phục đòi ít nhất một Quản trị đang hoạt động (F-04), và khôi phục từ chối tệp đã đổi sau khi xem trước (O-3). Hộp thoại nhắc "chỉ khôi phục tệp do chính bạn sao lưu hoặc từ nguồn tin cậy".

### 10.2 Cảnh báo sao lưu tự động (F-01) — ngưỡng và phạm vi chờ PO
- Cảnh báo (chữ đỏ ở thanh trạng thái, hộp thoại một lần mỗi phiên) chỉ hiện cho người có quyền sao lưu / khôi phục (Quản trị) và chỉ khi lịch là `daily`.
- **Ngưỡng "quá cũ" là MỘT ngày** (hằng số `STALE_AFTER`), giả định của khối 9, chưa chốt. Chưa kiểm tra lần nào (vừa mở ứng dụng) thì chưa cảnh báo để tránh báo oan.
- Chưa có nhật ký ra tệp: lỗi chi tiết chỉ nằm ở `lastError` trong bộ nhớ và nhật ký chuẩn của JVM; thông báo cho người dùng cố ý không có chi tiết kỹ thuật. PO có muốn ghi tệp nhật ký không?
- Mặc định vẫn là `daily` và **không tự xóa bản cũ** (thư mục sao lưu sẽ đầy dần). PO quyết định giữ bao nhiêu bản.

### 10.3 Giới hạn đã biết của sao lưu, khôi phục (O-1, O-2, O-4) — không sửa ở khối 9
| Mã | Giới hạn | Gợi ý nếu PO muốn xử lý |
|---|---|---|
| O-1 | Tệp sao lưu lớn hơn 256 MB bị từ chối khi khôi phục (chống đọc tệp quá lớn vào bộ nhớ) | Tăng ngưỡng hoặc đọc dạng luồng; với 500 hộ tệp chỉ vài MB nên chưa chạm |
| O-2 | Khi khôi phục chỉ so TÊN cột của từng bảng, không so kiểu dữ liệu | So cả kiểu; chỉ cần khi cấu trúc bảng đổi giữa các phiên bản |
| O-4 | Sau khôi phục, phiên đăng nhập đang mở trên MÁY KHÁC vẫn còn (mỗi máy giữ phiên trong bộ nhớ). Máy vừa khôi phục thì đăng nhập lại | Cùng nhóm với mục 9.7 (thu hồi phiên cần kiểm CSDL mỗi lần gọi) |

### 10.4 Chưa sửa: màn Tìm kiếm hộ đòi `FEE_VIEW` (O-5), ô tìm cũ (O-05)
- **O-5:** `HouseholdSearchService` đòi thêm `FEE_VIEW` (cột tổng nợ) nên một vai trò có `HOUSEHOLD_VIEW` mà không có `FEE_VIEW` không dùng được cả màn tìm hộ. Sửa phải đổi phân quyền (có thể tạm ẩn cột nợ cho vai trò đó), không nhỏ nên khối 9 không làm. Với hai vai trò hiện có (Quản trị, Thủ quỹ đều có cả hai quyền) không ai gặp. PO quyết định nếu sau này thêm vai trò mới.
- **O-05** (mục 9.6): hai ô tìm cũ so khớp khác ô tìm mới. Khối 9 KHÔNG sửa theo chỉ đạo; vẫn chờ PO.

### 10.5 Điều khối 9 đã làm mà PO nên biết
- Tệp sao lưu tạo ra chỉ chủ sở hữu đọc được (F-02, Windows bằng ACL), hai lượt sao lưu cùng giây không ghi đè nhau (hậu tố `_2`, `_3`; F-05).
- Xem trước khôi phục nay liệt kê TÊN ĐĂNG NHẬP, VAI TRÒ, TRẠNG THÁI của tài khoản trong tệp, tối đa 15 tài khoản trên một hộp thoại (không hiện mã băm mật khẩu).
- `--demo-large` chạy lần hai chỉ hiện thông báo rồi tiếp tục (F-06). Màn Thống kê lấy số liệu một lần nên bảng và dòng tổng luôn khớp (O-7).
- Giao diện Swing của các thay đổi này (thanh trạng thái, hộp thoại) chưa được mở bằng mắt trong khối 9; phần logic có test.
<!-- <<< [S3-T41] kết thúc -->
