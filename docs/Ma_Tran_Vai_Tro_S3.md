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

<!-- >>> [S3-T38] bắt đầu: ma trận vai trò hợp nhất Sprint 1 + 2 + 3, kèm cột "hàm service kiểm quyền" (khối 8) -->
## Khối 8 – Ma trận hợp nhất S1 + S2 + S3 (rà soát phân quyền, T38)

Bảng này gộp MỌI chức năng của ba sprint, một dòng một nhóm hàm service, và là kết quả rà soát bằng cách **đọc mã và gọi thật** (`PermissionAuditTest`, 10 test). Không thay thế `Ma_Tran_Vai_Tro_S1.md` và `Ma_Tran_Vai_Tro_S2.md`; khi lệch nhau thì bảng này đúng với mã hiện tại. Vẫn là **bản nháp chờ PO xác nhận** (như các khối trước).

**Quy tắc đã kiểm:** chưa đăng nhập thì `AuthenticationRequiredException`; có đăng nhập nhưng thiếu một quyền cần thiết thì `AccessDeniedException`; kiểm quyền nằm ở dòng đầu của hàm service (`context.require(Permission.X)`), giao diện chỉ ẩn / hiện thêm. Cột "Hàm service kiểm quyền" ghi hàm nào đòi quyền nào (đã đọc trong mã, và `PermissionAuditTest` gọi từng hàm với ba trạng thái để xác nhận).

### 8.1 Bảng hợp nhất

| Chức năng | Hàm service kiểm quyền | Quyền cần (tầng service) | Quản trị | Thủ quỹ | Giao diện (menu / nút) |
|---|---|---|:-:|:-:|---|
| Đăng nhập, đăng xuất | `AuthService.login`, `logout` | **không kiểm quyền** (chạy khi chưa có phiên) | ✔ | ✔ | màn hình đăng nhập; mục Đăng xuất |
| Đổi mật khẩu của chính mình | `AuthService.changePassword` | chỉ cần đăng nhập | ✔ | ✔ | Hệ thống > Đổi mật khẩu (luôn hiện) |
| Xem danh sách tài khoản | `AccountService.list`, `listDetailed` | `ACCOUNT_MANAGE` | ✔ | ✘ | Hệ thống > Quản lý tài khoản (ẩn với Thủ quỹ) |
| Tạo tài khoản, đổi vai trò, vô hiệu hóa, kích hoạt lại, đặt lại mật khẩu | `AccountService.create`, `assignRole`, `deactivate`, `reactivate`, `resetPassword` | `ACCOUNT_MANAGE` | ✔ | ✘ | nút trong hộp thoại Quản lý tài khoản |
| Tìm, xem hộ, chi tiết hộ | `HouseholdService.search`, `get`, `getDetail` | `HOUSEHOLD_VIEW` | ✔ | ✔ | menu Hộ gia đình; nút Chi tiết |
| Thêm, sửa hộ | `HouseholdService.create`, `update` | `HOUSEHOLD_EDIT` | ✔ | ✘ | nút Thêm hộ, Sửa (ẩn với Thủ quỹ) |
| Danh sách nhân khẩu, nhân khẩu của hộ, hồ sơ nhân khẩu | `ResidentService.listAll`, `listByHousehold`, `get` | `RESIDENT_VIEW` (số giấy tờ đầy đủ chỉ khi có thêm `ID_VIEW_FULL`, nếu không nhận bản che) | ✔ (đầy đủ ở `get`) | ✔ (luôn bản che) | menu Nhân khẩu; nút Xem số giấy tờ chỉ hiện với `ID_VIEW_FULL` |
| Thêm, sửa nhân khẩu | `ResidentService.add`, `update` | `RESIDENT_EDIT` | ✔ | ✘ | nút Thêm nhân khẩu, Sửa |
| Ghi biến động cho nhân khẩu đã có | `MovementService.record` | `MOVEMENT_RECORD` | ✔ | ✘ | nút Ghi biến động |
| Thêm người mới bằng chuyển đến / sinh | `MovementService.recordArrival` | `MOVEMENT_RECORD` **và** `RESIDENT_EDIT` | ✔ | ✘ | nút Chuyển đến / sinh (hiện khi có cả hai quyền) |
| Xem lịch sử biến động | `MovementService.history` | `RESIDENT_VIEW` | ✔ | ✔ | nút Xem lịch sử |
| Ghi tạm trú / tạm vắng | `TemporaryPeriodService.record` | `TEMP_PERIOD_RECORD` | ✔ | ✘ | nút Tạm trú / tạm vắng |
| Xem các đợt tạm trú / tạm vắng | `TemporaryPeriodService.list` | `RESIDENT_VIEW` | ✔ | ✔ | trong chi tiết hộ |
| Tạo khoản thu | `FeeService.create` | `FEE_EDIT` | ✔ | ✘ | nút Thêm khoản thu |
| Sửa khoản thu (hạn nộp; đổi đơn giá) | `FeeService.update` | `FEE_EDIT`; **đổi đơn giá cần thêm `PRICE_EDIT`** (kiểm có điều kiện khi đơn giá thật sự đổi) | ✔ | ✘ | nút Sửa; ô đơn giá chỉ bật khi có `PRICE_EDIT` |
| Ngừng áp dụng, áp dụng lại, xóa khoản thu | `FeeService.deactivate`, `reactivate`, `delete` | `FEE_EDIT` | ✔ | ✘ | nút tương ứng ở màn hình Khoản thu |
| Xem khoản thu, danh sách chọn, giá hiện hành, lịch sử giá | `FeeService.list`, `listSelectable`, `get`, `currentUnitPrice(long)`, `priceHistory` | `FEE_VIEW` | ✔ | ✔ | menu Khoản thu |
| Sinh khoản phải thu | `ReceivableService.generate` | `FEE_EDIT` | ✔ | ✘ | nút Sinh khoản phải thu (ẩn với Thủ quỹ) |
| Xem khoản phải thu, diễn giải cách tính | `ReceivableService.listByFee`, `listByHousehold`, `find`, `get`, `explain` | `FEE_VIEW` | ✔ | ✔ | menu Khoản phải thu; nút Xem cách tính |
| Ghi nhận thanh toán, gợi ý số tiền | `PaymentService.record`, `suggestForm` | `PAYMENT_RECORD` | ✔ | ✔ | menu Thanh toán; nút Ghi nhận thanh toán |
| Sửa, hủy thanh toán, in biên lai | `PaymentService.edit`, `cancel`, `receipt` | `PAYMENT_RECORD` | ✔ | ✔ | menu Lịch sử thanh toán; nút Sửa, Hủy, Biên lai |
| Xem số dư, danh sách thanh toán, nợ, lịch sử thay đổi | `PaymentService.balanceOf`, `balancesOfHousehold`, `balancesOfFee`, `history`, `get`, `outstandingDues`, `totalOutstanding`, `revisions`, `revisionsOf` | `FEE_VIEW` | ✔ | ✔ | menu Thanh toán, Lịch sử thanh toán; nút Lịch sử thay đổi |
| Tìm hộ kèm tổng nợ | `HouseholdSearchService.listAll`, `search` | `HOUSEHOLD_VIEW` | ✔ | ✔ | menu Tìm kiếm |
| Khoản thu và lịch sử thanh toán của một hộ | `HouseholdFeeOverviewService.overview`, `paymentHistory` | `HOUSEHOLD_VIEW` **và** `FEE_VIEW` | ✔ | ✔ | nút Khoản thu và thanh toán (màn hình Tìm kiếm; **từ T38 chỉ hiện khi có `FEE_VIEW`**) |
| Hộ chưa đóng của một khoản thu | `UnpaidHouseholdService.list` | `HOUSEHOLD_VIEW` **và** `FEE_VIEW` | ✔ | ✔ | menu Hộ chưa đóng (cần cả hai quyền) |
| Thống kê thu phí | `FeeStatisticsService.byFee`, `forFee`, `total`, `byMonth`, `forMonth` | `REPORT_VIEW` **và** `FEE_VIEW` | ✔ | ✔ | menu Thống kê (**từ T38 cần cả hai quyền**) |
| Thống kê đợt đóng góp tự nguyện | `ContributionStatisticsService.periods`, `forFee` | `REPORT_VIEW` **và** `FEE_VIEW` | ✔ | ✔ | menu Đóng góp tự nguyện (**từ T38 cần cả hai quyền**) |
| Tìm nhân khẩu | `ResidentSearchService.search` | `RESIDENT_VIEW` (kết quả luôn bản che) | ✔ | ✔ | menu Tìm nhân khẩu |
| Sao lưu, xem trước, khôi phục | `BackupService.backup`, `preview`, `restore` | `BACKUP_RESTORE` (khôi phục thêm `confirmed = true`) | ✔ | ✘ | Hệ thống > Sao lưu dữ liệu, Khôi phục dữ liệu |
| Xem trước chi tiết (có danh sách tài khoản trong tệp) | `BackupService.previewDetails` (hàm MỚI của khối 9, S3-T41) | `BACKUP_RESTORE` | ✔ | ✘ | hộp thoại Khôi phục dữ liệu (thay cho `preview`) |
| Sao lưu tự động theo lịch | `BackupService.writeBackup` (không công khai, chỉ `BackupScheduler` gọi) | **ngoại lệ có chủ đích**: không theo phiên | (hệ thống) | (hệ thống) | không có (cấu hình `backup.schedule`) |

**Hàm công khai nhận `java.sql.Connection` (nội bộ, không tự kiểm quyền, không có đường gọi từ giao diện):** `FeeService.requireActive`, `currentUnitPrice(Connection, long)`, `latestUnitPrice`, `unitPriceAt`, `PaymentService.balanceOfReceivable`. Chúng chỉ được các service đã kiểm quyền gọi trong giao dịch của mình; test `internal_functions_are_unreachable_from_the_ui` kiểm Frontend không gọi chúng và kiểm `writeBackup` không công khai.

### 8.2 Quyền theo vai trò (14 quyền)

| Quyền | Quản trị | Thủ quỹ | Dùng ở các hàm |
|---|:-:|:-:|---|
| `HOUSEHOLD_VIEW` | ✔ | ✔ | tìm, xem hộ; tìm hộ; tổng quan khoản thu của hộ; hộ chưa đóng |
| `HOUSEHOLD_EDIT` | ✔ | ✘ | thêm, sửa hộ |
| `RESIDENT_VIEW` | ✔ | ✔ | nhân khẩu, lịch sử biến động, tạm trú, tìm nhân khẩu |
| `RESIDENT_EDIT` | ✔ | ✘ | thêm, sửa nhân khẩu; thêm người mới bằng chuyển đến |
| `MOVEMENT_RECORD` | ✔ | ✘ | ghi biến động; chuyển đến / sinh |
| `TEMP_PERIOD_RECORD` | ✔ | ✘ | tạm trú / tạm vắng |
| `FEE_VIEW` | ✔ | ✔ | khoản thu, khoản phải thu, số dư, danh sách thanh toán, và cùng với quyền khác ở tổng quan hộ, hộ chưa đóng, thống kê, đóng góp |
| `FEE_EDIT` | ✔ | ✘ | tạo, sửa, ngừng, xóa khoản thu; sinh khoản phải thu |
| `PRICE_EDIT` | ✔ | ✘ | đổi đơn giá (kiểm có điều kiện trong `FeeService.update`) |
| `PAYMENT_RECORD` | ✔ | ✔ | ghi nhận, sửa, hủy thanh toán, biên lai, gợi ý số tiền |
| `REPORT_VIEW` | ✔ | ✔ | thống kê thu phí, thống kê đóng góp |
| `BACKUP_RESTORE` | ✔ | ✘ | sao lưu, xem trước, khôi phục |
| `ID_VIEW_FULL` | ✔ | ✘ | nhận số giấy tờ đầy đủ ở `ResidentService.get` |
| `ACCOUNT_MANAGE` | ✔ | ✘ | mọi hàm của `AccountService` |

### 8.3 Điểm lệch giữa giao diện và service đã tìm thấy và sửa (T38)

Ba chỗ giao diện đòi QUYỀN ÍT HƠN service. Với hai vai trò hiện có không ai gặp được (Thủ quỹ có cả hai quyền), nên chỉ là **lệch tiềm ẩn**, nhưng sẽ lộ ngay khi có vai trò thứ ba (ví dụ "chỉ xem báo cáo"): menu hiện, bấm vào thì nhận thông báo "không có quyền". Dịch vụ vẫn chặn đúng (không lộ dữ liệu); sửa để giao diện hiện đúng điều service cho phép.

| Chỗ lệch | Trước | Sau (đã sửa) |
|---|---|---|
| Menu Thống kê (`MainFrame`, vùng `[S3-T13]`) | `REPORT_VIEW` | `REPORT_VIEW` và `FEE_VIEW` (khớp `FeeStatisticsService.requireAccess`) |
| Menu Đóng góp tự nguyện (`MainFrame`, vùng `[S3-T17]`) | `REPORT_VIEW` | `REPORT_VIEW` và `FEE_VIEW` (khớp `ContributionStatisticsService.requireAccess`) |
| Nút Khoản thu và thanh toán ở màn hình Tìm kiếm (`HouseholdSearchPanel`, vùng `[S3-T06]`) | luôn hiện (cần `HOUSEHOLD_VIEW` của màn hình) | hiện khi có `FEE_VIEW` (khớp `HouseholdFeeOverviewService`, cần cả hai) |

Ba sửa này nằm TRONG vùng của task S3 cũ (sửa tại chỗ, kèm chú thích "Rà soát S3-T38" ở cuối dòng) vì tách vùng sẽ để lỗ hổng khi dựng lại lịch sử commit; xem `Ghi_Chu_Ma_S3.md` mục 9. Test `menu_conditions_match_the_services_each_screen_uses` đọc `MainFrame.java` và so từng menu với quyền của các hàm service mà màn hình tải khi mở; thử lùi một dòng đã làm test đỏ.

### 8.4 Phạm vi và giới hạn của cuộc rà soát

- **Đã phủ:** 69 hàm service công khai lúc khối 8 (khối 9 thêm `BackupService.previewDetails` nên nay **70 hàm**, 70 mục trong bảng quyền của test) gọi với ba trạng thái (chưa đăng nhập, Thủ quỹ, Quản trị); danh sách hàm lấy bằng phản chiếu từ `AppContext` nên hàm mới ở sprint sau mà chưa rà quyền làm test đỏ; 11 menu chức năng và 3 mục menu Hệ thống; quyền gắn với nút / ô nhập ở 10 tệp giao diện (so với danh sách đã rà, thêm một điều kiện quyền mới làm test đỏ).
- **Quản trị có MỌI quyền** nên hai quyền mà Thủ quỹ cùng có (ví dụ `FEE_VIEW` và `REPORT_VIEW`) không phân biệt được bằng cách gọi thật: nếu một hàm đòi nhầm `FEE_VIEW` thay `REPORT_VIEW` thì không test nào đỏ. Phần này được kiểm bằng đọc mã (cột "Quyền cần" ở trên) và bằng bảng viết tay trong test. Khi thêm vai trò thứ ba có quyền lẻ, hãy thêm vai trò đó vào `PermissionAuditTest` để phân biệt được từng quyền.
- **Hàm có kiểm quyền có điều kiện** (`FeeService.update` cần `PRICE_EDIT` chỉ khi đơn giá đổi) chỉ được test gọi thật ở nhánh `FEE_EDIT`. Nhánh `PRICE_EDIT` chưa gọi thật được vì chưa có vai trò nào có `FEE_EDIT` mà thiếu `PRICE_EDIT` (Quản trị có cả hai, Thủ quỹ không có `FEE_EDIT`); hiện chỉ ma trận được kiểm (`FeeEditTest`, mục "Quyền").
- **Số giấy tờ đầy đủ** (`ID_VIEW_FULL`) kiểm bằng test riêng `id_view_full_is_enforced_in_service` vì quyền này quyết định NỘI DUNG chứ không quyết định việc gọi được hay không.
- **Giao diện Swing không có test tự động**: phần so menu và nút dựa trên đọc văn bản mã nguồn bằng biểu thức chính quy, không chạy giao diện thật.
- Một vai trò không có `HOUSEHOLD_VIEW` mở màn hình đầu tiên là "stats" (`show("stats")` trong `MainFrame`); nếu vai trò đó cũng không có quyền thống kê thì lời gọi không làm gì (không lỗi). Chưa xảy ra với hai vai trò hiện có.
<!-- <<< [S3-T38] kết thúc -->

<!-- >>> [S3-T41] bắt đầu: ma trận quyền, bổ sung khối 9 (hàm mới và hàm tĩnh không kiểm quyền) -->
### 8.5 Bổ sung của khối 9 (S3-T41)

| Hàm | Quyền | Ghi chú |
|---|---|---|
| `BackupService.previewDetails(Path)` (công khai, MỚI) | `BACKUP_RESTORE`: Quản trị được, Thủ quỹ bị `AccessDeniedException`, chưa đăng nhập bị `AuthenticationRequiredException` | Một dòng trong bảng 8.1 (dòng "Xem trước chi tiết") và một mục trong `PermissionAuditTest.REQUIRED`; trả `BackupPreview` gồm tóm tắt và danh sách tài khoản trong tệp (tên đăng nhập, vai trò, trạng thái; KHÔNG có mã băm mật khẩu) |
| `FeeStatisticsService.monthsOf(List)`, `totalOf(List)` (công khai, TĨNH) | không kiểm quyền | Hàm thuần tính từ danh sách `byFee()` mà người gọi đã lấy qua hàm có kiểm quyền; không đọc dữ liệu, không phải hàm của phiên nên bộ phản chiếu của `PermissionAuditTest` (chỉ xét hàm KHÔNG tĩnh) không xét |
| `BackupScheduler.warningAt`, `warning` | không có phiên | `BackupScheduler` không nằm trong `AppContext`, không phải hàm service; chỉ trả chữ cảnh báo chung, không lộ dữ liệu. Giao diện chỉ hiện cảnh báo cho người có `BACKUP_RESTORE` (`MainFrame.watchBackupWarning`) |
| `ResidentService.update` | `RESIDENT_EDIT` (không đổi) | Khối 9 thêm kiểm ngày sinh (L-01) nhưng không đổi quyền |
<!-- <<< [S3-T41] kết thúc -->
