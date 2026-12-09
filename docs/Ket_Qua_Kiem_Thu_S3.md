# Bản ghi kết quả kiểm thử tự động – Sprint 3 – BẢN NHÁP

> **Bản nháp ghi kết quả chạy tự động, chờ người thật xác nhận.** Không có kết quả nghiệm thu, không có số liệu đo bằng tay trong file này. Các khối việc Sprint 3 **nối thêm phần của mình vào cuối file**.
> Số đếm được đọc từ `Backend/target/surefire-reports` sau lệnh `./mvnw -o -B test` (trong `sprint3_code`); các bảng do người viết mã tổng hợp tay từ kết quả đó.

<!-- >>> [S3-T04] bắt đầu: bản ghi kiểm thử của khối 1 (US-27 tìm hộ gia đình) -->
## Khối 1 – Tìm hộ gia đình (S3-T01 đến S3-T04)

| Mục | Giá trị |
|---|---|
| Môi trường | **H2 chế độ MySQL (bộ nhớ), KHÔNG phải MySQL thật**; câu SQL tổng hợp nợ của `HouseholdSearchDao` chưa kiểm chứng trên MySQL 8 |
| Tổng số test sau khi thêm khối 1 | **260** (248 của Sprint 1 + Sprint 2, cộng 12 của khối 1), 0 lỗi, 0 thất bại, 0 bỏ qua; `BUILD SUCCESS` |
| Phạm vi | Tầng service / DAO trên bộ dữ liệu trình diễn (`90_` + `91_`), thủ quỹ đã đăng nhập (`PaymentTestData.demo()`). Giao diện Swing `HouseholdSearchPanel` chỉ biên dịch, **chưa chạy thử bằng tay**. Không thay thế nghiệm thu PO |

| Task | Lớp test | Số test | AC được phủ |
|---|---|:-:|---|
| S3-T04 (kiểm thử logic của T01, T02, T03) | `HouseholdSearchTest` | 12 | AC-US27-01 (4), AC-US27-02 (2), AC-US27-03 (1), AC-US27-04 (3), quyền (1), chuẩn hóa chữ tìm kiếm (1) |

Chi tiết từng test:

| AC | Test | Kiểm tra |
|---|---|---|
| AC-US27-01 | `ac_us27_01_search_by_apartment_shows_total_outstanding` | Tìm theo số căn hộ trả đúng hộ và tổng còn nợ trên dữ liệu trình diễn: A-101 = 0 đ (đã đóng đủ), A-102 = 225.000 đ, B-201 = 150.000 đ, B-202 = 293.750 đ, C-301 = 550.000 đ; hiển thị bằng `Money.format` |
| AC-US27-01 | `ac_us27_01_apartment_match_ignores_case_dash_and_accepts_partial` | Không phân biệt hoa thường, bỏ gạch ("a101"), khớp một phần ("B-2", "a-10") theo thứ tự căn hộ |
| AC-US27-01 | `ac_us27_01_outstanding_counts_only_mandatory_and_ignores_cancelled_payments` | Khoản tự nguyện không phải nợ; cộng thêm khoản bắt buộc thứ hai; hủy một thanh toán làm nợ tăng lại |
| AC-US27-01 | `ac_us27_01_outstanding_equals_payment_service_for_every_household` | Tổng nợ từng hộ trùng `PaymentService.totalOutstanding` (cùng một quy tắc nợ) |
| AC-US27-02 | `ac_us27_02_search_by_owner_name_lists_every_match` | Tên đầy đủ hoặc một phần liệt kê MỌI hộ phù hợp ("Văn" 3 hộ, "Thị" 2 hộ) |
| AC-US27-02 | `ac_us27_02_name_match_ignores_case_and_diacritics` | Không phân biệt hoa thường và dấu, kể cả "Đặng Văn Đức", khoảng trắng thừa |
| AC-US27-03 | `ac_us27_03_no_result_has_not_found_message` | Không kết quả: danh sách rỗng và thông báo "Không tìm thấy hộ gia đình nào..." nêu từ khóa; `%`, `_` không khớp mọi thứ |
| AC-US27-04 | `ac_us27_04_listing_without_keyword_is_in_apartment_order` | Từ khóa rỗng / khoảng trắng / null = tất cả hộ theo thứ tự căn hộ |
| AC-US27-04 | `ac_us27_04_apartment_order_is_natural` | "2A" trước "10A", "A-9" trước "A-10"; hàm so sánh tự nhiên |
| AC-US27-04 | `ac_us27_04_empty_system_and_every_row_has_outstanding` | Chưa có hộ: rỗng, không lỗi; mọi dòng đều có tổng nợ không âm |
| Quyền | `search_requires_login_and_household_view` | Chưa đăng nhập bị từ chối; Thủ quỹ và Quản trị được dùng |
| (T02) | `search_text_folding` | `SearchText.fold` / `compact` |

Giới hạn của biên bản:
- Test chạy trên H2; chưa có lần chạy nào trên MySQL 8 (đặc biệt câu SQL tổng hợp nợ và việc đọc `SUM` kiểu `DECIMAL`).
- **Chưa kiểm thử "một truy vấn tổng hợp, không N+1" bằng việc đếm câu lệnh SQL**; đây là đặc tính của thiết kế (`HouseholdSearchDao.totalOutstandingByHousehold` chạy đúng một lần cho mỗi lần tải danh sách), được đọc từ mã chứ không do test khẳng định.
- Chưa kiểm thử quyền cho vai trò "có `HOUSEHOLD_VIEW` mà thiếu `FEE_VIEW`" vì hiện không có vai trò như vậy (xem `Ma_Tran_Vai_Tro_S3.md`).
- Chưa đo thời gian trên dữ liệu lớn (thuộc S3-T31); chưa mở giao diện bấm thử (không có người thật trong lần làm này).

Kiểm tra vùng đánh dấu (`node tools/check_regions_s3.js` trong `sprint3_code`, sau khối 1): **0 vi phạm khớp cặp / lồng vùng**; các task chưa có vùng là task của khối sau (chưa làm), không phải lỗi.
<!-- <<< [S3-T04] kết thúc -->

<!-- >>> [S3-T08] bắt đầu: bản ghi kiểm thử của khối 2 (US-29 xem khoản thu và lịch sử thanh toán của một hộ) -->
## Khối 2 – Khoản thu và lịch sử thanh toán của một hộ (S3-T05 đến S3-T08)

| Mục | Giá trị |
|---|---|
| Môi trường | **H2 chế độ MySQL (bộ nhớ), KHÔNG phải MySQL thật**; khối này không thêm câu SQL mới (dùng lại truy vấn của Sprint 2) |
| Tổng số test sau khi thêm khối 2 | **271** (260 sau khối 1, cộng 11 của khối 2), 0 lỗi, 0 thất bại, 0 bỏ qua; `BUILD SUCCESS` (lệnh `./mvnw -o -B test` trong `sprint3_code`) |
| Phạm vi | Tầng service trên bộ dữ liệu trình diễn (`90_` + `91_`), thủ quỹ đã đăng nhập (`PaymentTestData`). Ba màn hình Swing của T06, T07 **chỉ biên dịch, chưa chạy thử bằng tay**. Không thay thế nghiệm thu PO |

| Task | Lớp test | Số test | AC được phủ |
|---|---|:-:|---|
| S3-T08 (kiểm thử logic của T05; hiển thị T06, T07 chưa test tự động) | `HouseholdFeeOverviewTest` | 11 | AC-US29-01 (4), AC-US29-02 (3), AC-US29-03 (3), quyền và lỗi (1) |

Chi tiết từng test:

| AC | Test | Kiểm tra |
|---|---|---|
| AC-US29-01 | `ac_us29_01_each_fee_shows_due_paid_remaining_and_status` | Phí dịch vụ 11/2026 của 5 hộ: A-101 362.500 / 362.500 / 0 Đã đóng; A-102 325.000 / 100.000 / 225.000 Đóng một phần; B-201 450.000 / 300.000 / 150.000 (2 thanh toán); B-202 và C-301 Chưa đóng; tiền qua `Money.format` |
| AC-US29-01 | `ac_us29_01_each_fee_period_is_a_line_with_totals_and_voluntary_line` | Mỗi khoản thu và kỳ một dòng (Phí dịch vụ, Phí quản lý đóng một phần 630.000 / 100.000 / 530.000, Quỹ từ thiện); tổng chỉ cộng khoản bắt buộc; dòng tự nguyện không có phải đóng / còn lại, nhãn "Tự nguyện (không bắt buộc)"; đóng góp tự nguyện không trừ vào nợ |
| AC-US29-01 | `ac_us29_01_overview_matches_outstanding_of_payment_service_and_search` | Tổng còn lại của tổng quan = `PaymentService.totalOutstanding` = cột "Tổng còn nợ" của Tìm kiếm cho cả 5 hộ; phải đóng trừ đã nộp = còn lại |
| AC-US29-01 | `ac_us29_01_household_without_receivables_and_without_fees` | Hộ mới chưa có khoản phải thu chỉ có dòng tự nguyện, tổng 0; hệ thống chưa có khoản thu: danh sách rỗng và thông báo "Hộ A-1 chưa có khoản thu nào." |
| AC-US29-02 | `ac_us29_02_history_shows_date_amount_and_collector_newest_first` | B-201: ngày 02/11 rồi 01/11/2026, số tiền 100.000 / 200.000, người thu `demo`; thanh toán mới ghi có người thu là tài khoản thủ quỹ, ngày, hình thức, khoản thu, kỳ |
| AC-US29-02 | `ac_us29_02_history_is_only_of_that_household_and_empty_when_none` | Chỉ thanh toán của hộ đó (A-101: phí dịch vụ và đóng góp tự nguyện); hộ chưa có thanh toán: rỗng và thông báo |
| AC-US29-02 | `ac_us29_02_edited_payment_shows_edit_count` | Thanh toán đã sửa ghi "Đã sửa 1 lần"; số đã nộp theo số tiền sau khi sửa |
| AC-US29-03 | `ac_us29_03_cancelled_payment_is_not_counted_as_paid_in_overview` | Hủy thanh toán đủ của A-101: Đã đóng quay về Chưa đóng, đã nộp 0, còn lại 362.500, ghi chú "1 thanh toán đã hủy (362.500 đ), không tính là đã đóng"; hộ khác không đổi |
| AC-US29-03 | `ac_us29_03_cancelled_payment_is_marked_in_history_and_excluded_from_paid` | Hủy một trong hai thanh toán của B-201: vẫn Đóng một phần, đã nộp 200.000; thanh toán đã hủy vẫn có trong lịch sử, "Đã hủy", ghi chú nêu lý do và người hủy |
| AC-US29-03 | `ac_us29_03_cancelled_voluntary_contribution_is_not_counted` | Đóng góp tự nguyện đã hủy không vào tổng; khi đợt đã ngừng áp dụng dòng vẫn còn kèm ghi chú |
| Quyền | `access_requires_login_and_existing_household` | Chưa đăng nhập bị từ chối; hộ không tồn tại: "Không tìm thấy hộ gia đình."; Quản trị cũng xem được |

Giới hạn của biên bản:
- Test chạy trên H2; chưa có lần chạy nào trên MySQL 8 (khối này không thêm SQL mới).
- **Ba màn hình Swing (T06, T07) không có test tự động và chưa được mở bấm thử**: cột, nhãn, màu trạng thái, thông báo và việc mở từ nút "Khoản thu và thanh toán" cần người thật kiểm tra (đối chiếu AC-US29-01..03 trên giao diện).
- Chưa kiểm thử vai trò "có `HOUSEHOLD_VIEW` mà thiếu `FEE_VIEW`" (hiện không có vai trò như vậy).
- Dữ liệu lớn / hiệu năng thuộc S3-T31.

Kiểm tra vùng đánh dấu (`node tools/check_regions_s3.js`, sau khối 2): **0 vi phạm khớp cặp / lồng vùng**; các task chưa có vùng (T09 trở đi) là việc của khối sau.
<!-- <<< [S3-T08] kết thúc -->

<!-- >>> [S3-T11] bắt đầu: bản ghi kiểm thử của khối 3a (US-31 danh sách hộ chưa đóng) -->
## Khối 3a – Hộ chưa đóng (S3-T09 đến S3-T11)

| Mục | Giá trị |
|---|---|
| Môi trường | **H2 chế độ MySQL (bộ nhớ), KHÔNG phải MySQL thật**; khối này không thêm câu SQL mới (gọi lại `PaymentService.outstandingDues`) |
| Phạm vi | Tầng service trên bộ dữ liệu trình diễn (`90_` + `91_`), thủ quỹ đã đăng nhập (`PaymentTestData`). Màn hình Swing `UnpaidHouseholdPanel` (T10) **chỉ biên dịch, chưa chạy thử bằng tay**. Không thay thế nghiệm thu PO |
| Số test của khối | **8** (`UnpaidHouseholdTest`); tổng số test của toàn bộ cây sau cả khối 3 xem cuối phần khối 3b |

| Task | Lớp test | Số test | AC được phủ |
|---|---|:-:|---|
| S3-T11 (kiểm thử logic của T09; hiển thị T10 chưa test tự động) | `UnpaidHouseholdTest` | 8 | AC-US31-01 (3), AC-US31-02 (2), AC-US31-03 (1), khoản bắt buộc chưa sinh khoản phải thu (1), quyền và lỗi (1) |

Chi tiết từng test:

| AC | Test | Kiểm tra |
|---|---|---|
| AC-US31-01 | `ac_us31_01_lists_every_household_with_remaining_amount` | Phí dịch vụ 11/2026: liệt kê A-102 225.000 đ (Đóng một phần), B-201 150.000 đ (Đóng một phần, hai thanh toán), B-202 293.750 đ và C-301 550.000 đ (Chưa đóng) theo thứ tự căn hộ, A-101 (đã đóng đủ) vắng mặt; mỗi dòng có phải đóng, đã nộp, còn lại; tổng còn lại 1.218.750 đ; tiền qua `Money.format` |
| AC-US31-01 | `ac_us31_01_matches_payment_service_outstanding_dues` | Danh sách và tổng trùng `PaymentService.outstandingDues`; Phí quản lý 11/2026 (đã sinh, chưa ai đóng) liệt kê đủ 5 hộ, tổng 2.773.750 đ; với từng hộ, hai khoản cộng lại bằng `PaymentService.totalOutstanding` |
| AC-US31-01 | `ac_us31_01_filters_by_fee_and_period` | Khoản thu cùng tên kỳ 12/2026 (tạo mới, sinh khoản phải thu, A-101 đóng đủ): danh sách kỳ 12/2026 gồm 4 hộ, tổng 2.266.250 đ, thanh toán kỳ 11/2026 không lẫn vào; danh sách kỳ 11/2026 không đổi |
| AC-US31-02 | `ac_us31_02_fully_paid_household_is_not_listed` | A-101 (đóng đủ) không có mặt; A-102 đóng nốt 225.000 đ thì rời danh sách; cả 5 hộ đóng đủ thì danh sách rỗng, tổng 0 đ, có thông báo "đã đóng đủ" |
| AC-US31-02 | `ac_us31_02_cancelled_does_not_count_and_edited_uses_current_amount` | Hủy thanh toán đủ của A-101: hộ xuất hiện lại 362.500 đ, trạng thái Chưa đóng; sửa thanh toán của B-201 từ 100.000 lên 120.000 đ: đã nộp 320.000 đ, còn lại 130.000 đ |
| AC-US31-03 | `ac_us31_03_voluntary_fee_lists_no_household` | Quỹ từ thiện Đợt Tết 2027 (A-101 và B-202 đã đóng góp, ba hộ chưa): danh sách rỗng, tổng 0 đ, thông báo nêu khoản tự nguyện |
| (T09) | `mandatory_fee_without_receivables_has_message` | Phí quản lý 11/2026 chưa sinh khoản phải thu: danh sách rỗng, thông báo hướng dẫn sinh khoản phải thu, không báo lỗi |
| Quyền | `access_requires_login_and_existing_fee` | Chưa đăng nhập bị từ chối; khoản thu không tồn tại: "Không tìm thấy khoản thu."; Quản trị cũng xem được |

Giới hạn của biên bản:
- Test chạy trên H2; chưa có lần chạy nào trên MySQL 8 (khối này không thêm SQL mới).
- **Màn hình Swing (T10) không có test tự động và chưa được mở bấm thử**: hai ô lọc khoản thu / kỳ, cột, màu trạng thái, thông báo cần người thật kiểm tra (đối chiếu AC-US31-01..03 trên giao diện).
- Chưa kiểm thử vai trò "có `HOUSEHOLD_VIEW` mà thiếu `FEE_VIEW`" (hiện không có vai trò như vậy).
<!-- <<< [S3-T11] kết thúc -->

<!-- >>> [S3-T14] bắt đầu: biên bản nháp đối chiếu thống kê thu phí với danh sách thanh toán (khối 3b) -->
## Khối 3b – Đối chiếu thống kê với danh sách thanh toán (S3-T14) – BẢN NHÁP

> Số liệu dưới đây do `FeeStatisticsReconciliationTest` ghi ra `Backend/target/doi_chieu_thong_ke_s3_demo.txt` và `doi_chieu_thong_ke_s3_them.txt` trong lần chạy `./mvnw -o -B test` (cả hai test xanh, tức mọi dòng đều khớp).
> **Chạy tự động trên H2, chưa có người thật đối chiếu bằng màn hình hay bằng sổ thu thật; chờ người xác nhận.**

Cách đối chiếu: với từng khoản thu và từng tháng, "tính tay" là tổng các thanh toán còn hiệu lực (`PaymentService.history(null, null)`, bỏ bản ghi `CANCELLED`) cộng lại trong test (khoản phải thu lấy từ `ReceivableService.listByFee`),
KHÔNG dùng truy vấn số dư của thống kê, rồi so với `FeeStatisticsService`. Theo tháng: tính tay nhóm theo KỲ GHI TRÊN CHÍNH THANH TOÁN (không đi qua khoản thu). Còn so thêm tổng còn lại, số khoản đã đóng / đóng một phần / chưa đóng của từng khoản thu.

**Lần 1 – dữ liệu trình diễn gốc** (6 thanh toán, 6 còn hiệu lực, 0 đã hủy)

| Khoản thu | Kỳ | Phải thu | Đã thu (thống kê) | Đã thu (tính tay) | Còn lại (thống kê) | Còn lại (tính tay) | Kết quả |
|---|---|--:|--:|--:|--:|--:|---|
| Quỹ từ thiện (tự nguyện) | Đợt Tết 2027 | 0 đ | 250.000 đ | 250.000 đ | 0 đ | 0 đ | khớp |
| Phí dịch vụ | 11/2026 | 1.981.250 đ | 762.500 đ | 762.500 đ | 1.218.750 đ | 1.218.750 đ | khớp |
| Phí quản lý | 11/2026 | 0 đ | 0 đ | 0 đ | 0 đ | 0 đ | khớp (chưa sinh khoản phải thu) |
| Phí gửi xe | 11/2026 | 0 đ | 0 đ | 0 đ | 0 đ | 0 đ | khớp |
| Phí quản lý | 10/2026 (đã ngừng áp dụng) | 0 đ | 0 đ | 0 đ | 0 đ | 0 đ | khớp |

| Tháng | Số khoản thu | Đã thu (thống kê) | Đã thu (tính tay) | Kết quả |
|---|--:|--:|--:|---|
| 11/2026 | 3 | 762.500 đ | 762.500 đ | khớp |
| 10/2026 | 1 | 0 đ | 0 đ | khớp |
| Kỳ khác (không theo tháng) | 1 | 250.000 đ | 250.000 đ | khớp |
| **Tổng cộng** | | **1.012.500 đ** | **1.012.500 đ** | khớp |

**Lần 2 – sau khi thêm khoản thu Phí dịch vụ 12/2026 (sinh khoản phải thu), 5 thanh toán mới, 1 lần sửa số tiền, 2 lần hủy** (11 bản ghi, 9 còn hiệu lực, 2 đã hủy)

| Khoản thu | Kỳ | Phải thu | Đã thu (thống kê) | Đã thu (tính tay) | Còn lại (thống kê) | Còn lại (tính tay) | Kết quả |
|---|---|--:|--:|--:|--:|--:|---|
| Quỹ từ thiện (tự nguyện) | Đợt Tết 2027 | 0 đ | 275.000 đ | 275.000 đ | 0 đ | 0 đ | khớp |
| Phí dịch vụ | 11/2026 | 1.981.250 đ | 970.000 đ | 970.000 đ | 1.011.250 đ | 1.011.250 đ | khớp |
| Phí dịch vụ | 12/2026 | 2.773.750 đ | 707.500 đ | 707.500 đ | 2.066.250 đ | 2.066.250 đ | khớp |
| Phí quản lý | 11/2026 | 2.773.750 đ | 300.000 đ | 300.000 đ | 2.473.750 đ | 2.473.750 đ | khớp |
| Phí gửi xe | 11/2026 | 0 đ | 0 đ | 0 đ | 0 đ | 0 đ | khớp |
| Phí quản lý | 10/2026 | 0 đ | 0 đ | 0 đ | 0 đ | 0 đ | khớp |

| Tháng | Số khoản thu | Đã thu (thống kê) | Đã thu (tính tay) | Kết quả |
|---|--:|--:|--:|---|
| 12/2026 | 1 | 707.500 đ | 707.500 đ | khớp |
| 11/2026 | 3 | 1.270.000 đ | 1.270.000 đ | khớp |
| 10/2026 | 1 | 0 đ | 0 đ | khớp |
| Kỳ khác (không theo tháng) | 1 | 275.000 đ | 275.000 đ | khớp |
| **Tổng cộng** | | **2.252.500 đ** | **2.252.500 đ** | khớp |

Kết luận của lần chạy: **không có dòng nào lệch** ở cả 2 lần (lần 1: 5 khoản thu + 3 tháng + 1 tổng = 9 so sánh; lần 2: 6 + 4 + 1 = 11 so sánh; theo khoản thu so cả số còn lại và số đếm). Thanh toán đã hủy (2 bản ghi) không có trong số đã thu; thanh toán đã sửa (100.000 → 120.000 đ của B-201) được tính 120.000 đ.
Giới hạn: đối chiếu chỉ trên bộ dữ liệu trình diễn rất nhỏ (5 hộ) trên H2; chưa đối chiếu trên bộ dữ liệu lớn (S3-T29) và chưa trên MySQL 8; "tính tay" là tính bằng mã trong test, chưa phải một người thật cộng sổ thu.
<!-- <<< [S3-T14] kết thúc -->

<!-- >>> [S3-T15] bắt đầu: bản ghi kiểm thử của khối 3b (US-32 thống kê thu phí) -->
## Khối 3b – Thống kê thu phí (S3-T12 đến S3-T15)

| Mục | Giá trị |
|---|---|
| Môi trường | **H2 chế độ MySQL (bộ nhớ), KHÔNG phải MySQL thật**; khối này không thêm câu SQL mới (dùng lại `PaymentDao.mandatoryBalances` và `voluntaryContributions`) |
| Tổng số test sau khi thêm khối 3 (3a + 3b) | **289** (271 sau khối 2, cộng 8 của `UnpaidHouseholdTest`, 2 của `FeeStatisticsReconciliationTest`, 8 của `FeeStatisticsTest`), 0 lỗi, 0 thất bại, 0 bỏ qua; `BUILD SUCCESS` (lệnh `./mvnw -o -B test` trong `sprint3_code`) |
| Phạm vi | Tầng service trên bộ dữ liệu trình diễn (`90_` + `91_`), thủ quỹ đã đăng nhập. Màn hình Swing `FeeStatisticsPanel` (T13) **chỉ biên dịch, chưa chạy thử bằng tay**. Không thay thế nghiệm thu PO |

| Task | Lớp test | Số test | AC được phủ |
|---|---|:-:|---|
| S3-T14 | `FeeStatisticsReconciliationTest` | 2 | AC-US32-02 (đối chiếu với danh sách thanh toán, xem biên bản ở trên) |
| S3-T15 (kiểm thử logic của T12; hiển thị T13 chưa test tự động) | `FeeStatisticsTest` | 8 | AC-US32-01 (3), AC-US32-02 (1), AC-US32-03 (2), quyền (1), đọc tháng từ kỳ (1) |
| S3-T12 (sửa test cũ) | `PermissionTest` | 7 (không đổi số) | Tập quyền mong đợi của Thủ quỹ thêm `REPORT_VIEW` (vùng `[S3-T12]` trong test) |

Chi tiết từng test của `FeeStatisticsTest`:

| AC | Test | Kiểm tra |
|---|---|---|
| AC-US32-01 | `ac_us32_01_fee_shows_due_collected_remaining_and_household_counts` | Phí dịch vụ 11/2026: phải thu 1.981.250 đ, đã thu 762.500 đ, còn lại 1.218.750 đ; 5 khoản phải thu: 1 Đã đóng, 2 Đóng một phần, 2 Chưa đóng; còn lại = tổng danh sách hộ chưa đóng (US-31) và 4 hộ còn nợ; `forFee` cùng số với `byFee` |
| AC-US32-01 | `ac_us32_01_voluntary_fee_has_only_collected_and_totals_include_it` | Quỹ từ thiện: đã thu 250.000 đ, 2 lượt đóng góp, không phải thu / còn lại / hộ chưa đóng; tổng cộng: phải thu 1.981.250 đ, đã thu 1.012.500 đ (gồm 250.000 đ tự nguyện), còn lại 1.218.750 đ |
| AC-US32-01 | `ac_us32_01_by_month_groups_fees_of_the_same_month` | Theo tháng: thứ tự 12/2026, 11/2026, 10/2026, "Kỳ khác"; tháng 11/2026 cộng 3 khoản thu (phải thu 4.755.000 đ, đã thu 762.500 đ, còn lại 3.992.500 đ, 10 khoản phải thu); tháng 12/2026 phải thu 2.773.750 đ, đã thu 507.500 đ, còn lại 2.266.250 đ; "Kỳ khác" gồm Quỹ từ thiện 250.000 đ |
| AC-US32-02 | `ac_us32_02_collected_excludes_cancelled_and_uses_edited_amount` | Hủy thanh toán đủ của A-101: đã thu còn 400.000 đ, 3 chưa đóng; sửa 100.000 → 120.000 đ: đã thu 420.000 đ; hủy đóng góp tự nguyện 200.000 đ: còn 50.000 đ, 1 lượt; tổng cộng 470.000 đ = tổng thanh toán còn hiệu lực trong `PaymentService.history` |
| AC-US32-03 | `ac_us32_03_period_without_data_shows_zero_values` | Phí quản lý 11/2026 (chưa sinh khoản phải thu), Phí quản lý 10/2026 (ngừng áp dụng), Phí gửi xe 11/2026: mọi giá trị 0 (`CollectionFigures.ZERO`); tháng 05/2027 chưa có khoản thu: số liệu 0, không lỗi, hiển thị "0 đ" |
| AC-US32-03 | `ac_us32_03_empty_system_shows_zero` | Hệ thống chưa có khoản thu: danh sách rỗng, tổng 0, không lỗi |
| Quyền | `access_requires_login_and_report_view` | Chưa đăng nhập bị từ chối (4 hàm); ma trận: Quản trị và Thủ quỹ có `REPORT_VIEW`; khoản thu không tồn tại: "Không tìm thấy khoản thu."; Quản trị cũng xem được |
| (T12) | `month_of_period` | "11/2026", "1/2026", " 01 / 2026 " là tháng; "13/2026", "0/2026", "Quý 4/2026", "Đợt Tết 2027", null không phải tháng |

Giới hạn của biên bản:
- Test chạy trên H2; chưa có lần chạy nào trên MySQL 8 (khối này không thêm SQL mới).
- **Màn hình Swing (T13) không có test tự động và chưa được mở bấm thử**: hai thẻ, tiêu đề cột, dòng tổng, hiển thị "-" cho khoản tự nguyện cần người thật kiểm tra (đối chiếu AC-US32-01..03 trên giao diện).
- Chưa kiểm thử nhánh từ chối `AccessDeniedException` của `REPORT_VIEW` (không có vai trò nào thiếu quyền này); việc duyệt quyền toàn diện là S3-T38.
- Hiệu năng trên dữ liệu lớn thuộc S3-T31.

Kiểm tra vùng đánh dấu (`node tools/check_regions_s3.js`, sau khối 3): **0 vi phạm khớp cặp / lồng vùng**; các task chưa có vùng (T16 trở đi) là việc của khối sau.
<!-- <<< [S3-T15] kết thúc -->

<!-- >>> [S3-T18][S3-T21] bắt đầu: bản ghi kiểm thử của khối 4 (US-33 đợt đóng góp tự nguyện, US-28 tìm nhân khẩu) -->
## Khối 4 – Đợt đóng góp tự nguyện và tìm nhân khẩu (S3-T16 đến S3-T21)

> BẢN NHÁP ghi kết quả chạy tự động, **chờ người thật xác nhận**. Không thay thế nghiệm thu của PO.

| Mục | Giá trị |
|---|---|
| Môi trường | **H2 chế độ MySQL (bộ nhớ), KHÔNG phải MySQL thật**; khối này không thêm câu SQL mới (dùng lại `PaymentDao.voluntaryContributions`, `PaymentDao.list` và các truy vấn nhân khẩu / hộ / biến động của Sprint 1) |
| Tổng số test sau khi thêm khối 4 | **307** (289 sau khối 3, cộng 9 của `ContributionStatisticsTest` và 9 của `ResidentSearchTest`), 0 lỗi, 0 thất bại, 0 bỏ qua; `BUILD SUCCESS` (lệnh `./mvnw -o -B test` trong `sprint3_code`) |
| Phạm vi | Tầng service trên bộ dữ liệu trình diễn (`90_` + `91_`: 5 hộ, 10 nhân khẩu, "Quỹ từ thiện - Đợt Tết 2027": A-101 đóng góp 200.000 đ, B-202 đóng góp 50.000 đ), thủ quỹ đã đăng nhập; test tìm nhân khẩu có thêm 3 nhân khẩu ở 3 hộ do Quản trị thêm. Hai màn hình Swing (`ContributionStatisticsPanel` T17, `ResidentSearchPanel` T20) **chỉ biên dịch, chưa chạy thử bằng tay** |

| Task | Lớp test | Số test | AC được phủ |
|---|---|:-:|---|
| S3-T18 (kiểm thử logic của T16; hiển thị T17 chưa test tự động) | `ContributionStatisticsTest` | 9 | AC-US33-01 (4), AC-US33-02 (2), danh sách đợt (2), quyền và lỗi (1) |
| S3-T21 (kiểm thử logic của T19; hiển thị T20 chưa test tự động) | `ResidentSearchTest` | 9 | AC-US28-01 (5), AC-US28-02 (2), từ khóa rỗng và số giấy tờ (1), quyền (1) |

Chi tiết `ContributionStatisticsTest`:

| AC | Test | Kiểm tra |
|---|---|---|
| AC-US33-01 | `ac_us33_01_shows_total_and_contributing_households` | Quỹ từ thiện: tổng 250.000 đ ("250.000 đ"), hai hộ A-101 (200.000 đ) và B-202 (50.000 đ) theo số căn hộ, kèm chủ hộ, số lần 1, ngày 02/11/2026; không có thông báo rỗng |
| AC-US33-01 | `ac_us33_01_household_with_several_contributions_has_one_summed_row` | A-101 đóng thêm 30.000 đ ngày 03/11/2026: vẫn hai hộ, A-101 một dòng 230.000 đ, 2 lần, ngày đầu 02/11 và gần nhất 03/11; tổng 280.000 đ |
| AC-US33-01 | `ac_us33_01_cancelled_not_counted_and_edited_uses_current_amount` | Hủy đóng góp của B-202: chỉ còn A-101, tổng 200.000 đ; sửa đóng góp A-101 thành 220.000 đ: tính 220.000 đ; hủy nốt: danh sách rỗng, tổng 0 đ, có thông báo |
| AC-US33-01 | `ac_us33_01_matches_payment_list_and_fee_statistics` | Tổng bằng tổng thanh toán còn hiệu lực trong `PaymentService.history`; số của từng hộ bằng `PaymentService.balanceOf`; tổng và số hộ bằng `FeeStatisticsService.forFee` (US-32) |
| AC-US33-02 | `ac_us33_02_household_without_contribution_is_absent_and_not_in_debt` | A-102, B-201, C-301 (chưa đóng góp) không có trong danh sách, không có thanh toán, không có trong `outstandingDues` của đợt; `outstandingDues` và hộ chưa đóng (US-31) của đợt đều rỗng; tổng nợ A-102 = 225.000 đ, C-301 = 550.000 đ (chỉ khoản bắt buộc) |
| AC-US33-02 | `ac_us33_02_period_without_contributions_is_empty_not_error` | Đợt tự nguyện mới chưa có đóng góp: danh sách rỗng, tổng 0 đ, thông báo "chưa có khoản đóng góp nào", không có hộ nào là nợ |
| (T16) | `periods_lists_only_voluntary_with_totals` | Chỉ đợt tự nguyện (2 đợt): Đợt Tết 250.000 đ / 2 hộ / 2 lần; đợt mới 0 đ; tổng các đợt bằng `FeeStatisticsService.total().voluntaryCollected()` |
| (T16) | `periods_empty_when_no_voluntary_fee` | Chưa có đợt tự nguyện: danh sách rỗng, không lỗi |
| Quyền | `access_requires_login_and_voluntary_fee` | Chưa đăng nhập bị từ chối (2 hàm); khoản thu không tồn tại: "Không tìm thấy khoản thu."; khoản bắt buộc bị từ chối kèm "khoản bắt buộc"; ma trận: Thủ quỹ có `REPORT_VIEW`; Quản trị cũng xem được |

Chi tiết `ResidentSearchTest`:

| AC | Test | Kiểm tra |
|---|---|---|
| AC-US28-01 | `ac_us28_01_partial_name_lists_every_match_with_household_apartment` | "Nguyễn" ở nhiều hộ: 4 người theo họ tên (Nguyễn Minh Mẫu, Nguyễn Thị Hoa, Nguyễn Văn An, Nguyễn Văn Mẫu) kèm số căn hộ A-101, B-202, C-301, A-101 và tên chủ hộ, `householdText` |
| AC-US28-01 | `ac_us28_01_household_of_each_result_is_the_real_household` | Mọi nhân khẩu (13): mã hộ, số căn hộ, chủ hộ của kết quả bằng dữ liệu thật (`ResidentService.get`, `HouseholdService.get`) |
| AC-US28-01 | `ac_us28_01_case_and_diacritic_insensitive` | "nguyen van", "NGUYỄN VĂN", "  nguyễn   VAN  " cùng kết quả; "dang" / "ĐẶNG" tìm được "Đặng Văn Bình"; "mau" ra 3 người hộ A-101 |
| AC-US28-01 | `ac_us28_01_resident_who_left_is_found_with_status` | "thử": Trần Thị Thử (Đang cư trú) và Trần Văn Thử (Đã rời đi, chuyển đi 01/09/2026) cùng hộ A-102 |
| AC-US28-01 | `ac_us28_01_basic_information_date_of_birth_and_apartment` | Ngày sinh "12/03/1980" ra đúng Nguyễn Văn Mẫu (giới tính, quan hệ, ngày sinh); "B-202" và "b202" ra hai người hộ B-202 |
| (T19) | `empty_query_lists_everyone_and_id_number_is_not_searchable` | Từ khóa rỗng / khoảng trắng / null: 10 nhân khẩu; tìm theo số giấy tờ "001080000001" không ra gì (cố ý); `idNumberText` kết thúc bằng "0001" với người có số và rỗng với người không có (đúng cả sau khi T26 che số) |
| AC-US28-02 | `ac_us28_02_no_match_gives_empty_list_and_message` | Không khớp: danh sách rỗng; thông báo "Không tìm thấy nhân khẩu nào" nêu từ khóa (đã bỏ khoảng trắng đầu cuối) |
| AC-US28-02 | `ac_us28_02_wildcards_are_plain_text` | "%", "_", "Nguyễn%" không khớp ai (ký tự đại diện là chữ thường) |
| Quyền | `access_requires_login_and_resident_view` | Chưa đăng nhập bị từ chối; ma trận: Thủ quỹ có `RESIDENT_VIEW`; thủ quỹ và Quản trị đều tìm được |

Giới hạn của biên bản:
- Test chạy trên H2; chưa có lần chạy nào trên MySQL 8 (khối này không thêm SQL mới).
- **Hai màn hình Swing không có test tự động và chưa được mở bấm thử**: chọn đợt, bảng hộ đóng góp, dòng tổng, ô tìm họ tên, thông báo không tìm thấy, cột "Số giấy tờ", nút "Chi tiết hộ" cần người thật kiểm tra (đối chiếu AC-US33-01..02 và AC-US28-01..02 trên giao diện).
- Chưa kiểm thử nhánh từ chối `AccessDeniedException` của `REPORT_VIEW` / `RESIDENT_VIEW` (không có vai trò nào thiếu các quyền này); việc duyệt quyền toàn diện là S3-T38.
- Số giấy tờ trong kết quả tìm nhân khẩu đang hiện nguyên văn (chờ S3-T26 / T27 che số và phân quyền); test che số thuộc S3-T28.
- Hiệu năng trên dữ liệu lớn (khoảng 500 hộ) thuộc S3-T31.

Kiểm tra vùng đánh dấu (`node tools/check_regions_s3.js`, sau khối 4): **0 vi phạm khớp cặp / lồng vùng**; các task chưa có vùng (T22 trở đi, trừ task của con người) là việc của khối sau.
<!-- <<< [S3-T18][S3-T21] kết thúc -->

<!-- >>> [S3-T25] bắt đầu: bản ghi kiểm thử của khối 5 (US-38 sao lưu và khôi phục dữ liệu) -->
## Khối 5 – Sao lưu và khôi phục dữ liệu (S3-T22 đến S3-T25)

> BẢN NHÁP ghi kết quả chạy tự động, **chờ người thật xác nhận**. Không thay thế nghiệm thu của PO.

| Mục | Giá trị |
|---|---|
| Môi trường | **H2 chế độ MySQL (bộ nhớ), KHÔNG phải MySQL thật**; thư mục sao lưu là thư mục tạm của JUnit (`@TempDir`). Chưa kiểm `REPEATABLE READ`, `AUTO_INCREMENT` và `getObject(LocalDate / LocalDateTime)` trên MySQL 8 |
| Tổng số test sau khi thêm khối 5 | **326** (307 sau khối 4, cộng 13 của `BackupRestoreTest` và 6 của `BackupSchedulerTest`), 0 lỗi, 0 thất bại, 0 bỏ qua; `BUILD SUCCESS` (lệnh `./mvnw -o test` trong `sprint3_code`) |
| Thời gian chạy | `BackupRestoreTest` 1,272 giây, `BackupSchedulerTest` 0,104 giây (đọc từ `Backend/target/surefire-reports`) |
| Phạm vi | Tầng service: bộ dữ liệu trình diễn (`90_` + `91_`) cộng thanh toán đã sửa, đã hủy, tài khoản bị vô hiệu hóa và các dòng dữ liệu đặc biệt, để **cả 11 bảng đều có dữ liệu** (test kiểm từng bảng `> 0` trước khi sao lưu). Giao diện Swing (`BackupActions`, hai mục menu) **không có test tự động và chưa được mở bấm thử** |

| Task | Lớp test | Số test | AC được phủ |
|---|---|:-:|---|
| S3-T25 (kiểm thử logic của T22, T23) | `BackupRestoreTest` | 13 | danh sách bảng (1), AC-US38-01 (3), AC-US38-02 (3 + bộ đếm id 1), AC-US38-03 (1), AC-US38-04 (1), tệp hỏng (1), khôi phục lỗi giữa chừng (1), thoát chuỗi (1) |
| S3-T25 (kiểm thử logic của T24) | `BackupSchedulerTest` | 6 | cấu hình (1), hàm đến hạn (1), tên tệp (1), một lượt kiểm tra (1), tác vụ hệ thống và quyền (1), khởi chạy / dừng (1) |

Chi tiết `BackupRestoreTest`:

| AC | Test | Kiểm tra |
|---|---|---|
| (T22) | `backup_table_list_equals_real_tables` | `BackupService.TABLES` (11 bảng) bằng đúng tập bảng thật của CSDL (đọc `DatabaseMetaData`), và bảng con luôn đứng sau bảng cha (tài khoản, hộ, nhân khẩu, khoản thu, khoản phải thu, thanh toán) |
| AC-US38-01 | `ac_us38_01_one_action_creates_one_timestamped_file` | MỘT lần gọi `backup` vào thư mục chưa có tạo đúng MỘT tệp `bluemoon_backup_20261103_100000.bmbak` (không tệp tạm), đủ 11 bảng, số bản ghi từng bảng bằng số đếm thật, tổng đã thu trong tệp bằng `FeeStatisticsService.total().totalCollected()`, đầu tệp là dấu hiệu + thời điểm, cuối tệp có dòng mã băm; `describe()` có nhãn tiếng Việt và `Money.format` |
| AC-US38-01 | `ac_us38_01_two_backups_never_overwrite` | Hai lần sao lưu cùng giây: `..._100000.bmbak` và `..._100000_2.bmbak`, tệp đầu còn nguyên; 5 phút sau: `..._100500.bmbak` |
| AC-US38-01 | `ac_us38_01_unwritable_directory_is_reported` | Thư mục không tạo được (trên đường có một tệp): `ValidationException` "Không ghi được tệp sao lưu"; thư mục null cũng bị từ chối |
| AC-US38-02 | `ac_us38_02_restore_into_empty_database_matches_everything` | `TestApp` mới, **xóa trống cả 11 bảng** (kiểm từng bảng bằng 0), khôi phục: số bản ghi từng bảng bằng nguồn và bằng tóm tắt; tổng đã thu bằng nguồn (qua SQL và qua thống kê thu phí sau khi đăng nhập lại); **nội dung từng dòng của từng bảng giống hệt** (sao lưu lần hai của CSDL đích bằng tệp gốc, bỏ dòng thời điểm và mã băm); phiên kết thúc, sao lưu bị từ chối khi chưa đăng nhập lại, đăng nhập lại bằng tài khoản và mật khẩu trong tệp; danh sách tài khoản và trạng thái bằng nguồn |
| AC-US38-02 | `ac_us38_02_special_values_survive_round_trip` | Dấu nháy kép và đơn, chấm phẩy, câu lệnh SQL, xuống dòng (`\r\n`), tab, gạch chéo ngược, chữ `\N`, tiếng Việt, emoji, U+2028; `id_number` là chữ `\N` / NULL / chuỗi rỗng phân biệt đúng; DECIMAL `12.30` giữ hai chữ số lẻ |
| AC-US38-02 | `ac_us38_02_restore_replaces_existing_data` | CSDL đích đang có hai hộ "CU-1", "CU-2": sau khôi phục hai hộ đó mất, dữ liệu bằng tệp |
| (T23) | `restored_database_accepts_new_rows_with_fresh_ids` | Sau khôi phục vào CSDL trống (bộ đếm thấp), thêm hộ, nhân khẩu, tài khoản, thanh toán, dòng lịch sử hủy: id mới đều lớn hơn id cũ lớn nhất, không lỗi trùng khóa (bộ đếm tự tăng của H2 chế độ MySQL tiến lên theo id tường minh) |
| AC-US38-03 | `ac_us38_03_restore_needs_explicit_confirmation_and_warns` | `restore(file, false)`: `ValidationException` khóa `confirm` chứa "thay thế"; `RESTORE_WARNING` chứa "thay thế" và "đăng nhập lại"; dữ liệu và phiên không đổi; `preview` trả đúng tóm tắt của tệp và cũng không đổi gì; xác nhận rồi mới khôi phục (hộ thêm SAU sao lưu bị thay thế) |
| AC-US38-04 | `ac_us38_04_only_admin_can_back_up_and_restore` | Ma trận: Quản trị có, Thủ quỹ không; chưa đăng nhập: `AuthenticationRequiredException` cho `backup`, `preview`, `restore`; Thủ quỹ: `AccessDeniedException` cho cả ba (và `restore(false)`), không tạo tệp, không đổi dữ liệu, phiên giữ nguyên; mục menu ẩn (`session.can` = false) |
| (tệp hỏng) | `corrupted_or_malformed_files_are_rejected_and_database_unchanged` | 15 biến thể bị từ chối bởi `preview` và `restore` bằng `ValidationException`, CSDL không đổi và phiên giữ nguyên sau mỗi lần: byte ngẫu nhiên, tệp rỗng, cắt một nửa, mất dòng mã băm, đổi một byte, sai dấu hiệu, phiên bản 2, thiếu bảng cuối, số sai kiểu, ngày sai, chuỗi thoát sai, số bản ghi khai báo sai, cột lạ, không có Quản trị, thừa một giá trị trong dòng (các biến thể có mã băm hợp lệ được ký lại để chỉ hỏng ở đúng lỗi cần thử); tệp không tồn tại và thư mục cũng bị từ chối |
| (quay lui) | `failure_in_the_middle_of_restore_rolls_everything_back` | Tệp qua kiểm tra định dạng nhưng lỗi ở bước chèn: (1) thanh toán trỏ tới hộ không tồn tại (vi phạm khóa ngoại ở bảng thứ 10, SAU khi mọi bảng đã bị `DELETE` và 9 bảng đã chèn), (2) trùng tên đăng nhập, (3) số tiền âm (ràng buộc CHECK): `ValidationException` "dữ liệu hiện tại được giữ nguyên"; dữ liệu giống hệt trước đó (kể cả hộ thêm sau sao lưu), phiên không bị kết thúc; sau đó khôi phục tệp tốt vẫn thành công |
| (định dạng) | `escaping_round_trips_every_special_string` | 16 chuỗi đặc biệt đi và về nguyên vẹn qua `escape` / `decode`; chuỗi đã thoát không chứa xuống dòng hay tab thật; NULL (`\N`) khác chữ `\N` (`\\N`); DECIMAL giữ số chữ số lẻ; chuỗi thoát sai bị từ chối |

Chi tiết `BackupSchedulerTest`:

| AC | Test | Kiểm tra |
|---|---|---|
| (T24) | `configuration_defaults_and_parsing` | Mặc định `daily` và thư mục `backups`; `off` / `daily` không phân biệt hoa thường, bỏ khoảng trắng; `weekly` bị từ chối bằng tiếng Việt (cả khi tạo `AppContext`) |
| (T24) | `is_due_is_a_pure_function_of_schedule_last_backup_and_now` | `off` không bao giờ đến hạn; `daily`: chưa có bản nào, qua nửa đêm, nhiều ngày trước thì đến hạn; cùng ngày hoặc đồng hồ chạy lùi thì chưa |
| (T24) | `latest_backup_time_is_read_from_file_names` | Lấy dấu thời gian lớn nhất trong tên tệp (kể cả hậu tố `_2`); bỏ qua tệp tạm `.tmp`, tên khác, đuôi khác, ngày sai, thư mục chưa có |
| (T24) | `run_if_due_creates_at_most_one_backup_per_day` | Đồng hồ giả: lượt đầu tạo bản hợp lệ, cùng ngày không tạo thêm (cả khi dựng bộ lập lịch mới, như khởi động lại), sang ngày mới tạo bản mới; lịch `off` không tạo cả thư mục |
| (T24) | `scheduled_backup_is_a_system_job_while_manual_backup_still_needs_the_permission` | Bản tự động chạy khi chưa ai đăng nhập; sao lưu bằng tay vẫn bị từ chối khi chưa đăng nhập |
| (T24) | `start_and_stop_are_safe_and_prompt` | `off` không tạo luồng; `daily` khởi chạy hai lần và dừng hai lần trong chưa đến 10 giây, chưa sao lưu trước lượt kiểm tra đầu (chờ 5 giây) |

Giới hạn của biên bản:
- Test chạy trên H2; chưa có lần chạy nào trên MySQL 8. Tính nhất quán của ảnh chụp `REPEATABLE READ` khi có người ghi đồng thời chưa được test (không có kiểm thử đồng thời cho sao lưu).
- **Giao diện Swing không có test tự động và chưa được mở bấm thử**: hộp chọn thư mục / tệp, hộp thoại cảnh báo (nút mặc định "Hủy"), thông báo thành công, việc chuyển về đăng nhập sau khôi phục, mục menu ẩn với Thủ quỹ cần người thật kiểm tra (đối chiếu AC-US38-01, 03, 04 trên giao diện).
- Luồng nền thật của bộ lập lịch (chờ 5 giây rồi mỗi giờ) không được chờ trong test; test kiểm `runIfDue` với đồng hồ giả, khởi chạy / dừng, nhưng chưa kiểm một lượt tự chạy bằng đồng hồ thật.
- Không có test hiệu năng sao lưu / khôi phục trên dữ liệu lớn (khoảng 500 hộ, S3-T29 / T31 của khối sau).
- Tệp sao lưu của test chỉ nằm trong thư mục tạm của JUnit, không ghi vào cây dự án.

Kiểm tra vùng đánh dấu (`node tools/check_regions_s3.js`, sau khối 5): **0 vi phạm khớp cặp / lồng vùng**; T22, T23, T24, T25 đều có vùng; các task chưa có vùng còn lại (T26 trở đi, trừ task của con người) là việc của khối sau.
<!-- <<< [S3-T25] kết thúc -->

<!-- >>> [S3-T28] bắt đầu: bản ghi kiểm thử của khối 6 (US-35 che số giấy tờ tùy thân) -->
## Khối 6 – Che số giấy tờ tùy thân (S3-T26 đến S3-T28)

> BẢN NHÁP ghi kết quả chạy tự động, **chờ người thật xác nhận**. Không thay thế nghiệm thu của PO.

| Mục | Giá trị |
|---|---|
| Môi trường | **H2 chế độ MySQL (bộ nhớ), KHÔNG phải MySQL thật**; khối này không thêm SQL |
| Tổng số test sau khi thêm khối 6 | **336** (326 sau khối 5, cộng 10 của `IdNumberMaskTest`), 0 lỗi, 0 thất bại, 0 bỏ qua; `BUILD SUCCESS` (lệnh `./mvnw -o test` trong `sprint3_code`) |
| Thời gian chạy | `IdNumberMaskTest` 0,444 giây (đọc từ `Backend/target/surefire-reports`) |
| Phạm vi | Tầng service trên bộ dữ liệu trình diễn (`90_` + `91_`: 5 hộ, 10 nhân khẩu, 6 người có số giấy tờ), Thủ quỹ và Quản trị. **Giao diện Swing** (nút "Xem số giấy tờ", hộp thoại xác nhận, ô chỉ đọc, form sửa lấy số từ hồ sơ) **không có test tự động và chưa được mở bấm thử** |
| Không có test cũ nào phải sửa | Thêm bản che vào mọi danh sách không làm test Sprint 1, 2 và các khối trước đỏ |

| Task | Lớp test | Số test | AC được phủ |
|---|---|:-:|---|
| S3-T28 (kiểm thử logic của T26, T27) | `IdNumberMaskTest` | 10 | AC-US35-01 (4), AC-US35-02 (3), AC-US35-03 (2), tệp sao lưu (1) |

Chi tiết:

| AC | Test | Kiểm tra |
|---|---|---|
| AC-US35-01 | `ac_us35_01_mask_function_keeps_last_four_characters` | `mask`: `123456789` thành `*****6789`, 12 chữ số thành `********6789`, `12345` thành `*2345`, số 4 / 3 / 1 ký tự che hết, rỗng / khoảng trắng / null thành chuỗi rỗng, che rồi che lại không đổi, khoảng trắng hai đầu không lọt; `maskedCopy` đổi đúng một trường, không đổi bản gốc, số null vẫn null |
| AC-US35-01 | `ac_us35_01_search_results_show_last_four_only` | Thủ quỹ tìm "Nguyễn Văn Mẫu": `idNumberText` = `********0001`; 10 nhân khẩu: mọi chữ là bản che (8 dấu sao + 4 chữ số) hoặc rỗng; người chưa có số cho chuỗi rỗng; **không có chuỗi `toString` nào của mọi danh sách và tìm kiếm chứa số đầy đủ nào trong CSDL** (5 hộ x `listByHousehold` và `getDetail`, `listAll` x 2, `search` x 3) |
| AC-US35-01 | `ac_us35_01_every_list_path_is_masked_for_every_role` | `listAll`, `listByHousehold`, `getDetail.residents()` đều che; số chưa có vẫn null; **Quản trị cũng thấy bản che trong danh sách và tìm kiếm**; số lưu trong CSDL không đổi |
| AC-US35-01 | `ac_us35_01_new_resident_is_masked_and_id_number_is_not_searchable` | Nhân khẩu mới do Quản trị thêm: Thủ quỹ thấy `********3456`; tìm theo số đầy đủ và theo "3456" không ra ai |
| AC-US35-02 | `ac_us35_02_role_without_permission_never_gets_full_number` | Ma trận: Thủ quỹ không có `ID_VIEW_FULL`; `ResidentService.get` gọi thẳng cho Thủ quỹ: `********0001`, họ tên vẫn đủ, `toString` không chứa số đầy đủ; người chưa có số: null; chưa đăng nhập: `AuthenticationRequiredException` cho `get`, `search`, `listAll` |
| AC-US35-02 | `ac_us35_02_export_is_refused_for_role_without_permission` | Thủ quỹ: `backup` và `preview` bị `AccessDeniedException`, thư mục xuất không có tệp nào; `update` nhân khẩu bị từ chối, dữ liệu không đổi |
| AC-US35-02 | `ac_us35_02_error_messages_do_not_contain_numbers` | Nhập số 13 chữ số vào `update` và `add`: `ValidationException` khóa `idNumber`, thông báo không chứa số đã nhập cũng không chứa số đang lưu nào; dữ liệu không đổi; `get` nhân khẩu không có: thông báo không chứa dãy 9 chữ số |
| AC-US35-03 | `ac_us35_03_admin_sees_full_number_in_profile` | Quản trị có `ID_VIEW_FULL` (ma trận và phiên); `get` trả `001080000001`, `001175000002`; người chưa có số null; cùng lúc danh sách vẫn che; đăng nhập lại Thủ quỹ thì cùng hồ sơ chỉ che |
| AC-US35-03 | `ac_us35_03_edit_round_trip_keeps_stored_number` | Sửa nhân khẩu bằng số lấy từ `get`: số lưu không đổi; form gửi đúng bản che `********0001`: giữ số đang lưu; nhập số mới hợp lệ: đổi; bản che không khớp số đang lưu: bị từ chối |
| (US-35) | `us35_backup_file_keeps_full_numbers_and_is_admin_only` | Tệp sao lưu của Quản trị có số đầy đủ (ghi nhận hiện trạng, xem `Luu_Y_Cho_PO_S3.md` mục 7.4); ma trận `BACKUP_RESTORE` |

Giới hạn của biên bản:
- Test chạy trên H2; khối này không thêm SQL.
- **Giao diện không có test tự động**: nút "Xem số giấy tờ" chỉ hiện với Quản trị, hộp thoại xác nhận (Hủy thì không hiện số), form sửa nhân khẩu hiện số đầy đủ cho Quản trị, cột "Số giấy tờ" của màn hình Tìm nhân khẩu hiện bản che cần người thật kiểm tra (đối chiếu AC-US35-01..03 trên giao diện).
- "Xuất dữ liệu cá nhân" (AC-US35-02) chưa có chức năng xuất riêng; test dùng sao lưu làm đại diện (xem `Ghi_Chu_Ma_S3.md` mục 7.2).
- Chưa có vai trò nào có `RESIDENT_EDIT` mà thiếu `ID_VIEW_FULL` nên nhánh ô chỉ đọc của form chỉ được kiểm ở tầng service (`keepStoredIdNumber`), chưa qua giao diện.
- Quyền "chưa đăng nhập" và Thủ quỹ được kiểm; việc duyệt toàn bộ quyền x vai trò x hàm công khai là S3-T38.

Kiểm tra vùng đánh dấu (`node tools/check_regions_s3.js`, sau khối 6): **0 vi phạm khớp cặp / lồng vùng**; T26, T27, T28 đều có vùng; các task chưa có vùng còn lại (T29 trở đi, trừ task của con người) là việc của khối sau.
<!-- <<< [S3-T28] kết thúc -->

<!-- >>> [S3-T29] bắt đầu: bản ghi kiểm thử của khối 7 (US-39 hiệu năng), phần dữ liệu lớn -->
## Khối 7 – Dữ liệu lớn, chỉ mục và đo thời gian phản hồi (S3-T29 đến S3-T31)

> BẢN NHÁP ghi kết quả chạy tự động, **chờ người thật xác nhận**. Không thay thế nghiệm thu của PO. Không có số liệu đo bằng tay trong phần này.

| Mục | Giá trị |
|---|---|
| Môi trường | **H2 2.2.224 chế độ MySQL, CSDL trong bộ nhớ, KHÔNG phải MySQL thật**. Máy: Windows 11, Intel Core i7-10870H 2,20 GHz (8 nhân, 16 luồng), 15,8 GB RAM, Java Temurin 25.0.1, bộ nhớ tối đa của JVM 4.044 MB (chạy bằng `./mvnw -o test` trong `sprint3_code`) |
| Phạm vi của phần này | script `92_du_lieu_lon.sql`, `SchemaLoader.loadLargeDemoData` và cờ `--demo-large` (chỉ biên dịch, chưa bấm chạy ứng dụng); lớp `LargeDemoDataTest` có 9 test |

### Bộ dữ liệu lớn (S3-T29)

| Test | Kiểm tra |
|---|---|
| `counts_match_the_generated_header` | 500 hộ, 2.000 nhân khẩu, 6 khoản thu, 5 phiên bản đơn giá, 2.000 khoản phải thu, 2.225 thanh toán còn hiệu lực, 415 đã hủy, 415 dòng lịch sử hủy |
| `apartments_are_unique_and_households_are_well_formed` | 500 số căn hộ khác nhau, đều khớp `T_-____`; mỗi hộ đúng một chủ hộ và 2 đến 6 nhân khẩu; tên chủ hộ trùng nhân khẩu chủ hộ; diện tích 40 đến 130 m2; số giấy tờ không trùng nhau |
| `foreign_keys_and_money_are_consistent` | thanh toán khớp hộ và khoản thu của khoản phải thu; `amount_due` đúng công thức làm tròn; tổng phải đóng 400.150.000 đ và tổng thanh toán còn hiệu lực 283.880.000 đ khớp dòng tổng cộng của script; không khoản nào nộp vượt; khoản tự nguyện không có khoản phải thu; ngày nộp từ 01/09/2026 đến 03/11/2026 |
| `covers_every_payment_situation` | Phí vệ sinh 11/2026: mỗi trạng thái Chưa đóng / Đóng một phần / Đã đóng có ít nhất 50 hộ; có hộ đóng nhiều lần; có thanh toán bắt buộc đã hủy và khoản phải thu chỉ có thanh toán đã hủy; đợt tự nguyện có đóng góp (không phải hộ nào cũng đóng) và có lượt đã hủy |
| `services_work_on_the_large_data` | tìm hộ (danh sách đủ 500, hộ đầu `T1-0101`, hộ cuối `T5-2005`, tìm `T3-1005` ra một hộ), tìm nhân khẩu (2.000; "phong" không dấu ra kết quả), hộ chưa đóng khớp số khoản chưa đủ, thống kê tổng khớp 400.150.000 đ và 283.880.000 đ |
| `second_load_is_refused` | nạp lần hai ném `IllegalStateException` và không đổi dữ liệu |
| `loads_on_top_of_the_small_demo_without_changing_it` | nạp bộ lớn sau bộ nhỏ: 505 hộ, 2.010 nhân khẩu, 11 khoản thu, `A-101` vẫn còn; nạp lần hai bị từ chối |
| `conflicting_fee_refuses_and_rolls_back` | đã có "Phí vệ sinh 11/2026": từ chối bằng thông báo rõ, không có hộ nào được ghi |
| `script_follows_the_portable_conventions` | hơn 4.000 câu, toàn `INSERT INTO`, mỗi câu một `;` cuối dòng, không `;` giữa dòng, không `ON DUPLICATE` / `MERGE INTO` |
<!-- <<< [S3-T29] kết thúc -->

<!-- >>> [S3-T30] bắt đầu: bản ghi kiểm thử của khối 7 (US-39 hiệu năng), phần chỉ mục -->
### Chỉ mục (S3-T30)

| Test | Kiểm tra |
|---|---|
| `every_declared_index_exists` | 7 chỉ mục trong `12_chi_muc.sql` đều có, đúng bảng và đúng thứ tự cột (đọc thẳng bằng `DatabaseMetaData`), tên không quá 64 ký tự; `indexExists` nhận ra từng chỉ mục |
| `every_searched_column_has_a_leading_index` | số căn hộ, tên chủ hộ, họ tên, mã hộ / khoản thu / khoản phải thu của thanh toán, ngày nộp, kỳ khoản thu... đều là cột đầu của một chỉ mục |
| `create_schema_is_repeatable` | `createSchema` hai lần và `createIndexes` một lần nữa: không lỗi, số chỉ mục của 10 bảng không đổi |
| `missing_index_is_recreated` | bỏ `ix_payments_paid_on` thì `indexExists` báo false, chạy lại `createSchema` thì có lại đúng một cột `paid_on` |
| `duplicate_index_error_is_recognised` | tạo chỉ mục trùng tên trực tiếp trên H2 báo lỗi mà `isIndexAlreadyExists` nhận ra (mã 42111); mã lỗi khác không bị nhận nhầm |
| `script_has_no_if_not_exists` | không có `IF NOT EXISTS`, `DROP INDEX`, `ALTER TABLE`; mọi câu đúng dạng `CREATE INDEX tên ON bảng (cột...)` |

**Chưa kiểm chứng**: chạy lại trên MySQL 8 thật (cách `getIndexInfo` trả tên chỉ mục, mã lỗi 1061, việc MySQL tự bỏ chỉ mục khóa ngoại ngầm), xem `Luu_Y_Cho_PO_S3.md` mục 8.2. Test chạy trên H2 nên không phát hiện được lỗi nếu có người sửa script thành `IF NOT EXISTS`; test `script_has_no_if_not_exists` chặn điều đó bằng cách kiểm chữ.
<!-- <<< [S3-T30] kết thúc -->

<!-- >>> [S3-T31] bắt đầu: bản ghi kiểm thử của khối 7 (US-39 hiệu năng), phần đo thời gian phản hồi -->
### Đo thời gian phản hồi (S3-T31) – BẢN NHÁP số đo của MỘT lần chạy

| Mục | Giá trị |
|---|---|
| Đối tượng đo | các hàm service mà màn hình gọi (`HouseholdSearchService`, `ResidentSearchService`, `UnpaidHouseholdService`, `PaymentService.history`, `HouseholdFeeOverviewService`, `FeeStatisticsService`, `ContributionStatisticsService`), đăng nhập Thủ quỹ, trên bộ dữ liệu lớn (500 hộ, 2.000 nhân khẩu, 2.000 khoản phải thu, 2.640 thanh toán) |
| Không bao gồm | **thời gian dựng bảng và vẽ màn hình Swing (chưa đo)**; MySQL thật; độ trễ mạng; ba người dùng thật ở ba máy (ba luồng dùng chung một phiên Thủ quỹ) |
| Cách đo | mỗi lượt: một lần chạy đầu (nguội) ghi riêng, 30 lần liên tiếp, rồi 3 luồng cùng bắt đầu mỗi luồng 30 lần (90 mẫu). Đơn vị mili giây, p95 theo hạng gần nhất |
| Nạp dữ liệu lớn vào H2 | khoảng 1,5 đến 3 giây (1.579 ms và 2.702 ms ở hai lần chạy), không tính vào số đo |
| Ngưỡng của test | 3.000 ms, ít nhất 95% số lần trong ngưỡng (đúng mục tiêu đề xuất của AC-US39, không khắt khe hơn) |
| Kết quả | **Đạt**: 13/13 lượt, cả một người dùng lẫn ba người dùng đồng thời, đều 100% số lần trong 3 giây. Mẫu chậm nhất của cả bảng chỉ khoảng 89 ms (danh sách tất cả nhân khẩu, ba người đồng thời) |
| Nguồn số đo | `Backend/target/response-time-s3.txt` do test ghi ra mỗi lần chạy; bảng dưới là lần chạy trong lệnh `./mvnw -o test` đầy đủ (JVM đã chạy các test khác trước đó nên đã "ấm"). Chạy lại sẽ ra số khác vài chục phần trăm (lần chạy riêng lẻ trước đó có trung vị 40 ms và p95 51 ms cho danh sách nhân khẩu, còn lần cuối là 52 ms và 73 ms) |

**A. Một người dùng, 30 lần liên tiếp** (cột "Lần đầu" là lần chạy nguội, không nằm trong 30 mẫu)

| Màn hình / lượt | Số mẫu | Lần đầu | Trung vị | p95 | Lớn nhất | Trong 3 giây |
|---|---:|---:|---:|---:|---:|---:|
| Tìm hộ theo số căn hộ ("T3-1005") | 30 | 12,7 | 7,9 | 11,1 | 12,1 | 100% |
| Tìm hộ theo tên chủ hộ, nhiều kết quả ("nguyen") | 30 | 7,7 | 8,0 | 11,9 | 13,4 | 100% |
| Danh sách tất cả hộ (500 hộ kèm tổng nợ) | 30 | 7,7 | 6,6 | 7,8 | 8,4 | 100% |
| Tìm nhân khẩu theo họ tên ("phong") | 30 | 12,8 | 9,2 | 15,4 | 15,9 | 100% |
| Danh sách tất cả nhân khẩu (2.000 người) | 30 | 56,3 | 51,8 | 72,9 | 76,2 | 100% |
| Hộ chưa đóng, Phí vệ sinh 11/2026 | 30 | 5,4 | 2,6 | 4,3 | 7,9 | 100% |
| Hộ chưa đóng, Phí an ninh 11/2026 | 30 | 2,4 | 2,4 | 2,8 | 3,0 | 100% |
| Danh sách thanh toán lọc theo khoản thu (Phí vệ sinh 11/2026) | 30 | 2,5 | 2,1 | 3,3 | 3,8 | 100% |
| Danh sách thanh toán lọc theo hộ | 30 | 0,2 | 0,1 | 0,1 | 0,1 | 100% |
| Tổng quan khoản thu của một hộ | 30 | 1,0 | 0,6 | 1,0 | 1,0 | 100% |
| Thống kê thu phí theo khoản thu | 30 | 17,4 | 13,8 | 23,4 | 25,4 | 100% |
| Thống kê thu phí theo tháng | 30 | 12,0 | 11,7 | 18,2 | 18,9 | 100% |
| Thống kê đợt đóng góp tự nguyện | 30 | 3,9 | 2,6 | 3,7 | 4,0 | 100% |

**B. Ba người dùng đồng thời, mỗi người 30 lần (90 mẫu)**

| Màn hình / lượt | Số mẫu | Lần đầu | Trung vị | p95 | Lớn nhất | Trong 3 giây |
|---|---:|---:|---:|---:|---:|---:|
| Tìm hộ theo số căn hộ ("T3-1005") | 90 | - | 10,8 | 17,3 | 19,7 | 100% |
| Tìm hộ theo tên chủ hộ, nhiều kết quả ("nguyen") | 90 | - | 9,2 | 14,0 | 16,0 | 100% |
| Danh sách tất cả hộ (500 hộ kèm tổng nợ) | 90 | - | 8,5 | 12,9 | 14,1 | 100% |
| Tìm nhân khẩu theo họ tên ("phong") | 90 | - | 7,9 | 11,6 | 11,9 | 100% |
| Danh sách tất cả nhân khẩu (2.000 người) | 90 | - | 61,6 | 78,9 | 88,7 | 100% |
| Hộ chưa đóng, Phí vệ sinh 11/2026 | 90 | - | 3,3 | 4,9 | 5,1 | 100% |
| Hộ chưa đóng, Phí an ninh 11/2026 | 90 | - | 3,8 | 5,1 | 6,8 | 100% |
| Danh sách thanh toán lọc theo khoản thu (Phí vệ sinh 11/2026) | 90 | - | 2,2 | 2,5 | 3,3 | 100% |
| Danh sách thanh toán lọc theo hộ | 90 | - | 0,1 | 0,3 | 0,4 | 100% |
| Tổng quan khoản thu của một hộ | 90 | - | 0,9 | 1,1 | 1,2 | 100% |
| Thống kê thu phí theo khoản thu | 90 | - | 21,3 | 41,0 | 70,8 | 100% |
| Thống kê thu phí theo tháng | 90 | - | 17,1 | 24,5 | 25,1 | 100% |
| Thống kê đợt đóng góp tự nguyện | 90 | - | 3,2 | 5,1 | 5,2 | 100% |

Nhận xét (của người viết mã, cần người đọc xác nhận):
- Mọi lượt đều thấp hơn mục tiêu 3 giây từ 30 lần trở lên (trung vị tối đa khoảng 62 ms). Lượt chậm nhất là danh sách tất cả nhân khẩu (tải 2.000 nhân khẩu cùng biến động và tạm trú rồi dựng dòng), kế đến thống kê theo khoản thu. Không có chỗ chậm rõ rệt nên **không tối ưu mã** ở bước này (không có vùng sản xuất `[S3-T31]`).
- Ba người dùng đồng thời chậm hơn một người dùng nhưng cùng bậc độ lớn (ví dụ danh sách nhân khẩu trung vị 52 ms lên 62 ms), vì 16 luồng của máy đo chưa bị tranh chấp. Kết quả trên máy yếu hơn hoặc trên MySQL qua mạng có thể khác nhiều.
- Lần chạy đầu (nguội) cao hơn các lần sau, cao nhất 56 ms ở danh sách nhân khẩu, vẫn rất xa 3 giây.
- **Tác dụng của chỉ mục (T30) chưa chứng minh được, có thể ngược lại trên H2.** Thử ba vòng bằng một test tạm (đã xóa, không thuộc bộ test): mỗi vòng đo trung vị 80 lần (sau 40 lần khởi động) khi CÓ 7 chỉ mục mới, bỏ 7 chỉ mục rồi đo KHÔNG CÓ, tạo lại bằng `createSchema`. Hộ chưa đóng: có chỉ mục 4,7 / 3,6 / 2,8 ms, không có 2,4 / 1,9 / 2,3 ms; thống kê theo khoản thu: 9,3 / 8,9 / 8,4 ms so với 9,1 / 8,4 / 7,9 ms; danh sách tất cả hộ: 8,2 / 6,6 / 6,2 so với 6,9 / 6,0 / 6,3 ms; danh sách thanh toán lọc theo khoản thu: 2,0 / 1,6 / 1,0 so với 1,1 / 1,1 / 1,4 ms. Số đo giảm dần qua các vòng (khởi động JIT) và vòng đầu của mỗi lần đo luôn là vòng có chỉ mục; cả ba vòng đều xếp thứ tự có-rồi-không nên ảnh hưởng của thứ tự chưa loại trừ hoàn toàn, nhưng ở hộ chưa đóng chênh lệch có chỉ mục chậm hơn lặp lại ở vòng 1 và 2 (không rõ nguyên nhân, chưa điều tra, có thể H2 chọn kế hoạch khác). Kết luận duy nhất rút ra được: với dữ liệu này trên H2 chỉ mục không cần cho mục tiêu 3 giây và không đo được lợi ích; cần đo lại trên MySQL thật.
- Chưa đo: sao lưu / khôi phục trên dữ liệu lớn, sinh khoản phải thu hàng loạt cho 500 hộ, ghi thêm thanh toán khi dữ liệu lớn (ngoài AC-US39).

Việc còn lại là của con người (không thực hiện trong lần chạy tự động này): đo lại trên MySQL 8 thật với bộ `--demo-large`; đo từ lúc bấm nút đến lúc bảng hiện đủ trên giao diện Swing (AC-US39 nói "hiển thị danh sách"); thử với ba người dùng thật; PO chốt mục tiêu 3 giây và 95%.

Kiểm tra vùng đánh dấu (`node tools/check_regions_s3.js`, sau khối 7): **0 vi phạm khớp cặp / lồng vùng**; T29, T30, T31 đều có vùng; các task chưa có vùng còn lại (T32, T33, T35 đến T43, T45) là việc của khối sau.
<!-- <<< [S3-T31] kết thúc -->

<!-- >>> [S3-T29][S3-T30][S3-T31] bắt đầu: tổng hợp kiểm thử của khối 7 -->
### Tổng hợp khối 7

| Mục | Giá trị |
|---|---|
| Tổng số test sau khi thêm khối 7 | **352** (336 sau khối 6, cộng 16 của khối 7), 0 lỗi, 0 thất bại, 0 bỏ qua; `BUILD SUCCESS` |
| Phạm vi | Tầng service và script SQL trên H2. Giao diện Swing (không có thay đổi giao diện ngoài cờ `--demo-large` ở `App`) **không có test tự động và chưa được chạy thử**. Cờ `--demo-large` chỉ biên dịch, chưa bấm chạy ứng dụng |
| Không có test cũ nào phải sửa | Bộ lớn có hàm nạp riêng nên các test đếm dữ liệu giả nhỏ (5 hộ, 10 nhân khẩu) không đổi |

| Task | Lớp test | Số test | Phủ |
|---|---|:-:|---|
| S3-T29 | `LargeDemoDataTest` | 9 | số lượng, số căn hộ không trùng, khóa ngoại và tiền, đủ trạng thái, các màn hình đọc dữ liệu lớn, nạp trùng, nạp sau dữ liệu nhỏ, nạp lỗi hoàn tác, quy ước script |
| S3-T30 | `IndexSchemaTest` | 6 | chỉ mục tồn tại, cột tìm kiếm có chỉ mục, chạy lại an toàn, tạo lại khi thiếu, lưới an toàn, script không có `IF NOT EXISTS` |
| S3-T31 | `ResponseTimeTest` | 1 | đo 13 lượt, 30 lần tuần tự và 3 người dùng đồng thời (AC-US39-01, AC-US39-02) |

Số liệu 352 test lấy từ lệnh `./mvnw -o test` đầy đủ (không có lớp test nào bị bỏ qua). `Backend/target/response-time-s3.txt` bị ghi đè mỗi lần chạy `ResponseTimeTest`, nên bảng số đo ở trên chỉ là ảnh chụp của một lần chạy.
<!-- <<< [S3-T29][S3-T30][S3-T31] kết thúc -->

<!-- >>> [S3-T38] bắt đầu: bản ghi kiểm thử của khối 8 (rà soát chữ, hồi quy ba sprint, rà soát phân quyền) -->
## Khối 8 – Rà soát chữ, hồi quy ba sprint và rà soát phân quyền (S3-T32 đến S3-T38)

| Mục | Kết quả |
|---|---|
| Tổng số test sau khối 8 | **399** (352 sau khối 7, cộng 47 của khối 8: 16 + 9 + 12 + 10), 0 lỗi, 0 thất bại, **1 bỏ qua có chủ đích** (L-01, `@Disabled`), `BUILD SUCCESS`. **Số liệu LÚC KHỐI 8; khối 9 sửa L-01 nên nay 0 bỏ qua, xem mục "Khối 9" bên dưới** |
| Lệnh | `./mvnw -o test` trong `sprint3_code` (đủ hai module Backend và Frontend; Frontend biên dịch cùng ba sửa nhỏ của T38) |
| Phạm vi | Tầng service và đọc văn bản mã nguồn Frontend trên H2 chế độ MySQL. Giao diện Swing **không có test tự động** và **chưa được chạy bằng mắt** trong khối này (kể cả chữ tiếng Việt của hộp thoại chuẩn ở T33) |
| Không có test cũ nào phải sửa ở T38 | Duy nhất `ReceivableExplainTest` được thay một đoạn ở T33 (ghi chú làm tròn không còn mã `VND_HALF_UP`), xem `Ra_Soat_Chu_Va_Thong_Bao_S3.md` |

| Task | Lớp test | Số test | Phủ |
|---|---|:-:|---|
| S3-T35 | `RegressionSprint1Test` | 16 (lúc khối 8: 15 xanh, 1 tắt; **sau khối 9: 16 xanh**) | AC-US01, 02, 03, 05, 06, 07, 08, 10, 11, 12, 14 trong tương tác với tìm hộ, tìm nhân khẩu, tổng quan khoản thu, che số giấy tờ, vô hiệu hóa tài khoản; một test lỗi L-01 |
| S3-T36 | `RegressionSprint2Test` | 9 | AC-US16, 17, 19, 20, 21, 22, 23, 25, 26, 41; nhất quán số nợ giữa năm đường tính sau mọi thao tác tiền |
| S3-T37 | `RegressionSprint3Test` | 12 | AC-US27, 28, 29, 31, 32, 33, 35, 38, 39 (khói), 40; sao lưu / khôi phục với cả 11 bảng |
| S3-T38 | `PermissionAuditTest` | 10 | 69 hàm service (khối 9: 70) gọi thật với 3 trạng thái, ma trận, hàm nội bộ, menu và nút giao diện, `ID_VIEW_FULL` |

Kết quả từng test và lỗi thật tìm được (L-01, đã sửa ở khối 9) ghi ở `Ket_Qua_Hoi_Quy_S3.md` (mục 1 đến 4). Danh sách chữ và thông báo đã sửa ở T33 ghi ở `Ra_Soat_Chu_Va_Thong_Bao_S3.md`.

### Báo cáo rà soát phân quyền (S3-T38)

**Cách làm.** `PermissionAuditTest` lấy BẰNG PHẢN CHIẾU mọi hàm công khai (không tĩnh) của 16 service gắn ở `AppContext` rồi gọi từng hàm với giá trị mẫu: (1) chưa đăng nhập, (2) Thủ quỹ, (3) Quản trị. Bảng "hàm nào cần quyền gì" viết tay trong test (đọc từ mã nguồn), so với kết quả thật.

| Khẳng định | Kết quả |
|---|---|
| Hàm service công khai có trong bảng quyền của test (hàm mới thêm mà chưa rà thì test đỏ) | 69 hàm đòi quyền (lúc khối 8; **khối 9 thêm `BackupService.previewDetails` nên nay 70**) + 2 ngoại lệ có chủ đích (`login`, `logout`) + 5 hàm nội bộ nhận `Connection`; **không sót hàm nào** |
| Chưa đăng nhập: mọi hàm đòi phiên | **69/69** lúc khối 8 (nay **70/70** sau khối 9) ném `AuthenticationRequiredException` |
| Thủ quỹ | bị `AccessDeniedException` đúng ở các hàm thiếu quyền và **không** bị chặn ở các hàm đủ quyền (sai lệch: 0) |
| Quản trị | không bị chặn ở hàm nào |
| Quyền ma trận | `PermissionMatrix` khớp bảng viết tay (Quản trị mọi quyền, Thủ quỹ đúng 5 quyền); mọi quyền trong enum đều có ít nhất một hàm dùng |
| `BackupService.writeBackup` | không công khai (ngoại lệ có chủ đích: chỉ `BackupScheduler` gọi, không có phiên) |
| Hàm nội bộ nhận `Connection` | Frontend không gọi hàm nào trong số đó |
| Menu và nút của giao diện | 11 menu chức năng khớp quyền của các hàm service mà màn hình tải; 3 mục menu Hệ thống đúng; quyền gắn với nút ở 10 tệp giao diện đúng danh sách đã rà |
| `ID_VIEW_FULL` | Thủ quỹ gọi thẳng `ResidentService.get` nhận bản che, Quản trị nhận số đầy đủ |

**Kết luận về mã:** **không có hàm service nào thiếu kiểm quyền**; các hàm tưởng không kiểm quyền khi lướt qua (`FeeService.listSelectable`, `deactivate`, `reactivate`, `ReceivableService.explain`) đều kiểm qua hàm họ gọi (`list`, `changeStatus`, `get`). **Không phải sửa mã ở tầng service.**

**Ba chỗ lệch tiềm ẩn giữa giao diện và service đã sửa** (chi tiết ở `Ma_Tran_Vai_Tro_S3.md` mục 8.3): menu Thống kê và menu Đóng góp tự nguyện chỉ đòi `REPORT_VIEW` trong khi service đòi thêm `FEE_VIEW`; nút Khoản thu và thanh toán ở màn hình Tìm kiếm luôn hiện trong khi service đòi thêm `FEE_VIEW`. Với hai vai trò hiện có không ai gặp được. Test menu đã được thử bằng cách lùi một dòng sửa và chuyển sang đỏ đúng như mong đợi.

**Giới hạn:** Quản trị có mọi quyền nên hai quyền dùng chung với Thủ quỹ không phân biệt được bằng gọi thật; nhánh `PRICE_EDIT` của `FeeService.update` chưa gọi thật được; giao diện kiểm bằng đọc văn bản mã, không chạy Swing. Chi tiết ở `Ma_Tran_Vai_Tro_S3.md` mục 8.4.
<!-- <<< [S3-T38] kết thúc -->

<!-- >>> [S3-T39] bắt đầu: bản ghi kiểm thử khối 9 phần S3-T39 (sửa L-01) -->
## Khối 9 – Sửa sau review Opus 5.5 (S3-T39 đến S3-T41)

### S3-T39 – Sửa L-01 (ngày sinh nhân khẩu)

| Mục | Kết quả |
|---|---|
| Sửa | `ResidentService.update` từ chối ngày sinh SAU ngày hiệu lực của biến động hoặc SAU ngày bắt đầu tạm trú / tạm vắng đã ghi (`ValidationException` ở trường `dateOfBirth`, nêu ngày) |
| Test bật lại | `RegressionSprint1Test.l01_birth_date_edit_must_not_pass_existing_movements_and_periods`: **gỡ `@Disabled`**, nay xanh (16/16 xanh, 0 tắt) |
| Test mới | `ResidentBirthDateGuardTest` **4 test**: biên với biến động (trước, đúng ngày, sau một ngày), biên với tạm trú / tạm vắng và nhiều bản ghi, gộp lỗi với trường khác và lỗi sai định dạng, người không bị ảnh hưởng và Thủ quỹ vẫn bị chặn quyền sửa |
<!-- <<< [S3-T39] kết thúc -->

<!-- >>> [S3-T40] bắt đầu: bản ghi kiểm thử khối 9 phần S3-T40 (không có lỗi, thêm test bảo vệ) -->
### S3-T40 – Khoản thu, thanh toán: KHÔNG có lỗi, chỉ thêm test bảo vệ

Rà soát của Opus 5.5 và hồi quy khối 8 **không tìm thấy lỗi** ở nhóm khoản thu, thanh toán, nên khối 9 **không sửa mã** ở nhóm này (không có dòng mã nào của S3-T40 đổi). Chỉ thêm hàng rào chống hỏng về sau:

| Test (`FeeLedgerGuardTest`, 3 test) | Bảo vệ |
|---|---|
| `debt_paths_agree_through_a_chain_of_operations_and_after_restore` | Năm đường tính nợ (tìm hộ, `totalOutstanding`, tổng quan của hộ, hộ chưa đóng, thống kê) cho cùng một con số sau chuỗi tạo, sinh, ghi, sửa, hủy, đổi giá, ngừng áp dụng, và vẫn khớp từng con số sau sao lưu rồi khôi phục vào cơ sở dữ liệu khác |
| `rounding_boundary_and_one_dong_remainder` | Làm tròn một lần ở cuối, đúng 0,5 đồng thì lên, thiếu 1 đồng vẫn nợ 1 đồng, giữ nguyên sau khôi phục |
| `voluntary_contribution_is_never_debt` | Khoản tự nguyện không bao giờ là nợ ở mọi đường tính, kể cả sau sửa, hủy, ngừng áp dụng và khôi phục |
<!-- <<< [S3-T40] kết thúc -->

<!-- >>> [S3-T41] bắt đầu: bản ghi kiểm thử khối 9 phần S3-T41 (sao lưu, thống kê) -->
### S3-T41 – Sao lưu, khôi phục, thống kê (F-01 đến F-06, O-3, O-7)

| Test | Số test | Bảo vệ |
|---|:-:|---|
| `BackupSchedulerGuardTest` | 4 | F-01: `tick()` bắt cả `Throwable` (kể cả `Error`, kể cả lỗi không có thông điệp), luồng định kỳ thật của `ScheduledExecutorService` vẫn sống sau lỗi, `warningAt` cảnh báo tiếng Việt không lộ chi tiết kỹ thuật (lỗi, bản mới nhất quá một ngày, chưa kiểm tra lần nào thì chưa báo) |
| `BackupHardeningTest` | 6 | F-02 (chỉ chủ sở hữu đọc được tệp và thư mục mới), F-03 (xem trước liệt kê tài khoản, thông báo không hứa chống sửa), F-04 (tệp không còn Quản trị hoạt động bị từ chối), F-05 (hai lượt sao lưu đồng thời không ghi đè), O-3 (không khôi phục tệp khác với tệp đã xem trước) |
| `FeeStatisticsSnapshotTest` | 2 | O-7: bảng theo tháng và dòng tổng tính từ cùng một lần chụp `byFee()` nên không lệch dù có thanh toán ghi giữa các lần gọi |
| `PermissionAuditTest` (sửa) | 10 (không đổi số test) | thêm hàm `backups.previewDetails(Path)` vào bảng quyền, nay kiểm **70 hàm** |

### Tổng kết khối 9

| Mục | Kết quả |
|---|---|
| Tổng số test sau khối 9 | **418** (399 sau khối 8, cộng 19 test mới: 4 + 3 + 6 + 4 + 2), 0 lỗi, 0 thất bại, **0 bỏ qua** (không còn `@Disabled`), `BUILD SUCCESS` |
| Lệnh | `./mvnw -o test` trong `sprint3_code` (Backend và Frontend); đếm đọc từ `Backend/target/surefire-reports` |
| Môi trường | H2 chế độ MySQL; quyền tệp Windows (ACL) đã thử thật trên Windows 11 bằng `icacls`, nhánh POSIX chưa thử được (test chấp nhận cả hai nhánh) |
| Giới hạn | Giao diện Swing (cảnh báo sao lưu ở thanh trạng thái, hộp thoại `--demo-large`, hộp thoại xem trước khôi phục) **không có test tự động và chưa chạy bằng mắt**; logic nằm ở `BackupScheduler.warningAt` và `BackupService.previewDetails` đã có test. Test hai luồng F-05 chạy trong một tiến trình, không thử hai tiến trình ứng dụng cùng ghi |
<!-- <<< [S3-T41] kết thúc -->
