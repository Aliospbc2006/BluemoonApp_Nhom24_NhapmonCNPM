<!-- >>> [S3-T44] bắt đầu: README v1.0 của BlueMoon (tổng quan, chức năng theo vai trò, kiến trúc, build và chạy, tài liệu liên quan, hạn chế đã biết, điểm chờ PO) -->
# BlueMoon v1.0 – Phần mềm quản lý chung cư (Nhóm 24, IT4080)

> **Trạng thái trung thực của bản v1.0:** mã nguồn cộng dồn Sprint 1, 2, 3. Phần xử lý (Backend) có bộ kiểm thử tự động chạy trên **H2 ở chế độ MySQL**; **chưa từng chạy trên MySQL 8 thật**. Giao diện Swing **đã biên dịch và có kiểm thử mức mã, nhưng chưa được mở và xem bằng mắt**. Nhiều quy tắc nghiệp vụ là **giá trị đề xuất, chờ Product Owner (PO) xác nhận**. Số liệu kiểm thử mới nhất và danh sách lỗi, hạn chế còn mở: `docs/Ket_Qua_Kiem_Thu_Cuoi_S3.md`.

## 1. Tổng quan

BlueMoon là ứng dụng máy tính (Java Swing) giúp Ban quản trị chung cư quản lý **hộ gia đình, nhân khẩu, khoản thu, thanh toán** và tra cứu, thống kê thu phí. Dữ liệu lưu trong **MySQL 8**. Ứng dụng có hai vai trò: **Quản trị hệ thống** và **Thủ quỹ**.

Công nghệ **Java + MySQL** do nhóm chốt. Việc chọn **Swing** và cấu trúc **Maven nhiều module** là lựa chọn của người viết mã vì nhóm chưa quy định; nhóm có thể đổi.

## 2. Chức năng theo vai trò

| Nhóm chức năng | Quản trị hệ thống | Thủ quỹ |
|---|---|---|
| Đăng nhập, đổi mật khẩu; khóa tạm thời khi nhập sai liên tiếp | Có | Có |
| Quản lý tài khoản (thêm, đổi vai trò, vô hiệu hóa, đặt lại mật khẩu) | Có | Không |
| Hộ gia đình: xem, tìm; thêm, sửa | Có | Chỉ xem, tìm |
| Nhân khẩu: xem, tìm; thêm, sửa; biến động (chuyển đến, sinh, chuyển đi, mất); tạm trú, tạm vắng | Có | Chỉ xem, tìm, xem lịch sử |
| Tìm hộ và tìm nhân khẩu không phân biệt hoa thường và dấu; tổng còn nợ của hộ | Có | Có |
| Khoản thu: thêm, sửa, ngừng áp dụng, xóa (chưa dùng); khoản bắt buộc và tự nguyện | Có | Chỉ xem |
| Sinh khoản phải thu (diện tích x đơn giá, chụp lại giá trị lúc sinh) | Có | Chỉ xem và xem cách tính |
| Ghi nhận thanh toán (đủ, một phần, nhiều lần); sửa, hủy kèm lý do; biên lai | Có | Có |
| Khoản thu và lịch sử thanh toán của một hộ; danh sách hộ chưa đóng | Có | Có |
| Thống kê thu phí (theo khoản thu và kỳ, theo tháng); thống kê đợt đóng góp tự nguyện | Có | Có |
| Che số CCCD/CMND (4 ký tự cuối) trong mọi danh sách; xem đầy đủ có xác nhận | Có | Không xem được đầy đủ |
| Sao lưu và khôi phục dữ liệu (bằng tay và theo lịch hằng ngày) | Có | Không |

Hướng dẫn từng màn hình: `docs/Huong_Dan_Su_Dung.md`. Quyền chi tiết: `docs/Ma_Tran_Vai_Tro_S3.md`.

## 3. Kiến trúc

Maven nhiều module, tách phần xử lý và phần giao diện:

| Thư mục | Nội dung |
|---|---|
| `Backend/` | Cấu hình (`config`), kết nối và tạo bảng (`db`), truy cập dữ liệu JDBC (`dao`), nghiệp vụ và phân quyền (`service`), các lớp dữ liệu (`model`), kiểm thử JUnit |
| `Frontend/` | Giao diện Swing (`vn.bluemoon.ui`), đóng gói thành `Frontend/target/bluemoon.jar` (gồm cả Backend và các script SQL) |
| `Database/` | Script SQL: `01` đến `11` tạo bảng, `12_chi_muc.sql` chỉ mục, `90`, `91` dữ liệu giả nhỏ, `92_du_lieu_lon.sql` bộ dữ liệu lớn để thử tốc độ. Đây là **nguồn duy nhất** của các script (được đóng gói vào jar) |
| `docs/` | Tài liệu của nhóm (xem mục 6) |
| `tools/` | `check_regions_s3.js`: công cụ kiểm tra các vùng đánh dấu task của Sprint 3 |

Luồng phụ thuộc một chiều: **ui → service → dao → db**. Mọi kiểm tra quyền nằm ở tầng `service` (giao diện chỉ ẩn nút); các thao tác ghi nhiều bước chạy trong một giao dịch. Ứng dụng tự tạo bảng và chỉ mục từ `Database/*.sql` mỗi lần khởi động (chạy lại không sao).

Mỗi đoạn mã có chú thích `[Sn-Txx]` cho biết thuộc task nào. File có code của nhiều task được chia vùng: mỗi vùng mở bằng dòng `>>> [Sn-Txx] bắt đầu: ...` và đóng bằng dòng `<<< [Sn-Txx] kết thúc` (SQL dùng `--`, file cấu hình dùng `#`, tài liệu Markdown dùng chú thích HTML); tìm `>>> [S3-T20]` là ra đoạn của task S3-T20. Bảng task và file nằm ở `docs/12_Mo_Ta_Task_Theo_Sprint.md` của repo gốc.

## 4. Build, kiểm thử và chạy

Yêu cầu: **JDK 17 trở lên**, **MySQL 8**. Không cần cài Maven (đã có Maven Wrapper; lần đầu cần mạng để tải thư viện).

```
./mvnw package          # Windows: mvnw.cmd package   (build và chạy toàn bộ kiểm thử)
./mvnw -o test          # chỉ chạy kiểm thử, ngoại tuyến (khi đã có thư viện trong .m2)
```

Chạy:

```
java -jar Frontend/target/bluemoon.jar            # chạy bình thường
java -jar Frontend/target/bluemoon.jar --demo       # nạp dữ liệu giả nhỏ khi chưa có hộ nào
java -jar Frontend/target/bluemoon.jar --demo-large # nạp bộ dữ liệu giả lớn (500 hộ)
```

Cần trước đó: tạo CSDL rỗng (`CREATE DATABASE bluemoon CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;`) và file `bluemoon.local.properties` (mẫu: `Backend/src/main/resources/bluemoon.local.properties.example`; **không có mật khẩu mặc định**, phải đặt `admin.password`). Các bước đầy đủ, cấu hình sao lưu, xử lý sự cố: `docs/Huong_Dan_Cai_Dat.md`.

Kiểm tra vùng đánh dấu task: `node tools/check_regions_s3.js`.

## 5. Bảo mật

- Mật khẩu băm bằng PBKDF2-HMAC-SHA256, muối ngẫu nhiên cho mỗi tài khoản; không lưu hay ghi log mật khẩu thật. Không có tài khoản hay mật khẩu mặc định; quản trị ban đầu chỉ tạo từ file cấu hình cục bộ (`bluemoon.local.properties` nằm trong `.gitignore`: **không commit mật khẩu thật**).
- Khóa tạm thời tài khoản sau số lần nhập sai liên tiếp (mặc định 5 lần, khóa 15 phút). Thông báo đăng nhập sai luôn là một câu chung.
- Số CCCD/CMND bị che trong mọi danh sách; chỉ Quản trị xem đầy đủ. **Tệp sao lưu chứa số giấy tờ đầy đủ và mã băm mật khẩu, không được mã hóa**: phải cất ở nơi an toàn.
- Việc xem số giấy tờ đầy đủ **chưa được ghi nhật ký** (xem mục 7).

## 6. Tài liệu liên quan

| Tài liệu | Nội dung |
|---|---|
| `docs/Huong_Dan_Su_Dung.md` (S3-T42) | Hướng dẫn cho Quản trị và Thủ quỹ, theo từng màn hình, kèm lỗi thường gặp |
| `docs/Huong_Dan_Cai_Dat.md` (S3-T43) | Cài đặt, tạo CSDL, cấu hình, cờ `--demo`, sao lưu và khôi phục, xử lý sự cố |
| `docs/Ket_Qua_Kiem_Thu_Cuoi_S3.md` (S3-T45) | Kết quả kiểm thử cuối, giới hạn của kiểm thử, danh sách lỗi và việc còn mở |
| `docs/Luu_Y_Cho_PO_S3.md` | Các điểm cần PO quyết định của Sprint 3 |
| `docs/Ghi_Chu_Ma_S3.md` | Ghi chú mã Sprint 3: thiết kế, quyết định, điểm nối giữa các khối |
| `docs/Ket_Qua_Kiem_Thu_S3.md`, `docs/Ket_Qua_Hoi_Quy_S3.md` | Kết quả kiểm thử theo khối và kết quả hồi quy Sprint 3 |
| `docs/Ma_Tran_Vai_Tro_S3.md` | Ma trận quyền của hai vai trò |
| `docs/Ra_Soat_Chu_Va_Thong_Bao_S3.md` | Rà soát chữ và thông báo trên giao diện |
| `docs/Ghi_Chu_Ma_S2.md`, `docs/Luu_Y_Cho_PO_S2.md`, `docs/Ket_Qua_Kiem_Thu_S2.md`, `docs/Ma_Tran_Vai_Tro_S2.md` | Tài liệu Sprint 2 |
| `docs/DoD_S1.md`, `docs/Ket_Qua_Kiem_Thu_S1.md`, `docs/Ket_Qua_Ra_Soat_S1.md`, `docs/Luu_Y_Cho_PO_S1.md`, `docs/Ma_Tran_Vai_Tro_S1.md`, `docs/Quy_Tac_Bien_Dong_S1.md` | Tài liệu Sprint 1 |

Tài liệu kế hoạch của dự án (Product Backlog, mô tả task, lệnh Git) nằm ở thư mục `docs/` và `deliverables/` của repo gốc, ngoài thư mục `sprint3_code`.

## 7. Hạn chế đã biết

**a) Story chưa xếp Sprint** (nằm trong Product Backlog, chưa có task trong Sprint 1 đến 3; xem `deliverables/06_Product_Backlog_Sprint_Plan.xlsx` ở repo gốc, mục "xem backlog"):

| Story | Nội dung |
|---|---|
| US-04 | Xem và cập nhật thông tin cá nhân của chính tài khoản mình |
| US-09 | Ghi nhận đổi chủ hộ hoặc hộ chuyển đi mà vẫn giữ thông tin cũ |
| US-13 | Xem lịch sử biến động của một hộ gia đình hoặc của một nhân khẩu |
| US-15 | Xuất hoặc in danh sách hộ gia đình, nhân khẩu và biến động theo phạm vi chọn |
| US-18 | Xem danh sách khoản thu kèm loại, kỳ thu, đơn giá, hạn nộp và trạng thái |
| US-24 | Ghi nhận một thanh toán chi trả cho nhiều khoản thu hoặc nhiều kỳ và phân bổ vào từng khoản |
| US-30 | Lọc khoản thu và thanh toán theo hộ, khoản thu, kỳ, trạng thái đóng phí và khoảng ngày |
| US-34 | Xem số hộ, nhân khẩu, tạm trú và tạm vắng vào một ngày đã chọn |
| US-36 | Ghi nhật ký mọi thao tác tạo, sửa, hủy thanh toán và nhân khẩu, cùng mọi lần xuất dữ liệu (Technical Story) |
| US-37 | Tìm và xem nhật ký thao tác theo người dùng, ngày và đối tượng |

Có vài màn hình gần với nội dung một số story trên (ví dụ danh sách khoản thu, nút "Xem lịch sử" của nhân khẩu), nhưng các story này **chưa được lập kế hoạch, chưa được kiểm thử theo tiêu chí chấp nhận riêng**, nên không tính là đã làm.

**b) Hạn chế kỹ thuật và vận hành** (chi tiết, mức độ và nơi ghi: `docs/Ket_Qua_Kiem_Thu_Cuoi_S3.md`):

- Chưa chạy trên MySQL 8 thật; giao diện Swing chưa được xem bằng mắt; tác dụng của chỉ mục chưa chứng minh được.
- Chưa có nhật ký thao tác; việc xem số giấy tờ đầy đủ chưa được ghi lại.
- Tệp sao lưu không được mã hóa; mã băm SHA-256 chỉ phát hiện tệp hỏng, không chống sửa có chủ đích (chưa có HMAC); ứng dụng không tự xóa bản sao lưu cũ.
- Màn hình **Hộ gia đình** và **Nhân khẩu** tìm không phân biệt hoa thường nhưng **chưa bỏ dấu**; muốn tìm không dấu dùng màn hình **Tìm kiếm** và **Tìm nhân khẩu**.
- Chưa có cách đặt lại mật khẩu cho Quản trị duy nhất bị quên (ngoài can thiệp vào cơ sở dữ liệu); ứng dụng không buộc đổi mật khẩu ở lần đăng nhập đầu.
- Chưa kiểm thử nhiều máy dùng cùng lúc trên MySQL thật.

## 8. Các điểm chờ Product Owner xác nhận

Nhiều quy tắc trong v1.0 là **đề xuất của nhóm** (ví dụ ma trận vai trò OQ-04, giá trị khóa tài khoản, cách che số giấy tờ, quy tắc làm tròn, quy tắc tính lại sau khi sửa hoặc hủy thanh toán, mục tiêu thời gian phản hồi 3 giây). Danh sách đầy đủ, từng điểm kèm lựa chọn đang dùng: **`docs/Luu_Y_Cho_PO_S3.md`** (Sprint 3), `docs/Luu_Y_Cho_PO_S2.md` và `docs/Luu_Y_Cho_PO_S1.md`.

## 9. Giấy phép

Repository **chưa có file giấy phép** (không có `LICENSE`); chưa có quyết định của nhóm về giấy phép.
<!-- <<< [S3-T44] kết thúc -->
