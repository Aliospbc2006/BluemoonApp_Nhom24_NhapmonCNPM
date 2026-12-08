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


