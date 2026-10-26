# Các điểm cần PO quyết định – BẢN NHÁP

## [S1-T12] Thông báo khi tài khoản bị khóa

Đăng nhập sai (sai tên, sai mật khẩu, để trống) luôn cho **một** thông báo chung. Khi tài khoản đã bị khóa, mã đang hiển thị thông báo **riêng** để người dùng biết phải chờ. Hệ quả: sau 5 lần sai, người ngoài có thể đoán được tên đăng nhập nào là có thật. Phương án khác: dùng thông báo chung cả khi bị khóa (an toàn hơn, nhưng người dùng thật khó hiểu vì sao không vào được). PO chọn.

## [S1-T31] Xóa hộ gia đình (OQ-14)

Sprint 1 **không có** chức năng xóa hộ hay nhân khẩu (chỉ thêm/sửa; người rời đi được đánh dấu qua biến động). Cần PO xác nhận có cần xóa/ẩn hộ ở bản 1.0 không.
