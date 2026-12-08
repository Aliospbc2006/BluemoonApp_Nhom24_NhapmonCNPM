# Kết quả hồi quy Sprint 3 – BẢN NHÁP

> Bản nháp do người viết mã soạn từ kết quả chạy THẬT của `RegressionSprint1Test`, `RegressionSprint2Test`, `RegressionSprint3Test` (thư mục `Backend/src/test/java/vn/bluemoon/service`). Chưa được kiểm thử viên hay Product Owner duyệt.
> Mỗi khối việc (T35, T36, T37) có một phần riêng trong vùng đánh dấu của mình. Lỗi thật tìm được ghi theo mã **L-xx** (mô tả, các bước tái hiện, mức độ, task sẽ sửa); mọi lỗi đều có một test mô tả hành vi MONG MUỐN, lúc ghi nhận bị tắt bằng `@Disabled("Lỗi L-xx, sửa ở S3-Txx")` để cây vẫn xanh. Khi sửa xong, gỡ dòng `@Disabled` và test phải xanh. **Cập nhật khối 9:** L-01 đã được sửa ở S3-T39, dòng `@Disabled` đã gỡ và test xanh (mục 4); các mô tả "bị tắt", "chưa sửa" bên dưới là kết quả LÚC KHỐI 8 ghi nhận lỗi, giữ lại làm lịch sử.

**Cách chạy:** `./mvnw -o test` trong thư mục `sprint3_code`. Tất cả chạy trên H2 chế độ MySQL (`TestApp`), đồng hồ cố định ở 03/11/2026, KHÔNG phải MySQL thật. Giao diện Swing không có test tự động nên hồi quy chỉ phủ tầng service (xem mục "Giới hạn" ở cuối phần T37).

**Quy ước chung của ba lớp test:**
- Mỗi test dựng một `TestApp` sạch riêng (`TestApp.create()` hoặc bộ dữ liệu trình diễn 90_ + 91_), không dùng chung dữ liệu giữa các test.
- Tên test và `@DisplayName` ghi mã AC ("Hồi quy AC-USxx-yy ..."); test kiểm một chỗ GIAO NHAU của nhiều sprint ghi cả hai mã ("AC-US35-01 x AC-US38").
- Bộ dữ liệu lớn (500 hộ) KHÔNG dùng ở đây (đã có `LargeDemoDataTest`, `ResponseTimeTest`).

<!-- >>> [S3-T35] bắt đầu: kết quả hồi quy Sprint 1 (khối 8) -->
## 1. Hồi quy Sprint 1 (`RegressionSprint1Test`, T35)

**Kết quả lần chạy (khối 8, lúc ghi nhận lỗi):** 16 test, **15 xanh, 1 bị tắt có chủ đích** (L-01), 0 lỗi, 0 thất bại. **Sau khối 9 (S3-T39 đã sửa L-01): 16 test, 16 xanh, 0 bị tắt, 0 bỏ qua.** Test bị tắt được bật lại thử bằng `-Djunit.jupiter.conditions.deactivate=org.junit.*DisabledCondition` và ĐỎ đúng như mô tả lỗi ở mục 1.1 (xác nhận lỗi có thật, không phải test sai).

| Nhóm AC | Test | Điểm giao nhau Sprint 1 x sau đó | Kết quả |
|---|---|---|---|
| AC-US01-01, AC-US01-03 | `us01_new_sprint_functions_need_login` | 8 hàm mới của Sprint 2 và 3 (tìm hộ, tìm nhân khẩu, tổng quan khoản thu, thống kê, đóng góp, danh sách thanh toán, khoản thu, xem trước sao lưu) bị chặn khi chưa đăng nhập và sau khi đăng xuất | xanh |
| AC-US01-02 | `us01_disabled_account_gets_generic_message` | Tài khoản bị vô hiệu hóa (US-41) nhận cùng thông báo chung của đăng nhập sai, không lộ lý do, không bị tính là khóa | xanh |
| AC-US02-02, AC-US02-03 | `us02_lock_and_admin_reset_interact` | Sai 5 lần thì khóa; Quản trị đặt lại mật khẩu (US-41) gỡ khóa ngay; tài khoản khác không bị khóa lây | xanh |
| AC-US03-01, AC-US03-02 | `us03_change_password_keeps_session_and_invalidates_old` | Đổi sai mật khẩu hiện tại không đổi gì; đổi đúng thì phiên giữ nguyên, dùng được chức năng Sprint 3 ngay, mật khẩu cũ hết hiệu lực | xanh |
| AC-US05 | `us05_treasurer_view_only_for_s1_data` | Thủ quỹ xem / tìm hộ và nhân khẩu (cả màn hình mới) được; thêm, sửa, ghi biến động, tạm trú, tài khoản, sao lưu bị chặn; số dòng trong bảng không đổi | xanh |
| AC-US05 x AC-US41-03 | `us05_disable_and_reactivate_treasurer_keeps_s1_data` | Vô hiệu hóa rồi kích hoạt lại Thủ quỹ không làm mất dữ liệu Sprint 1; đăng nhập lại xem hộ như cũ | xanh |
| AC-US06-01, 02, 03 | `us06_new_household_shows_up_in_search_and_overview` | Hộ mới (gõ "a-101") được chuẩn hóa thành "A-101", tìm thấy ở tìm hộ (US-27) với nợ 0, tổng quan khoản thu (US-29) rỗng; trùng số căn hộ khác hoa thường bị từ chối nêu rõ số căn hộ; nhiều trường sai báo cùng lúc | xanh |
| AC-US07-01, 02 | `us07_detail_follows_new_residents_and_masks_for_treasurer` | Hộ chưa có nhân khẩu là danh sách rỗng; thêm người bằng "Chuyển đến" thì hiện đúng; Thủ quỹ thấy bản che (US-35) | xanh |
| AC-US08-01, 02 | `us08_edit_household_is_reflected_in_search_and_failures_keep_original` | Sửa tên chủ hộ thì tìm hộ theo tên mới thấy, tên cũ không còn; sửa sai hoặc trùng số căn hộ giữ nguyên bản gốc | xanh |
| AC-US10-01, 02 x AC-US35-01 | `us10_id_number_masked_on_every_read_path_for_treasurer` | Quản trị thấy số đầy đủ ở hồ sơ; Thủ quỹ chỉ thấy bản che ở bốn đường đọc (hồ sơ, nhân khẩu của hộ, danh sách chung, tìm nhân khẩu); người không có số giấy tờ vẫn lưu được | xanh |
| AC-US11-01, 02 x AC-US35-03 | `us11_edit_keeps_stored_id_number` | Sửa nhân khẩu không đụng số giấy tờ thì số thật còn nguyên; gửi lại đúng bản che cũng không ghi đè số thật; dữ liệu sai giữ nguyên bản gốc | xanh |
| AC-US11-01, 03 x AC-US28-01 | `us11_rename_is_visible_in_resident_search_and_history_stays` | Đổi tên thì tìm nhân khẩu thấy tên mới, không còn tên cũ; lịch sử biến động giữ nguyên; không có hàm xóa nhân khẩu | xanh |
| AC-US12-01, 02 x AC-US28-01 | `us12_departure_status_consistent_across_screens` | Chuyển đi: trạng thái "Đã rời đi" giống nhau ở chi tiết hộ, tìm nhân khẩu, danh sách chung, nhân khẩu của hộ; chuyển đến lại thì "Đang cư trú"; 3 biến động | xanh |
| AC-US12-03 | `us12_invalid_movements_are_rejected_and_future_date_not_applied_yet` | Thiếu ngày hoặc loại, sai thứ tự, ngày trước ngày sinh bị từ chối và không ghi dòng nào; biến động ngày tương lai chưa đổi trạng thái hôm nay, có hiệu lực khi đồng hồ chạy tới | xanh |
| AC-US14-01, 02, 03 | `us14_periods_show_in_household_detail_and_expire_with_clock` | Tạm vắng hợp lệ hiện trong chi tiết hộ; ngày kết thúc trước ngày bắt đầu bị từ chối; đợt chuyển sang "đã hết hạn" khi thời gian trôi qua | xanh |
| AC-US11-02 x AC-US12-03 x AC-US14-02 | `l01_birth_date_edit_must_not_pass_existing_movements_and_periods` | **Lỗi L-01** (mục 1.1) | lúc khối 8 **bị tắt**, bật lại thì ĐỎ; **sau S3-T39: xanh, đã gỡ `@Disabled`** |

**Phạm vi đã kiểm (cho kết luận "không phát hiện" ở các nhóm còn lại):** đăng nhập, khóa, đổi mật khẩu, phân quyền Thủ quỹ trên mọi hàm ghi của Sprint 1, thêm / sửa hộ, chi tiết hộ, thêm / sửa nhân khẩu, che số giấy tờ ở mọi đường đọc, biến động (trình tự, ngày tương lai), tạm trú / tạm vắng (hết hạn theo đồng hồ). Ở các nhóm này **không phát hiện lỗi** ngoài L-01; có một quan sát không phải lỗi về ô tìm cũ (O-05, mục 3.2).

### 1.1 Lỗi L-01 – Sửa ngày sinh nhân khẩu không kiểm tra biến động và tạm trú / tạm vắng đã ghi

- **Mô tả:** AC-US12-03 và AC-US14-02 yêu cầu ngày hiệu lực của biến động và ngày bắt đầu tạm trú / tạm vắng không trước ngày sinh (`MovementService.validate`, `TemporaryPeriodService.record` đều kiểm). Nhưng `ResidentService.update` (US-11) chỉ kiểm ngày sinh không ở tương lai, KHÔNG so với dữ liệu đã ghi, nên sửa ngày sinh làm hỏng đúng quy tắc đó sau khi đã ghi.
- **Các bước tái hiện (service, đã chạy):**
  1. Quản trị đăng nhập; thêm hộ A-101.
  2. `recordArrival` một nhân khẩu "Nguyễn Văn Mẫu" (sinh 15/05/1990) với biến động "Chuyển đến" ngày 01/10/2026.
  3. Thêm nhân khẩu "Lê Thị Mẫu" rồi ghi tạm vắng từ 01/10/2026 đến 05/10/2026.
  4. Sửa từng người, đổi ngày sinh thành 15/10/2026.
  - **Kết quả hiện tại:** cả hai lần sửa thành công; nhân khẩu vẫn "Đang cư trú" dù sinh sau ngày chuyển đến; lịch sử vẫn có biến động và đợt tạm vắng trước ngày sinh.
  - **Mong đợi:** `ValidationException` ở trường ngày sinh, nêu ngày sớm nhất của biến động hoặc đợt tạm trú / vắng đang cản; dữ liệu cũ giữ nguyên (cùng tinh thần AC-US11-02).
- **Mức độ: Vừa.** Làm sai dữ liệu nền (ngày sinh) mà trạng thái cư trú và báo cáo dựa vào; không mất tiền; xảy ra khi người dùng sửa nhầm ngày sinh, có thể xảy ra thường.
- **Nguồn gốc:** thiếu sót còn lại của Sprint 1, KHÔNG phải do Sprint 2 hay 3 gây ra. Gần với mục 8 của `Ket_Qua_Ra_Soat_S1.md` ("Ràng buộc ngày / loại biến động còn lỏng") nhưng không nằm trong các việc "chưa làm" mà mục đó liệt kê (chặn năm quá xa, ngày "Sinh" phải bằng ngày sinh, tạm trú / vắng sau ngày mất).
- **Task sẽ sửa: S3-T39** (module hộ gia đình / nhân khẩu). Gợi ý: trong cùng giao dịch của `ResidentService.update`, đọc ngày hiệu lực sớm nhất của `movements.findByResident` và ngày bắt đầu sớm nhất của `periods.findByResident`; nếu ngày sinh mới sau một trong hai thì `errors.add("dateOfBirth", ...)`.
- **Test:** `RegressionSprint1Test.l01_birth_date_edit_must_not_pass_existing_movements_and_periods` (lúc khối 8 mang `@Disabled("Lỗi L-01, sửa ở S3-T39")`; **khối 9 đã gỡ dòng này**, test khẳng định `ValidationException` ở trường `dateOfBirth` nêu ngày 01/10/2026).
<!-- <<< [S3-T35] kết thúc -->

<!-- >>> [S3-T36] bắt đầu: kết quả hồi quy Sprint 2 (khối 8) -->
## 2. Hồi quy Sprint 2 (`RegressionSprint2Test`, T36)

**Kết quả lần chạy:** 9 test, **9 xanh**, 0 lỗi, 0 thất bại, 0 bỏ qua. **Không phát hiện lỗi mới ở Sprint 2.**

Trọng tâm là SỰ NHẤT QUÁN SỐ NỢ. Hàm trợ giúp `assertDebtConsistent` được gọi sau mỗi thao tác tiền và khẳng định rằng năm đường tính nợ độc lập cho CÙNG một con số: (1) cột "Tổng còn nợ" của tìm hộ (`HouseholdSearchService`), (2) tổng còn lại của tổng quan khoản thu của hộ (`HouseholdFeeOverviewService`), (3) `PaymentService.totalOutstanding`, (4) tổng danh sách hộ chưa đóng của mọi khoản bắt buộc (`UnpaidHouseholdService`), (5) tổng còn lại của thống kê (`FeeStatisticsService.total`). Hàm được gọi 14 lần trong 9 test.

| Nhóm AC | Test | Điểm giao nhau Sprint 2 x Sprint 3 | Kết quả |
|---|---|---|---|
| AC-US16-01, 04 | `us16_new_fee_flows_into_statistics_and_search` | Khoản thu mới có mặt ở thống kê với số 0, tăng đúng 500.000 đ sau khi sinh khoản phải thu cho 5 hộ; trùng tên và kỳ (khác hoa thường, khoảng trắng) bị từ chối; nhất quán nợ | xanh |
| AC-US17-01, AC-US20-02 | `us17_price_change_does_not_touch_existing_receivables` | Đổi đơn giá không đổi thống kê, diễn giải khoản đã sinh; hộ mới sinh sau nhận đơn giá mới (50 m2 x 6.000 = 300.000 đ) | xanh |
| AC-US17-02, 03 | `us17_deactivated_fee_keeps_debt_consistent` | Khoản đã dùng không xóa được; ngừng áp dụng thì ra khỏi danh sách chọn nhưng vẫn ở thống kê; nợ đã phát sinh vẫn nhất quán ở cả năm đường trước, trong và sau khi ngừng / áp dụng lại | xanh |
| AC-US19-01, 02, 03 | `us19_generation_is_idempotent_and_area_edit_does_not_rewrite` | Sinh lần hai không nhân đôi (0 mới, 5 đã có); sửa diện tích hộ (72,5 thành 200 m2) không đổi số tiền, diễn giải, nợ của khoản đã sinh; tìm hộ hiện diện tích mới | xanh |
| AC-US21-02, 03 | `us21_voluntary_is_never_debt` | Đóng góp tự nguyện 75.000 đ không đổi nợ của hộ ở tìm hộ, `totalOutstanding`, danh sách chưa đóng, thống kê; báo cáo đóng góp cộng đúng (250.000 + 75.000) | xanh |
| AC-US22-01, 02, AC-US23-01, 02, 03 | `us22_payment_updates_every_view_and_overpay_changes_nothing` | Nộp vượt 1 đồng bị từ chối, số dòng thanh toán không đổi; nộp đủ phần còn lại thì "Đã đóng", hộ rời danh sách chưa đóng, đã thu của thống kê tăng đúng 225.000 đ; nộp thêm khi đã đóng đủ bị từ chối | xanh |
| AC-US25-01, 03 | `us25_receipt_follows_edit_and_cancel` | Biên lai thanh toán đã sửa hiện số mới; đã hủy có dấu "ĐÃ HỦY" kèm lý do; biên lai đóng góp tự nguyện ghi "tự nguyện" | xanh |
| AC-US26-01, 02, 04 | `us26_cancel_and_edit_keep_all_views_consistent` | Hủy một lần nộp thì nợ tăng đúng 100.000 đ; sửa giảm số tiền thì nợ tăng đúng và lịch sử giữ số cũ 200.000 đ; hủy đóng góp duy nhất của A-101 trừ đúng số tiền đó khỏi báo cáo đóng góp và đưa hộ ra khỏi danh sách; nhất quán nợ sau từng bước | xanh |
| AC-US41-03 | `us41_disabled_treasurer_keeps_history_and_can_return` | Vô hiệu hóa Thủ quỹ đã ghi thanh toán: người ghi trong lịch sử, biên lai, thống kê giữ nguyên; đăng nhập bị từ chối; kích hoạt lại thì ghi tiếp được | xanh |

**Phạm vi đã kiểm:** tạo / sửa đơn giá / ngừng áp dụng / xóa khoản thu, sinh khoản phải thu (lặp, hộ mới, sửa diện tích), diễn giải sau khi đổi giá và diện tích, đóng góp tự nguyện, ghi nhận thanh toán đủ và vượt, biên lai, sửa và hủy thanh toán, vô hiệu hóa tài khoản người ghi. Ở các nhóm này **không phát hiện lỗi**.
<!-- <<< [S3-T36] kết thúc -->

<!-- >>> [S3-T37] bắt đầu: kết quả hồi quy Sprint 3 và danh sách lỗi thật tổng hợp (khối 8) -->
## 3. Hồi quy Sprint 3 (`RegressionSprint3Test`, T37)

**Kết quả lần chạy:** 12 test, **12 xanh**, 0 lỗi, 0 thất bại, 0 bỏ qua. **Không phát hiện lỗi mới ở Sprint 3.**

| Nhóm AC | Test | Điểm giao nhau | Kết quả |
|---|---|---|---|
| AC-US38-01, 02 | `us38_restore_then_insert_into_every_table` | Sao lưu dữ liệu giàu (sửa, hủy, đổi đơn giá, tài khoản vô hiệu hóa), khôi phục vào ứng dụng TRỐNG: số bản ghi cả 11 bảng và MỌI số trên các màn hình (tìm hộ, tổng quan, tìm nhân khẩu, thống kê, chưa đóng, đóng góp) giống hệt trước khi sao lưu; khôi phục kết thúc phiên; tài khoản vô hiệu hóa vẫn bị vô hiệu hóa. Sau đó thêm bằng service vào 10 bảng (hộ, nhân khẩu, biến động, tạm trú, khoản thu, phiên bản đơn giá, khoản phải thu, thanh toán, lịch sử sửa, tài khoản) đều thành công và tăng đúng; sao lưu lần hai khôi phục lại y nguyên | xanh |
| AC-US38-02, 03 | `us38_restore_in_place_reverts_everything` | Khôi phục vào chính ứng dụng đã bị thay đổi (thêm hộ, thanh toán, hủy, đổi tên chủ hộ, vô hiệu hóa Thủ quỹ): không xác nhận thì không đổi gì và phiên giữ; xác nhận thì mọi màn hình về đúng lúc sao lưu, Thủ quỹ (vô hiệu hóa SAU sao lưu) hoạt động trở lại | xanh |
| AC-US38-03, 04 x AC-US35 | `us38_bad_files_and_roles` | Tệp không phải sao lưu, tệp không tồn tại bị từ chối bằng tiếng Việt, không lộ "Exception" hay "SQL", dữ liệu giữ nguyên; chưa đăng nhập và Thủ quỹ bị chặn cả ba hàm | xanh |
| AC-US35-01, 03 x AC-US38 | `us35_masking_survives_restore` | Số giấy tờ đầy đủ còn nguyên sau khôi phục (Quản trị thấy); Thủ quỹ vẫn chỉ thấy bản che ở hồ sơ, tìm nhân khẩu, chi tiết hộ, danh sách chung; Thủ quỹ không sửa được | xanh |
| AC-US35-02 | `us35_id_number_never_leaks_outside_resident_screens` | Lỗi nhập số giấy tờ sai không lặp lại số đã nhập; không tìm theo số giấy tờ; số không có trong biên lai và trong mọi bản chụp số liệu | xanh |
| AC-US27-01, 02 x AC-US28-01 | `us27_rename_is_reflected_on_every_screen` | Đổi tên chủ hộ (có chữ Đ) và số căn hộ: tìm hộ (có dấu, không dấu), tìm nhân khẩu, lịch sử thanh toán, biên lai, báo cáo đóng góp, hộ chưa đóng, tổng quan đều hiện tên mới; tên cũ không còn; nợ không đổi | xanh |
| AC-US27-04, AC-US28-01 | `us27_new_household_joins_lists_when_receivable_generated` | Hộ mới chưa có khoản phải thu: nợ 0, không vào danh sách chưa đóng; sinh khoản phải thu thì nợ đúng 75,5 x 7.000 và vào danh sách chưa đóng; nhân khẩu mới tìm thấy | xanh |
| AC-US29-01, 02, 03 | `us29_overview_and_history_follow_cancel_and_edit` | Hủy một lần nộp: dòng khoản thu "Đóng một phần", đã nộp 200.000, 1 lần hủy 100.000; tổng còn lại của tổng quan bằng cột nợ của tìm hộ; lịch sử có dòng hủy, chỉ gồm thanh toán của đúng hộ | xanh |
| AC-US31-01, 02, 03 x AC-US32-01 | `us31_us32_unpaid_and_statistics_agree_after_changes` | Sau nộp đủ, nộp rồi hủy, sửa: hộ chưa đóng đúng; khoản tự nguyện không có hộ nào; tổng phải thu và đã thu theo khoản thu = theo tháng = tổng; đã thu bằng tổng thanh toán còn hiệu lực | xanh |
| AC-US33-01, 02 | `us33_contribution_report_follows_payments` | Hộ góp 2 lần chỉ một dòng; hủy đóng góp đổi tổng ở báo cáo và thống kê cùng lúc; đợt chưa ai góp có thông báo, tổng 0; khoản bắt buộc bị từ chối ở báo cáo | xanh |
| AC-US39-01, 02 (khói) | `us39_medium_size_smoke` | 85 hộ, 80 nhân khẩu mới, 85 khoản phải thu: các màn hình tìm và thống kê đúng số lượng, xong trong vài giây. KHÔNG thay bài đo 500 hộ (`ResponseTimeTest`) | xanh |
| AC-US40 | `us40_vietnamese_messages_money_and_dates` | 10 lời gọi sai đi qua các màn hình mới và cũ: thông báo bằng tiếng Việt có dấu, không chứa "Exception", "SQL", "VND_HALF_UP", "null", "java."; tiền theo `Money.format` ("25.000 đ", "1.234.567 đ"); ngày biên lai dạng dd/MM/yyyy, không ISO; 13 kiểu liệt kê có nhãn tiếng Việt khác mã | xanh |

### 3.1 Danh sách lỗi thật tổng hợp (T35, T36, T37)

Một lỗi, tìm được ở T35 (mô tả đầy đủ ở mục 1.1). Lúc khối 8 **chưa sửa** (chỉ ghi nhận, theo BRIEF), test hành vi mong muốn đang `@Disabled`. **Đã sửa ở khối 9 (S3-T39), test đã bật và xanh** (mục 4).

| Mã | Mức | Task sửa | Tóm tắt |
|---|---|---|---|
| L-01 | Vừa | **S3-T39** (hộ, nhân khẩu), **ĐÃ SỬA ở khối 9** | Sửa ngày sinh nhân khẩu bỏ qua biến động và tạm trú / tạm vắng đã ghi, cho phép ngày sinh SAU ngày chuyển đến hoặc ngày bắt đầu tạm vắng |

Không có lỗi nào thuộc **S3-T40** (khoản thu, thanh toán): năm đường tính nợ nhất quán sau mọi thao tác thử (tạo, đổi giá, ngừng áp dụng, sinh, ghi, sửa, hủy, khôi phục). Không có lỗi nào thuộc **S3-T41** (tìm kiếm, thống kê); chỉ có quan sát O-05 bên dưới để PO quyết định.

### 3.2 Quan sát không phải lỗi mới (cần PO biết)

| Mã | Quan sát | Trạng thái |
|---|---|---|
| O-01 | Phiên đang mở KHÔNG bị kết thúc khi chính tài khoản đó bị vô hiệu hóa hoặc bị hạ vai trò. Đã thử: Quản trị tự vô hiệu hóa khi còn quản trị khác, vẫn gọi được `accounts.listDetailed()`; Quản trị tự hạ xuống Thủ quỹ, phiên đó vẫn là Quản trị và vẫn tạo được hộ cho tới khi đăng xuất | **Đã được ghi nhận là thiết kế từ Sprint 2** (Javadoc `AccountService.deactivate`: "Phiên đang mở của tài khoản đó chỉ kết thúc khi người đó đăng xuất"). Mỗi máy có phiên riêng trong bộ nhớ nên không thể thu hồi phiên của người khác qua CSDL. Không ghi là lỗi; nếu PO muốn chặt hơn (tự thao tác thì kết thúc phiên) thì sửa ở S3-T39 |
| O-02 | Hai đợt tạm trú / tạm vắng của cùng một nhân khẩu chồng lấn ngày vẫn được lưu | Chưa có quy tắc trong AC; PO quyết định |
| O-03 | Kỳ thu "13/2026" (tháng không tồn tại) tạo được; thống kê xếp vào nhóm "kỳ không theo tháng" | Kỳ là chữ tự do theo AC-US16; không gây lỗi; PO quyết định có chuẩn hóa kỳ |
| O-04 | Tệp sao lưu chứa số giấy tờ ĐẦY ĐỦ (người dùng Quản trị mới sao lưu được) | Đã ghi ở `Luu_Y_Cho_PO_S3.md` mục 7.4 |
| O-05 | Ô tìm của màn hình Hộ gia đình và Nhân khẩu (Sprint 1) so khớp khác màn hình tìm mới (Sprint 3): `households.search("A101")` trả 0 hộ (còn `"a-101"` trả 1: hoa thường đã khớp, chỉ dấu gạch lệch), `households.search("mau")` trả 0 hộ trong khi `householdSearch.search("mau")` trả 1 hộ (chủ hộ "Nguyễn Văn Mẫu"); `residents.listAll("mau")` trả 0 dòng, `"mẫu"` trả 3, `residentSearch.search("mau")` trả 3 | **Không phải lỗi**: không có AC nào của Sprint 1 yêu cầu bỏ dấu hay dấu gạch cho hai ô tìm cũ, và hai ô cũ vẫn đúng như đã nghiệm thu. Chỉ là hai màn hình cho kết quả khác nhau với cùng từ khóa. PO quyết định có thống nhất (nếu có thì dùng chung `SearchText` ở `HouseholdDao.search` và `ResidentService.listAll`, việc của S3-T41). **Khối 9 KHÔNG sửa O-05** (chờ PO, theo chỉ đạo); xem `Luu_Y_Cho_PO_S3.md` mục 9.6. Không có test tắt |

### 3.3 Giới hạn của hồi quy này

- Chỉ phủ tầng service trên H2 (chế độ MySQL); chưa chạy trên MySQL 8 thật; giao diện Swing không có test tự động (xem `Ket_Qua_Kiem_Thu_S3.md` về giao diện đã duyệt bằng đọc mã).
- Không thử đồng thời nhiều người dùng (đã có `WriteIsolationTest` và `ResponseTimeTest`).
- Các test tiền dùng dữ liệu trình diễn 5 hộ; cấu hình khác (nhiều đợt, nhiều năm) chưa thử.
- `us39_medium_size_smoke` chỉ là phép thử khói ở 85 hộ, không thay thế phép đo 500 hộ với 95% trong 3 giây.
<!-- <<< [S3-T37] kết thúc -->

<!-- >>> [S3-T39] bắt đầu: cập nhật hồi quy sau khối 9 (L-01 đã sửa) -->
## 4. Cập nhật sau khối 9: L-01 đã sửa (S3-T39)

**Kết quả chạy lại sau khi sửa:** `RegressionSprint1Test` 16 test, **16 xanh**, 0 lỗi, 0 thất bại, **0 bị tắt, 0 bỏ qua** (trước đây 15 xanh + 1 tắt). Không còn `@Disabled` nào trong thư mục test.

| Mục | Nội dung |
|---|---|
| Lỗi | **L-01** (mục 1.1): sửa ngày sinh nhân khẩu không so với biến động và tạm trú / tạm vắng đã ghi |
| Cách sửa | `ResidentService.update` kiểm trong CÙNG giao dịch: đọc `MovementDao.findByResident` và `TemporaryPeriodDao.findByResident`; nếu ngày sinh mới SAU ngày hiệu lực của một biến động, hoặc SAU ngày bắt đầu của một đợt tạm trú / tạm vắng, thì `ValidationException` ở trường `dateOfBirth`, thông báo nêu ngày đang cản và loại bản ghi (ví dụ "Ngày sinh không được sau ngày hiệu lực 01/10/2026 của biến động \"Chuyển đến\" đã ghi."); dữ liệu cũ giữ nguyên |
| Quy tắc biên | Ngày sinh BẰNG ngày hiệu lực vẫn hợp lệ (cùng quy tắc `MovementService.validate`, chỉ chặn "trước ngày sinh"); chỉ xét ngày BẮT ĐẦU của tạm trú / tạm vắng (như `TemporaryPeriodService.record`), không xét ngày kết thúc; không đổi ngày sinh thì mọi sửa khác vẫn qua |
| Test | `RegressionSprint1Test.l01_...` (ca cơ bản, đã bật) và `ResidentBirthDateGuardTest` (4 test mới: biên với biến động, biên với tạm trú / tạm vắng và nhiều bản ghi, gộp lỗi với trường khác và lỗi sai định dạng, người không bị ảnh hưởng và quyền Thủ quỹ) |
| Chưa làm | Không có ca "mất" / "tạm vắng sau ngày mất" (ngoài phạm vi L-01); O-05 (hai ô tìm cũ) chưa sửa, chờ PO |

**Lỗi do khối 9 tìm thêm:** không có lỗi mới ở hồi quy. Ở S3-T40 (khoản thu, thanh toán) KHÔNG có lỗi: chỉ thêm test bảo vệ `FeeLedgerGuardTest` (xem `Ket_Qua_Kiem_Thu_S3.md` mục khối 9). Các lỗi F-01..F-06 và quan sát O-x của sao lưu, thống kê (review Opus 5.5) được sửa ở S3-T41, mô tả ở `Ghi_Chu_Ma_S3.md` mục 10.
<!-- <<< [S3-T39] kết thúc -->
