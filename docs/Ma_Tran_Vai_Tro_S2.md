# Ma trận vai trò – chức năng Sprint 2 – BẢN NHÁP, CHỜ PO XÁC NHẬN

> Đề xuất do người viết mã soạn. **Chưa được Product Owner (Thanh Tuấn) xác nhận.** File này bổ sung cho `Ma_Tran_Vai_Tro_S1.md`
> (không sửa file S1). Các khối việc sau của Sprint 2 **nối thêm bảng của mình vào cuối file**, mỗi khối một phần có vùng đánh dấu riêng.

<!-- >>> [S2-T03][S2-T07] bắt đầu: ma trận quyền cho khoản thu (khối A) -->
## Khối A – Khoản thu (US-16, US-17)

**Không thêm quyền mới**: ma trận Sprint 1 đã có sẵn ba quyền cho khoản thu (`FEE_VIEW`, `FEE_EDIT`, `PRICE_EDIT`) và `PermissionMatrix` đã cấp
đúng theo AC-US05 (Thủ quỹ không thêm/sửa khoản thu hay đơn giá). Dùng lại để không phải sửa vào vùng `[S1-T45]` của `Permission` / `PermissionMatrix`
và để `PermissionTest` của Sprint 1 vẫn đúng nguyên.

| Chức năng | Quyền kiểm tra ở tầng service (`FeeService`) | Quản trị hệ thống | Thủ quỹ |
|---|---|:-:|:-:|
| Xem danh sách / chi tiết khoản thu, xem lịch sử đơn giá, lấy danh sách khoản thu được chọn | `FEE_VIEW` | ✔ | ✔ |
| Tạo khoản thu (kể cả đơn giá ban đầu) | `FEE_EDIT` | ✔ | ✘ |
| Đổi hạn nộp của khoản thu | `FEE_EDIT` | ✔ | ✘ |
| Đổi đơn giá (tạo phiên bản đơn giá mới) | `FEE_EDIT` **và** `PRICE_EDIT` | ✔ | ✘ |
| Ngừng áp dụng / áp dụng lại khoản thu | `FEE_EDIT` | ✔ | ✘ |
| Xóa khoản thu (chỉ khi chưa được sử dụng) | `FEE_EDIT` | ✔ | ✘ |

Ghi chú thực thi:

- Quyền được kiểm tra **ở tầng service** (`SessionContext.require`); giao diện (`FeePanel`) chỉ ẩn nút Thêm / Sửa / Ngừng áp dụng / Áp dụng lại / Xóa với người không có `FEE_EDIT`.
  Chưa đăng nhập thì ném `AuthenticationRequiredException`; thiếu quyền thì ném `AccessDeniedException`. Có test cho cả hai (`FeeCreateTest`, `FeeEditTest`).
- `PRICE_EDIT` chỉ được kiểm tra **khi đơn giá thực sự thay đổi**. Hiện chỉ Quản trị có cả hai quyền nên chưa thể tạo vai trò "có `FEE_EDIT` mà thiếu `PRICE_EDIT`" để thử trong test;
  nhánh này được bảo vệ bằng mã nhưng chưa có test riêng. Nếu PO tách vai trò, cần thêm test.
- Thủ quỹ cần `FEE_VIEW` để chọn khoản thu khi ghi nhận thanh toán (các khối sau dùng `FeeService.listSelectable()`).
- Đây là **đề xuất**: người dùng nghiệp vụ trong US-16/US-17 là "thành viên Ban quản trị"; hệ thống hiện chỉ có hai vai trò (OQ-04 chưa chốt), nên Ban quản trị được ánh xạ vào vai trò Quản trị hệ thống.
<!-- <<< [S2-T03][S2-T07] kết thúc -->

<!-- >>> [S2-T13][S2-T15] bắt đầu: ma trận quyền cho khoản phải thu (khối B) -->
## Khối B – Khoản phải thu và diễn giải (US-19, US-20)

**Không thêm quyền mới** (không sửa `Permission` / `PermissionMatrix`, không động vùng `[S1-T45]`); dùng lại `FEE_VIEW` và `FEE_EDIT`.

| Chức năng | Quyền kiểm tra ở tầng service (`ReceivableService`) | Quản trị hệ thống | Thủ quỹ |
|---|---|:-:|:-:|
| Sinh khoản phải thu cho một khoản thu (`generate`) | `FEE_EDIT` | ✔ | ✘ |
| Xem khoản phải thu theo khoản thu / theo hộ, tra một khoản (`listByFee`, `listByHousehold`, `find`, `get`) | `FEE_VIEW` | ✔ | ✔ |
| Xem diễn giải cách tính (`explain`) | `FEE_VIEW` | ✔ | ✔ |

Ghi chú: giao diện (`MainFrame`, `ReceivablePanel`) chỉ hiện menu "Khoản phải thu" với người có `FEE_VIEW` và chỉ hiện nút "Sinh khoản phải thu..." với người có `FEE_EDIT`; việc chặn thật nằm ở service.
Chưa đăng nhập ném `AuthenticationRequiredException`, thiếu quyền ném `AccessDeniedException`; có test (`ReceivableGenerateTest.generate_requires_fee_edit_permission`, `ReceivableExplainTest.ac_US20_01_treasurer_can_view_and_anonymous_cannot`).
Đề xuất, chờ PO xác nhận cùng ma trận khối A (OQ-04).
<!-- <<< [S2-T13][S2-T15] kết thúc -->

<!-- >>> [S2-T18][S2-T19][S2-T24][S2-T27] bắt đầu: ma trận quyền cho thanh toán (khối C) -->
## Khối C – Thanh toán (US-21, US-22, US-23)

**Không thêm quyền mới** (không sửa `Permission` / `PermissionMatrix`, không động vùng `[S1-T45]`): `PAYMENT_RECORD` ("Ghi nhận / in phiếu thu") đã có sẵn trong ma trận Sprint 1 và đã cấp cho cả Quản trị lẫn Thủ quỹ (khớp dòng "Ghi nhận thanh toán (Sprint 2)" của `Ma_Tran_Vai_Tro_S1.md`).

| Chức năng | Quyền kiểm tra ở tầng service (`PaymentService`) | Quản trị hệ thống | Thủ quỹ |
|---|---|:-:|:-:|
| Ghi nhận thanh toán (khoản bắt buộc, một phần, và đóng góp tự nguyện) `record` | `PAYMENT_RECORD` | ✔ | ✔ |
| Gợi ý điền sẵn form ghi nhận `suggestForm` | `PAYMENT_RECORD` | ✔ | ✔ |
| Xem số dư / trạng thái đóng phí của hộ hoặc khoản thu, lịch sử thanh toán, danh sách nợ và tổng nợ (`balanceOf`, `balancesOfHousehold`, `balancesOfFee`, `history`, `get`, `outstandingDues`, `totalOutstanding`) | `FEE_VIEW` | ✔ | ✔ |

Ghi chú:
- Giao diện chỉ hiện menu "Thanh toán" với người có `FEE_VIEW` và nút "Ghi nhận thanh toán..." với người có `PAYMENT_RECORD`; việc chặn thật nằm ở service. Màn hình ghi nhận còn cần `HOUSEHOLD_VIEW` (chọn hộ) và `FEE_VIEW` (chọn khoản thu): cả hai vai trò hiện có đều có đủ.
- Chưa đăng nhập ném `AuthenticationRequiredException` (có test `PaymentRecordTest.anonymous_cannot_record_or_view`, `VoluntaryPaymentTest.ac_US21_03_requires_login`). **Không có test "bị từ chối vì thiếu quyền" (`AccessDeniedException`)**: hai vai trò hiện có đều có `PAYMENT_RECORD`, nên chưa thể dựng người dùng có `FEE_VIEW` mà thiếu `PAYMENT_RECORD`. Nhánh này được bảo vệ bằng mã (`context.require(Permission.PAYMENT_RECORD)`); nếu PO tách vai trò (OQ-04) cần thêm test.
- Người ghi nhận lưu vào bản ghi là tên tài khoản đang đăng nhập (`recorded_by`), có test.
- Đề xuất, chờ PO xác nhận cùng ma trận khối A, B (OQ-04). Thủ quỹ là người dùng của US-21..23; Ban quản trị cũng được ghi nhận vì Quản trị có mọi quyền.
<!-- <<< [S2-T18][S2-T19][S2-T24][S2-T27] kết thúc -->

<!-- >>> [S2-T31][S2-T32][S2-T35] bắt đầu: ma trận quyền cho sửa / hủy thanh toán và biên lai (khối D) -->
## Khối D – Sửa / hủy thanh toán và biên lai (US-25, US-26)

**Không thêm quyền mới** (không sửa `Permission` / `PermissionMatrix`, không động vùng `[S1-T45]`). Lý do: `PermissionTest` (Sprint 1) khẳng định đúng tập quyền của Thủ quỹ trên mọi giá trị của `Permission.values()`, nên thêm quyền mới làm test cũ thất bại; và US-26, US-25 đều là việc của Thủ quỹ, vốn đã có `PAYMENT_RECORD` (nhãn: "Ghi nhận / in phiếu thu").

| Chức năng | Quyền kiểm tra ở tầng service (`PaymentService`) | Quản trị hệ thống | Thủ quỹ |
|---|---|:-:|:-:|
| Sửa thanh toán (số tiền, ngày, hình thức, kèm lý do) `edit` | `PAYMENT_RECORD` | ✔ | ✔ |
| Hủy thanh toán (kèm lý do) `cancel` | `PAYMENT_RECORD` | ✔ | ✔ |
| Dựng / in biên lai `receipt` | `PAYMENT_RECORD` | ✔ | ✔ |
| Xem lịch sử sửa / hủy (giá trị cũ, lý do, người thao tác) `revisions`, `revisionsOf` | `FEE_VIEW` | ✔ | ✔ |

Ghi chú:
- Giao diện: menu "Lịch sử thanh toán" hiện với người có `FEE_VIEW`; nút "Sửa...", "Hủy thanh toán...", "Biên lai..." chỉ hiện với người có `PAYMENT_RECORD`. Việc chặn thật nằm ở service.
- Chưa đăng nhập ném `AuthenticationRequiredException` (có test `anonymous_cannot_edit_cancel_or_view_revisions`, `receipt_requires_login_and_existing_payment`). **Không có test `AccessDeniedException`**: hai vai trò hiện có đều có `PAYMENT_RECORD` và `FEE_VIEW`, nên chưa dựng được người dùng thiếu quyền. Test `edit_and_cancel_use_existing_payment_record_permission` chỉ khẳng định cả hai vai trò đều có quyền này (không phải kiểm tra từ chối). Nhánh từ chối được bảo vệ bằng mã (`context.require(Permission.PAYMENT_RECORD)`); nếu PO tách vai trò hoặc tách quyền "hủy" (OQ-04), cần thêm quyền và test từ chối.
- Nhật ký: mỗi lần sửa / hủy lưu `changed_by` (tên tài khoản), `changed_at` và lý do trong `payment_revisions`; có test với cả Thủ quỹ lẫn Quản trị.
- Đề xuất, chờ PO xác nhận cùng ma trận khối A, B, C (OQ-04).
<!-- <<< [S2-T31][S2-T32][S2-T35] kết thúc -->

<!-- >>> [S2-T37][S2-T38][S2-T39] bắt đầu: ma trận quyền cho quản lý tài khoản (khối E) -->
## Khối E – Quản lý tài khoản (US-41)

**Không thêm quyền mới** (không sửa `Permission` / `PermissionMatrix`, không động vùng `[S1-T45]`): dùng lại `ACCOUNT_MANAGE` ("Quản lý tài khoản và vai trò") đã có từ Sprint 1, chỉ cấp cho Quản trị hệ thống.

| Chức năng | Quyền kiểm tra ở tầng service (`AccountService`) | Quản trị hệ thống | Thủ quỹ |
|---|---|:-:|:-:|
| Xem danh sách tài khoản (`list`, `listDetailed` có trạng thái) | `ACCOUNT_MANAGE` | ✔ | ✘ |
| Tạo tài khoản (`create`, đã có từ Sprint 1) | `ACCOUNT_MANAGE` | ✔ | ✘ |
| Vô hiệu hóa tài khoản `deactivate` | `ACCOUNT_MANAGE` | ✔ | ✘ |
| Kích hoạt lại tài khoản `reactivate` | `ACCOUNT_MANAGE` | ✔ | ✘ |
| Đặt lại mật khẩu cho người khác `resetPassword` | `ACCOUNT_MANAGE` | ✔ | ✘ |
| Đổi mật khẩu của chính mình (đã có từ Sprint 1) | chỉ cần đăng nhập | ✔ | ✔ |

Ghi chú:
- Khác các khối C, D: ở đây **CÓ test `AccessDeniedException` thật** vì Thủ quỹ không có `ACCOUNT_MANAGE` (`AccountManageTest.ac_US41_only_admin_can_manage_accounts`, kiểm cả bốn hàm mới và `create`, và xác nhận trạng thái mục tiêu không đổi), và test chưa đăng nhập (`ac_US41_requires_login`).
- Giao diện chỉ hiện menu "Quản lý tài khoản..." với người có `ACCOUNT_MANAGE` (Sprint 1); việc chặn thật nằm ở service.
- Tài khoản bị vô hiệu hóa không đăng nhập được nên không thể dùng bất kỳ quyền nào; phiên đang mở (nếu có) vẫn giữ quyền cho tới khi đăng xuất.
- Đề xuất, chờ PO xác nhận cùng ma trận khối A đến D (OQ-04).
<!-- <<< [S2-T37][S2-T38][S2-T39] kết thúc -->
