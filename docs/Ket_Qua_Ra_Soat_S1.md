# Kết quả rà soát mã Sprint 1

| Mục | Nội dung |
|---|---|
| Người rà soát | Một tác tử AI chạy mô hình `opus` (chọn bằng tên gọi `opus` trong công cụ; chưa xác nhận được số phiên bản "5.5") |
| Phạm vi | Toàn bộ `sprint1_code/` so với tiêu chí chấp nhận và danh sách task Sprint 1; bảo mật; logic ngày tương lai; giao dịch/toàn vẹn dữ liệu; giao diện Swing |
| Cách làm | Chỉ đọc và chạy `./mvnw test`; không sửa file |
| Xử lý | Mỗi phát hiện được **đối chiếu lại với mã** trước khi sửa. Sau sửa, build và kiểm thử chạy lại: 86 test đạt (trước rà soát 82) |

Đây là rà soát bằng AI, **không thay thế** việc Task Reviewer (người trong nhóm) duyệt Pull Request.

## Phát hiện và xử lý

| # | Mức | Phát hiện | Xử lý |
|---|---|---|---|
| 1 | Cao | `ResidentTablePanel.reload()` ẩn một cột mỗi lần tải lại ở màn hình chi tiết hộ; sau vài lần mất hết cột rồi lỗi | **Đã sửa**: ẩn cột "Căn hộ" một lần trong hàm khởi tạo |
| 2 | Cao/Vừa | Ghi biến động lùi ngày trước biến động đầu tiên làm đảo trạng thái ban đầu (ví dụ chuyển đi ngày 05/11 cho người sẽ chuyển đến ngày 10/11 khiến hôm nay "Đang cư trú") | **Đã sửa** trong `MovementService` + 2 test mới. Đã đối chiếu lỗi với mã trước khi sửa |
| 3 | Vừa | "Hôm nay" theo múi giờ của máy; hộp thoại dùng `LocalDate.now()` bỏ qua đồng hồ | **Đã sửa**: đồng hồ cố định `Asia/Ho_Chi_Minh`, hộp thoại dùng `AppContext.clock` |
| 4 | Thấp | Đếm sai liên tiếp và kiểm tra "quản trị cuối cùng" không khóa dòng (đua luồng khi nhiều máy cùng thử) | **Chưa sửa**. Ứng dụng desktop, mỗi máy một tiến trình; cần `SELECT … FOR UPDATE` nếu nhiều máy dùng chung CSDL. Ghi lại như hạn chế đã biết |
| 5 | Thấp | Thông báo "tài khoản bị khóa" lộ tên đăng nhập có thật | **Chưa sửa, cần PO quyết** (xem `Luu_Y_Cho_PO_S1.md`) |
| 6 | Thấp | Chữ người dùng nhập đưa vào nhãn `<html>` không thoát ký tự | **Đã sửa**: `Ui.html()` ở chi tiết hộ, lỗi theo trường, đăng nhập |
| 7 | Thấp | Truy cập CSDL và băm mật khẩu chạy trên luồng giao diện nên cửa sổ có thể đứng hình | **Chưa sửa**. Cần chuyển sang `SwingWorker`; làm khi chạy thử thực tế thấy chậm |
| 8 | Thấp | Ràng buộc ngày/loại biến động còn lỏng | **Sửa một phần**: "Sinh" chỉ khi thêm người mới; "Mất" không ở tương lai; tạm trú/vắng không bắt đầu trước ngày sinh. **Chưa làm**: chặn năm quá xa (ví dụ 9999), ngày "Sinh" phải bằng ngày sinh, tạm trú/vắng sau ngày mất |
| 9 | Thấp | Menu "Thống kê" chưa có kiểm tra quyền | **Chưa sửa**: hiện chỉ là chỗ giữ chỗ; thêm quyền khi có nội dung (Sprint 3) |

Lưu ý khác của người rà soát: `admin.password` nằm dạng chữ thường trong file cấu hình cục bộ sau khi tạo tài khoản và không bắt đổi. File này không được commit, nhưng nên đổi mật khẩu quản trị ngay lần đăng nhập đầu.

## Khoảng trống kiểm thử đã biết

- Test "phiên đang mở giữ nguyên vai trò" (AC-US05) trước đây rỗng nghĩa (không đổi vai trò); **đã viết lại** để thật sự đổi vai trò giữa phiên.
- Bổ sung test cho ghi lùi trước biến động đầu tiên, loại Sinh/Mất, tạm trú/vắng trước ngày sinh.
- **Chưa có test**: hiển thị menu theo vai trò trên giao diện; chặn truy cập khi chưa đăng nhập cho mọi phương thức (mã có kiểm tra nhưng test chỉ phủ một phần); số dòng không đổi sau khi bị từ chối quyền (AC-US05-02); ngày 29/02 hợp lệ.
- Phần AC thuộc Sprint 2 (tra cứu khoản thu, ghi nhận thanh toán, AC-US08-03) chưa có mã vì chưa thuộc Sprint 1.
- Mọi kiểm thử chạy trên H2 chế độ MySQL. Người rà soát không thấy điểm nào làm script lỗi trên MySQL 8, nhưng **chưa ai chạy trên MySQL thật**.
