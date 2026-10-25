# BlueMoon v1.0 – Mã nguồn Sprint 1 (Nhóm 24, IT4080)

> **Trạng thái:** bản nháp mã nguồn viết theo yêu cầu của Scrum Master (Châu Tuấn). Backend có kiểm thử tự động (xem `docs/Ket_Qua_Kiem_Thu_S1.md`); **giao diện Swing mới được biên dịch, chưa chạy thử bằng tay**; **chưa chạy trên MySQL thật** (kiểm thử dùng H2 chế độ MySQL).
>
> Công nghệ **Java + MySQL** do nhóm chốt. Việc chọn **Swing** và cấu trúc **Maven nhiều module** là lựa chọn của người viết mã vì nhóm chưa quy định; nhóm có thể đổi.

Mỗi đoạn mã có chú thích `[S1-Txx]` cho biết thuộc task nào trong Sprint 1. File có code của nhiều task được chia vùng: mỗi vùng mở bằng dòng `>>> [S1-Txx] bắt đầu: ...` và đóng bằng dòng `<<< [S1-Txx] kết thúc` (SQL dùng `--`, file cấu hình dùng `#`); tìm `>>> [S1-T20]` là ra đoạn của task T20. Bảng task ↔ file và thứ tự commit nằm ở `docs/12_Mo_Ta_Task_Theo_Sprint.md` (thư mục `docs` của repo gốc).

## Cấu trúc

| Thư mục | Nội dung |
|---|---|
| `Database/` | Script SQL: `01`–`05` tạo bảng (chạy lại nhiều lần an toàn), `90_du_lieu_gia.sql` dữ liệu giả để demo |
| `Backend/` | Cấu hình, truy cập CSDL (JDBC), DAO, service (nghiệp vụ + phân quyền), kiểm thử JUnit |
| `Frontend/` | Giao diện Swing (`vn.bluemoon.ui`), đóng gói thành `Frontend/target/bluemoon.jar` |

Script SQL được đóng gói vào jar của Backend, nên chỉ có **một nguồn** là thư mục `Database/`.

## Cách chạy

Yêu cầu: JDK 17 trở lên, MySQL 8.

1. Tạo CSDL rỗng (bảng sẽ được ứng dụng tự tạo khi khởi động):
   ```sql
   CREATE DATABASE bluemoon CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```
2. Sao chép `Backend/src/main/resources/bluemoon.local.properties.example` thành `bluemoon.local.properties` **ở thư mục bạn chạy lệnh `java -jar`** (hoặc dùng `-Dbluemoon.config=<đường-dẫn>`), rồi điền:
   - `db.user`, `db.password` của MySQL trên máy bạn;
   - `admin.password` – mật khẩu tài khoản quản trị đầu tiên (tối thiểu 8 ký tự). **Không có mật khẩu mặc định.**

   File `bluemoon.local.properties` đã nằm trong `.gitignore`. **Không commit mật khẩu thật.**
3. Build (không cần cài Maven, đã có Maven Wrapper):
   ```
   ./mvnw package          # Windows: mvnw.cmd package
   ```
4. Chạy:
   ```
   java -jar Frontend/target/bluemoon.jar
   ```
   Thêm `--demo` để nạp dữ liệu giả (5 hộ, 10 nhân khẩu) khi CSDL còn trống; nạp lần hai sẽ bị từ chối để không nhân đôi.

Chạy kiểm thử: `./mvnw test`.

## Các giá trị đề xuất, chờ Product Owner xác nhận

Những điểm yêu cầu chưa được PO chốt, mã dùng giá trị tạm (đổi được trong file cấu hình / một chỗ trong mã):

- Khóa tài khoản sau **5** lần sai liên tiếp trong **15** phút; mật khẩu tối thiểu **8** ký tự (`auth.*` trong file cấu hình).
- Ma trận vai trò (OQ-04): Quản trị hệ thống làm được tất cả; Thủ quỹ chỉ xem hộ/nhân khẩu, tra khoản thu, ghi nhận thanh toán.
- Tài khoản đang bị khóa nhận thông báo riêng (khác thông báo đăng nhập sai chung). Việc này cho phép đoán được tên đăng nhập hợp lệ sau 5 lần sai; PO cần quyết định có chấp nhận không.
- Quy tắc loại biến động (OQ-13) và việc có cho xóa nhân khẩu hay không (OQ-14: hiện **không có** chức năng xóa).

## Bảo mật

- Mật khẩu băm bằng PBKDF2-HMAC-SHA256, muối ngẫu nhiên 16 byte cho mỗi tài khoản; không lưu hay ghi log mật khẩu thật.
- Không có tài khoản hay mật khẩu mặc định; quản trị ban đầu chỉ tạo từ file cấu hình cục bộ.
- Mọi chức năng kiểm tra quyền ở tầng service, không chỉ ẩn nút trên giao diện.
