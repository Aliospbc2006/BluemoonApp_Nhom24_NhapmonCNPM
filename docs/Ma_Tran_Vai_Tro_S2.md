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




