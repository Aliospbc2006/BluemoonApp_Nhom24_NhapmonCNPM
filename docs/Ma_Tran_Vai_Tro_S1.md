# Ma trận vai trò – chức năng – BẢN NHÁP, CHỜ PO XÁC NHẬN

> Đề xuất do người viết mã soạn theo yêu cầu của Scrum Master. **Chưa được Product Owner (Thanh Tuấn) xác nhận.**

## [S1-T45] Ma trận vai trò – chức năng (OQ-04)

| Chức năng | Quản trị hệ thống | Thủ quỹ |
|---|:-:|:-:|
| Xem / tìm hộ gia đình, xem chi tiết hộ | ✔ | ✔ |
| Thêm / sửa hộ gia đình | ✔ | ✘ |
| Xem danh sách nhân khẩu | ✔ | ✔ |
| Thêm / sửa nhân khẩu | ✔ | ✘ |
| Ghi biến động | ✔ | ✘ |
| Ghi tạm trú / tạm vắng | ✔ | ✘ |
| Tra cứu khoản thu | ✔ | ✔ |
| Ghi nhận thanh toán (Sprint 2) | ✔ | ✔ |
| Tạo tài khoản, gán vai trò | ✔ | ✘ |
| Đổi mật khẩu của chính mình | ✔ | ✔ |

Ghi chú thực thi (`PermissionMatrix`, `SessionContext`):

- Quyền được kiểm tra **ở tầng service**; giao diện chỉ ẩn nút cho tiện.
- Vai trò được lấy lúc đăng nhập; đổi vai trò có hiệu lực **ở lần đăng nhập sau** của tài khoản đó.
- Không cho hạ vai trò của Quản trị hệ thống cuối cùng.
