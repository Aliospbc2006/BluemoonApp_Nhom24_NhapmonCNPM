# Ma trận vai trò – chức năng Sprint 3 – BẢN NHÁP, CHỜ PO XÁC NHẬN

> Đề xuất do người viết mã soạn. **Chưa được Product Owner (Thanh Tuấn) xác nhận.** File này bổ sung cho `Ma_Tran_Vai_Tro_S1.md` và `Ma_Tran_Vai_Tro_S2.md`
> (không sửa hai file đó). Các khối việc sau của Sprint 3 **nối thêm bảng của mình vào cuối file**, mỗi khối một phần có vùng đánh dấu riêng.

<!-- >>> [S3-T01][S3-T03] bắt đầu: ma trận quyền cho màn hình Tìm kiếm hộ (khối 1) -->
## Khối 1 – Tìm hộ gia đình (US-27)

**Không thêm quyền mới**: dùng lại `HOUSEHOLD_VIEW` và `FEE_VIEW` đã có trong `Permission` / `PermissionMatrix` (vùng `[S1-T45]`, `[S1-T47]`, không sửa).

| Chức năng | Quyền kiểm tra ở tầng service (`HouseholdSearchService`) | Quản trị hệ thống | Thủ quỹ |
|---|---|:-:|:-:|
| Xem tất cả hộ theo thứ tự số căn hộ (`listAll`) | `HOUSEHOLD_VIEW` và `FEE_VIEW` (có tổng số tiền còn nợ) | ✔ | ✔ |
| Tìm hộ theo số căn hộ / tên chủ hộ (`search`) | `HOUSEHOLD_VIEW` và `FEE_VIEW` | ✔ | ✔ |
| Mở màn hình Tìm kiếm trên menu | `HOUSEHOLD_VIEW` (giao diện chỉ ẩn / hiện menu) | ✔ | ✔ |

Ghi chú thực thi:

- Quyền được kiểm tra **ở tầng service** (`SessionContext.require`); giao diện (`MainFrame`) chỉ ẩn menu Tìm kiếm với người không có `HOUSEHOLD_VIEW`.
  Chưa đăng nhập thì ném `AuthenticationRequiredException` (có test `HouseholdSearchTest.search_requires_login_and_household_view`).
- `FEE_VIEW` cần thêm vì mỗi dòng kết quả có số tiền còn nợ (dữ liệu khoản thu). Hiện cả hai vai trò có cả hai quyền nên chưa thể tạo vai trò "có `HOUSEHOLD_VIEW` mà thiếu `FEE_VIEW`" để thử trong test; nhánh này được bảo vệ bằng mã nhưng chưa có test riêng. Nếu PO tách vai trò, cần thêm test (xem `Luu_Y_Cho_PO_S3.md` mục 1.5).
- Đây là **đề xuất**: người dùng nghiệp vụ trong US-27 là "thủ quỹ"; Quản trị hệ thống cũng được tìm hộ (OQ-04 chưa chốt).
<!-- <<< [S3-T01][S3-T03] kết thúc -->

<!-- >>> [S3-T05][S3-T06] bắt đầu: ma trận quyền cho màn hình khoản thu và lịch sử thanh toán của hộ (khối 2) -->
## Khối 2 – Khoản thu và lịch sử thanh toán của một hộ (US-29)

**Không thêm quyền mới**: dùng lại `HOUSEHOLD_VIEW` và `FEE_VIEW`.

| Chức năng | Quyền kiểm tra ở tầng service (`HouseholdFeeOverviewService`) | Quản trị hệ thống | Thủ quỹ |
|---|---|:-:|:-:|
| Xem tổng quan khoản thu của một hộ (`overview`) | `HOUSEHOLD_VIEW` và `FEE_VIEW` | ✔ | ✔ |
| Xem lịch sử thanh toán của một hộ (`paymentHistory`) | `HOUSEHOLD_VIEW` và `FEE_VIEW` | ✔ | ✔ |
| Mở hộp thoại từ nút "Khoản thu và thanh toán" ở màn hình Tìm kiếm | `HOUSEHOLD_VIEW` (menu Tìm kiếm); việc chặn thật ở service | ✔ | ✔ |

Ghi chú: các hàm `PaymentService` mà service này gọi lại (`balancesOfHousehold`, `history`, `revisions`) tự kiểm tra `FEE_VIEW`. Chưa đăng nhập ném `AuthenticationRequiredException` (có test `HouseholdFeeOverviewTest.access_requires_login_and_existing_household`).
Màn hình chỉ xem, không có nút sửa / hủy thanh toán nên không cần `PAYMENT_RECORD`. Chưa có vai trò "có `HOUSEHOLD_VIEW` mà thiếu `FEE_VIEW`" để test riêng (như khối 1).
<!-- <<< [S3-T05][S3-T06] kết thúc -->

<!-- >>> [S3-T09][S3-T10] bắt đầu: ma trận quyền cho màn hình Hộ chưa đóng (khối 3a) -->
## Khối 3a – Hộ chưa đóng (US-31)

**Không thêm quyền mới**: dùng lại `HOUSEHOLD_VIEW` và `FEE_VIEW`.

| Chức năng | Quyền kiểm tra ở tầng service (`UnpaidHouseholdService`) | Quản trị hệ thống | Thủ quỹ |
|---|---|:-:|:-:|
| Xem danh sách hộ chưa đóng của một khoản thu và kỳ (`list`) | `HOUSEHOLD_VIEW` và `FEE_VIEW` | ✔ | ✔ |
| Mở màn hình "Hộ chưa đóng" trên menu | `HOUSEHOLD_VIEW` và `FEE_VIEW` (giao diện chỉ ẩn / hiện menu) | ✔ | ✔ |

Ghi chú: chưa đăng nhập ném `AuthenticationRequiredException` (có test `UnpaidHouseholdTest.access_requires_login_and_existing_fee`). Màn hình chỉ xem. Chưa có vai trò "có `HOUSEHOLD_VIEW` mà thiếu `FEE_VIEW`" để thử riêng (như khối 1).
<!-- <<< [S3-T09][S3-T10] kết thúc -->

<!-- >>> [S3-T12][S3-T13] bắt đầu: ma trận quyền cho thống kê thu phí (khối 3b), thêm quyền REPORT_VIEW -->
## Khối 3b – Thống kê thu phí (US-32)

**Thêm quyền mới `REPORT_VIEW`** ("Xem thống kê thu phí") — ĐỀ XUẤT, chờ PO (xem `Luu_Y_Cho_PO_S3.md` mục 4.1). Khai báo ở `Permission` (vùng `[S3-T12]`), cấp cho Thủ quỹ ở `PermissionMatrix` (khối `static` `[S3-T12]`, Quản trị đã có mọi quyền).

| Chức năng | Quyền kiểm tra ở tầng service (`FeeStatisticsService`) | Quản trị hệ thống | Thủ quỹ |
|---|---|:-:|:-:|
| Thống kê theo khoản thu và kỳ (`byFee`, `forFee`) | `REPORT_VIEW` và `FEE_VIEW` | ✔ | ✔ |
| Thống kê theo tháng (`byMonth`, `forMonth`) | `REPORT_VIEW` và `FEE_VIEW` | ✔ | ✔ |
| Tổng cộng (`total`) | `REPORT_VIEW` và `FEE_VIEW` | ✔ | ✔ |
| Mở màn hình "Thống kê" trên menu | `REPORT_VIEW` (giao diện chỉ ẩn / hiện menu) | ✔ | ✔ |

Ghi chú: chưa đăng nhập ném `AuthenticationRequiredException` (có test `FeeStatisticsTest.access_requires_login_and_report_view`, cùng kiểm tra ô Quản trị và Thủ quỹ của `REPORT_VIEW` trong ma trận; ô cấm cho mọi quyền khác của Thủ quỹ vẫn do `PermissionTest.ac_us05_matrix_every_cell` kiểm).
Hiện không có vai trò nào thiếu `REPORT_VIEW` nên nhánh từ chối (`AccessDeniedException`) của service chưa có test riêng; việc duyệt mọi quyền x mọi vai trò x hàm service công khai là S3-T38.
<!-- <<< [S3-T12][S3-T13] kết thúc -->

<!-- >>> [S3-T16][S3-T17][S3-T19][S3-T20] bắt đầu: ma trận quyền cho thống kê đợt đóng góp (US-33) và tìm nhân khẩu (US-28), khối 4 -->
## Khối 4 – Đợt đóng góp tự nguyện (US-33) và tìm nhân khẩu (US-28)

**Không thêm quyền mới**: dùng lại `REPORT_VIEW` (khối 3b), `FEE_VIEW` và `RESIDENT_VIEW` (vùng `[S1-T45]`, `[S1-T47]`, không sửa).

| Chức năng | Quyền kiểm tra ở tầng service | Quản trị hệ thống | Thủ quỹ |
|---|---|:-:|:-:|
| Danh sách đợt đóng góp kèm tổng (`ContributionStatisticsService.periods`) | `REPORT_VIEW` và `FEE_VIEW` | ✔ | ✔ |
| Tổng và danh sách hộ đóng góp của một đợt (`ContributionStatisticsService.forFee`) | `REPORT_VIEW` và `FEE_VIEW` | ✔ | ✔ |
| Mở màn hình "Đóng góp tự nguyện" trên menu | `REPORT_VIEW` (giao diện chỉ ẩn / hiện menu) | ✔ | ✔ |
| Tìm nhân khẩu theo họ tên / thông tin cơ bản (`ResidentSearchService.search`) | `RESIDENT_VIEW` | ✔ | ✔ |
| Mở màn hình "Tìm nhân khẩu" trên menu | `RESIDENT_VIEW` (giao diện chỉ ẩn / hiện menu) | ✔ | ✔ |
| Nút "Chi tiết hộ" ở màn hình Tìm nhân khẩu | `HOUSEHOLD_VIEW` (giao diện ẩn nút; hộp thoại gọi lại service chi tiết hộ tự kiểm quyền) | ✔ | ✔ |

Ghi chú:
- Chưa đăng nhập ném `AuthenticationRequiredException` (có test `ContributionStatisticsTest.access_requires_login_and_voluntary_fee` và `ResidentSearchTest.access_requires_login_and_resident_view`; cùng kiểm tra ô Quản trị / Thủ quỹ của `REPORT_VIEW` và `RESIDENT_VIEW` trong ma trận).
- Hiện không có vai trò nào thiếu các quyền trên nên nhánh từ chối (`AccessDeniedException`) chưa có test riêng; việc duyệt mọi quyền x mọi vai trò x hàm service công khai là S3-T38.
- Kết quả tìm nhân khẩu kèm số căn hộ và tên chủ hộ chỉ với `RESIDENT_VIEW` (xem `Luu_Y_Cho_PO_S3.md` mục 5.7). **Số giấy tờ trong kết quả tìm kiếm chưa được che** ở khối này; `ID_VIEW_FULL` (chỉ Quản trị xem đầy đủ) và việc che số là S3-T26 / T27, sẽ cập nhật ma trận ở đó.
<!-- <<< [S3-T16][S3-T17][S3-T19][S3-T20] kết thúc -->

<!-- >>> [S3-T22][S3-T24] bắt đầu: ma trận quyền cho sao lưu và khôi phục dữ liệu (khối 5), thêm quyền BACKUP_RESTORE -->
## Khối 5 – Sao lưu và khôi phục dữ liệu (US-38)

**Thêm quyền mới `BACKUP_RESTORE`** ("Sao lưu và khôi phục dữ liệu") — ĐỀ XUẤT, chờ PO (xem `Luu_Y_Cho_PO_S3.md` mục 6.3). Khai báo ở `Permission` (vùng `[S3-T22]`). `PermissionMatrix` **không phải sửa mã**: Quản trị đã có mọi quyền (`EnumSet.allOf`), Thủ quỹ không được liệt kê quyền này nên bị cấm.

| Chức năng | Quyền kiểm tra ở tầng service (`BackupService`) | Quản trị hệ thống | Thủ quỹ |
|---|---|:-:|:-:|
| Sao lưu toàn bộ dữ liệu bằng một thao tác (`backup`) | `BACKUP_RESTORE` | ✔ | ✘ |
| Xem trước tệp sao lưu (`preview`) | `BACKUP_RESTORE` | ✔ | ✘ |
| Khôi phục từ tệp sao lưu (`restore`) | `BACKUP_RESTORE` (và phải xác nhận: `confirmed = true`) | ✔ | ✘ |
| Mục menu "Sao lưu dữ liệu..." và "Khôi phục dữ liệu..." trong menu Hệ thống | `BACKUP_RESTORE` (giao diện chỉ ẩn / hiện mục) | ✔ | không hiện |
| Sao lưu tự động theo lịch (`BackupScheduler`) | **Không theo phiên**: tác vụ hệ thống, bật bằng cấu hình `backup.schedule` trong file cục bộ | (không có người dùng) | (không có người dùng) |

Ghi chú:
- Chưa đăng nhập ném `AuthenticationRequiredException`, Thủ quỹ ném `AccessDeniedException` (test `BackupRestoreTest.ac_us38_04_only_admin_can_back_up_and_restore` kiểm cả ba hàm, kiểm Thủ quỹ không tạo được tệp và không đổi được dữ liệu; test này đồng thời kiểm ô Quản trị / Thủ quỹ của `BACKUP_RESTORE` trong ma trận). Ô cấm của Thủ quỹ còn do `PermissionTest.ac_us05_matrix_every_cell` kiểm (tập mong đợi của Thủ quỹ không có quyền này).
- **Ngoại lệ duy nhất của quy tắc "mọi hàm service kiểm quyền":** `BackupService.writeBackup` (không công khai, cùng gói) không kiểm phiên vì chỉ `BackupScheduler` gọi, trong lúc ứng dụng mở nhưng chưa ai đăng nhập. Test `BackupSchedulerTest.scheduled_backup_is_a_system_job_while_manual_backup_still_needs_the_permission` ghi nhận ranh giới này. Khối kiểm tra quyền toàn diện (S3-T38) cần duyệt hàm công khai `BackupScheduler.start / stop` (không đụng dữ liệu) và nhớ hàm `writeBackup` KHÔNG được mở rộng thành công khai.
- Khôi phục kết thúc phiên đăng nhập hiện tại (xem `Luu_Y_Cho_PO_S3.md` mục 6.4).
<!-- <<< [S3-T22][S3-T24] kết thúc -->

<!-- >>> [S3-T26][S3-T27] bắt đầu: ma trận quyền cho che số giấy tờ (khối 6), thêm quyền ID_VIEW_FULL -->
## Khối 6 – Che số giấy tờ tùy thân (US-35)

**Thêm quyền mới `ID_VIEW_FULL`** ("Xem đầy đủ số giấy tờ tùy thân") — ĐỀ XUẤT, chờ PO (xem `Luu_Y_Cho_PO_S3.md` mục 7.3). Khai báo ở `Permission` (vùng `[S3-T27]`). `PermissionMatrix` **không phải sửa mã**: Quản trị đã có mọi quyền (`EnumSet.allOf`), Thủ quỹ không được liệt kê quyền này nên bị cấm. `PermissionTest.ac_us05_matrix_every_cell` tự đúng vì tập `TREASURER_ALLOWED` không có quyền này.

| Chức năng | Quyền kiểm tra ở tầng service | Quản trị hệ thống | Thủ quỹ |
|---|---|:-:|:-:|
| Xem số giấy tờ trong danh sách nhân khẩu, nhân khẩu của hộ, chi tiết hộ (`ResidentService.listAll`, `listByHousehold`, `HouseholdService.getDetail`) | `RESIDENT_VIEW` (chi tiết hộ: `HOUSEHOLD_VIEW`); **luôn bản che** | che | che |
| Xem số giấy tờ trong kết quả tìm nhân khẩu (`ResidentSearchService.search`) | `RESIDENT_VIEW`; **luôn bản che** | che | che |
| Mở hồ sơ một nhân khẩu, xem **số đầy đủ** (`ResidentService.get`) | `RESIDENT_VIEW` để mở; `ID_VIEW_FULL` để nhận số đầy đủ (không có thì nhận bản che) | ✔ đầy đủ | ✘ bản che |
| Nút "Xem số giấy tờ" (kèm xác nhận) ở màn hình Nhân khẩu và Chi tiết hộ | `ID_VIEW_FULL` (giao diện chỉ ẩn / hiện nút; số lấy từ `get` nên service chặn thật) | ✔ | không hiện |
| Số giấy tờ trong form sửa nhân khẩu | `RESIDENT_EDIT` để sửa (Quản trị); số lấy từ `get`: đầy đủ nếu có `ID_VIEW_FULL`, nếu không ô chỉ đọc (bản che) | ✔ đầy đủ | (không có `RESIDENT_EDIT`) |
| Xuất dữ liệu cá nhân: hiện chỉ có sao lưu (`BackupService`) | `BACKUP_RESTORE` (khối 5); tệp chứa số đầy đủ | ✔ | ✘ bị từ chối |

Ghi chú:
- Chưa đăng nhập ném `AuthenticationRequiredException` cho `get` và mọi danh sách (test `IdNumberMaskTest.ac_us35_02_role_without_permission_never_gets_full_number`). Thủ quỹ gọi thẳng `ResidentService.get` nhận bản che (cùng test); Quản trị nhận đầy đủ (`ac_us35_03_admin_sees_full_number_in_profile`); Thủ quỹ sao lưu bị `AccessDeniedException` và không tạo tệp (`ac_us35_02_export_is_refused_for_role_without_permission`).
- Chỉ có hai vai trò; chưa có vai trò "có `RESIDENT_VIEW` mà thiếu `ID_VIEW_FULL` và có `RESIDENT_EDIT`" nên nhánh form chỉ đọc chỉ được kiểm ở tầng service (`keepStoredIdNumber`). Việc duyệt mọi quyền x mọi vai trò x hàm service công khai là S3-T38 (cần thêm `ResidentService.get` vào danh sách duyệt: kết quả phụ thuộc quyền `ID_VIEW_FULL`, không chỉ có / không có quyền gọi).
<!-- <<< [S3-T26][S3-T27] kết thúc -->


