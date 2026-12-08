<!-- >>> [S3-T43] bắt đầu: hướng dẫn cài đặt và chạy BlueMoon v1.0 (CSDL, cấu hình, tài khoản quản trị đầu tiên, dữ liệu trình diễn, sao lưu và khôi phục, sự cố) -->
# Hướng dẫn cài đặt và chạy BlueMoon v1.0 – BẢN NHÁP

> **Đối tượng:** người cài đặt (quản trị hệ thống, người dựng máy cho Ban quản trị). Hướng dẫn cho người dùng cuối nằm ở `docs/Huong_Dan_Su_Dung.md`.
>
> **Bản nháp, chờ người thật xác nhận.** Tài liệu soạn bằng cách đọc mã (`AppConfig`, `SchemaLoader`, `App`, `AdminSeeder`, `BackupService`, `BackupScheduler`) và file mẫu cấu hình, rồi đối chiếu với kết quả `./mvnw -o test` (418 test xanh). Hai điều **chưa từng được làm**: (1) chưa cài và chạy trên **MySQL 8 thật** (toàn bộ kiểm thử chạy trên H2 ở chế độ MySQL); (2) giao diện Swing **chưa được mở bằng mắt**, nên các bước dưới đây chưa có người nào làm theo từ đầu đến cuối trên một máy sạch. Gặp chỗ lệch giữa tài liệu và thực tế, hãy ghi lại để sửa tài liệu.

## 1. Yêu cầu

| Thành phần | Yêu cầu | Ghi chú |
|---|---|---|
| Java | **JDK 17 trở lên** (không chỉ JRE: cần để build) | Mã biên dịch với `maven.compiler.release=17`; nhóm phát triển và chạy kiểm thử bằng JDK 25. Lệnh `java` phải có trong `PATH` hoặc đặt biến `JAVA_HOME` |
| MySQL | **MySQL 8** (trình điều khiển đi kèm: `mysql-connector-j` 8.4.0) | Cần một người dùng MySQL có quyền tạo bảng và chỉ mục trong cơ sở dữ liệu của ứng dụng, và đọc, ghi dữ liệu của cơ sở dữ liệu đó |
| Maven | **Không cần cài.** Dùng Maven Wrapper có sẵn trong thư mục dự án (`mvnw`, `mvnw.cmd`) | Lần chạy đầu tiên, Wrapper tải Maven 3.9.9 và các thư viện từ Internet, nên cần mạng. Chỉ khi thư mục `.m2` của máy đã đầy đủ mới dùng được cờ `-o` (chế độ ngoại tuyến) |
| Hệ điều hành | Chưa có yêu cầu chính thức | Nhóm phát triển và kiểm thử trên Windows 11. Giao diện dùng Swing, lấy giao diện hệ thống của máy (`UIManager.getSystemLookAndFeelClassName()`) |

## 2. Lấy mã và build

Mở dòng lệnh trong thư mục `sprint3_code` (thư mục chứa file `pom.xml` gốc).

| Việc | Linux / macOS / Git Bash | Windows (cmd, PowerShell) |
|---|---|---|
| Biên dịch, chạy toàn bộ test và đóng gói | `./mvnw package` | `mvnw.cmd package` |
| Chỉ chạy test | `./mvnw test` (lần sau, khi đã có thư viện: `./mvnw -o test`) | `mvnw.cmd test` |

- Kết quả của `package`: file chạy được **`Frontend/target/bluemoon.jar`** (đã gồm mọi thư viện và các script SQL của thư mục `Database`).
- `package` chạy cả bộ test (khoảng nửa phút trên máy phát triển), nên một lỗi test sẽ chặn việc tạo jar.
- Các script SQL được đóng gói vào jar từ thư mục `Database/` (đây là **nguồn duy nhất**). Sửa một script SQL thì phải build lại jar.

## 3. Tạo cơ sở dữ liệu

### 3.1 Việc người cài đặt phải làm: tạo cơ sở dữ liệu rỗng

Chỉ cần **một câu lệnh** (chạy bằng `mysql` hoặc công cụ quản trị MySQL của bạn):

```sql
CREATE DATABASE bluemoon CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

Tên `bluemoon` phải khớp tên cơ sở dữ liệu trong `db.url` (mục 4). Dùng `utf8mb4` để lưu được tiếng Việt có dấu.

### 3.2 Việc ứng dụng tự làm lúc khởi động: tạo bảng và chỉ mục

Mỗi lần khởi động, ứng dụng chạy các script trong `Database/` theo đúng thứ tự dưới đây (hàm `SchemaLoader.createSchema`). Các script bảng dùng `CREATE TABLE IF NOT EXISTS` nên **chạy lại nhiều lần không sao**.

| Thứ tự | File | Nội dung | Do ai chạy |
|---|---|---|---|
| 1 | `01_tai_khoan.sql` | Bảng tài khoản đăng nhập | Ứng dụng, mỗi lần khởi động |
| 2 | `02_ho_gia_dinh.sql` | Bảng hộ gia đình | như trên |
| 3 | `03_nhan_khau.sql` | Bảng nhân khẩu | như trên |
| 4 | `04_bien_dong.sql` | Bảng biến động nhân khẩu | như trên |
| 5 | `05_tam_tru_tam_vang.sql` | Bảng tạm trú / tạm vắng | như trên |
| 6 | `06_khoan_thu.sql` | Bảng khoản thu | như trên |
| 7 | `07_phien_ban_don_gia.sql` | Bảng phiên bản đơn giá | như trên |
| 8 | `08_khoan_phai_thu.sql` | Bảng khoản phải thu của từng hộ | như trên |
| 9 | `09_thanh_toan.sql` | Bảng thanh toán | như trên |
| 10 | `10_lich_su_thanh_toan.sql` | Bảng lịch sử sửa / hủy thanh toán | như trên |
| 11 | `11_trang_thai_tai_khoan.sql` | Bảng trạng thái (vô hiệu hóa) của tài khoản | như trên |
| 12 | `12_chi_muc.sql` | 7 chỉ mục cho các cột được tìm kiếm / lọc | Ứng dụng, **qua kiểm tra chỉ mục đã tồn tại chưa** (mục dưới) |
| (không tự chạy) | `90_du_lieu_gia.sql` | Dữ liệu trình diễn nhỏ: 5 hộ, 10 nhân khẩu, biến động, tạm trú / tạm vắng | Chỉ khi chạy với cờ `--demo` |
| (không tự chạy) | `91_du_lieu_gia_s2.sql` | Dữ liệu trình diễn nhỏ cho khoản thu, khoản phải thu, thanh toán | Chỉ khi chạy với cờ `--demo` (nạp ngay sau file 90) |
| (không tự chạy) | `92_du_lieu_lon.sql` | **Dữ liệu thử lớn**: 500 hộ, 2.000 nhân khẩu, 2.000 khoản phải thu, 2.225 thanh toán còn hiệu lực và 415 thanh toán đã hủy | Chỉ khi chạy với cờ `--demo-large` |

**Quan trọng, đừng làm bằng tay:**

- **Không chạy `12_chi_muc.sql` trực tiếp bằng công cụ dòng lệnh MySQL.** MySQL 8 không có `CREATE INDEX IF NOT EXISTS`, nên file này chỉ chứa câu `CREATE INDEX` thuần, và ứng dụng kiểm tra từng chỉ mục đã có chưa (qua `DatabaseMetaData`) rồi mới tạo. Chạy tay lần thứ hai sẽ báo lỗi "Duplicate key name".
- **Không nạp `90_`, `91_`, `92_` bằng tay.** Chúng chỉ nạp qua cờ `--demo` và `--demo-large` (mục 6), vì hai cờ này có kiểm tra chống nạp trùng.
- Bạn **không** cần chạy `01` đến `11` bằng tay. Nếu muốn kiểm tra, sau khi khởi động lần đầu hãy xem cơ sở dữ liệu `bluemoon` có 11 bảng: `accounts`, `account_status`, `households`, `residents`, `movements`, `temporary_periods`, `fees`, `fee_price_versions`, `receivables`, `payments`, `payment_revisions`.
- Tài khoản MySQL mà ứng dụng dùng phải đủ quyền tạo bảng và tạo chỉ mục, vì việc đó diễn ra ở **mỗi lần** khởi động (script chạy lại, không làm gì nếu đã có).

## 4. Cấu hình `bluemoon.local.properties`

### 4.1 Nơi đặt file

1. Sao chép file mẫu `Backend/src/main/resources/bluemoon.local.properties.example` thành **`bluemoon.local.properties`**.
2. Đặt file đó **ở thư mục bạn đứng khi chạy lệnh `java -jar`** (thư mục làm việc). Hoặc đặt ở nơi khác và chỉ đường dẫn bằng tham số JVM **đặt trước `-jar`**:
   ```
   java -Dbluemoon.config=D:/BlueMoon/cau_hinh.properties -jar Frontend/target/bluemoon.jar
   ```
3. File `bluemoon.local.properties` đã nằm trong `.gitignore`. **Không đưa mật khẩu thật lên Git.** File chứa mật khẩu MySQL và mật khẩu quản trị ban đầu, nên chỉ để người cài đặt đọc được.

Nếu không có file, ứng dụng dùng giá trị mặc định ở cột "Mặc định" bên dưới (riêng `admin.password` **không có** mặc định, xem mục 5).

File cấu hình đọc theo chuẩn `.properties` của Java, mã hóa UTF-8. Trong đường dẫn Windows nên viết dấu gạch chéo `/` (ví dụ `D:/BlueMoon/backups`); nếu dùng gạch ngược `\` thì phải viết đôi `\\`.

### 4.2 Các khóa cấu hình có thật trong mã

| Khóa | Mặc định | Ý nghĩa |
|---|---|---|
| `db.url` | `jdbc:mysql://localhost:3306/bluemoon?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Ho_Chi_Minh` | Địa chỉ kết nối MySQL. Đổi `localhost`, cổng `3306` hoặc tên cơ sở dữ liệu `bluemoon` nếu khác máy của bạn |
| `db.user` | `root` | Tên người dùng MySQL. **Nên tạo người dùng riêng**, không dùng `root` trên máy thật |
| `db.password` | (rỗng) | Mật khẩu người dùng MySQL |
| `admin.username` | `admin` | Tên tài khoản Quản trị đầu tiên (chỉ dùng khi bảng tài khoản còn trống). Tên được chuyển thành chữ thường |
| `admin.password` | **không có** | Mật khẩu của Quản trị đầu tiên, tối thiểu bằng `auth.min-password-length` ký tự |
| `auth.max-failed-attempts` | `5` | Số lần nhập sai mật khẩu **liên tiếp** thì khóa tài khoản |
| `auth.lock-minutes` | `15` | Số phút tài khoản bị khóa tạm thời |
| `auth.min-password-length` | `8` | Độ dài tối thiểu của mật khẩu |
| `auth.pbkdf2-iterations` | `310000` | Số vòng lặp khi băm mật khẩu (PBKDF2); không nên giảm |
| `backup.schedule` | `daily` | `off` hoặc `daily` (không phân biệt hoa thường). **Giá trị khác là lỗi cấu hình: ứng dụng không khởi động** |
| `backup.dir` | `backups` | Thư mục chứa bản sao lưu **tự động**; cũng là thư mục mở sẵn trong hộp chọn thư mục khi sao lưu / khôi phục bằng tay. Đường dẫn tương đối tính từ thư mục làm việc |

Các khóa `auth.*` là **giá trị đề xuất, chờ PO xác nhận** (xem `docs/Luu_Y_Cho_PO_S3.md`). Khóa có giá trị số mà ghi chữ thì ứng dụng báo "Giá trị cấu hình ... phải là số nguyên".

Ví dụ tối thiểu (thay `...` bằng giá trị của bạn, **đừng dùng lại mật khẩu mẫu**):

```properties
db.url=jdbc:mysql://localhost:3306/bluemoon?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Ho_Chi_Minh
db.user=bluemoon_app
db.password=...
admin.username=admin
admin.password=...
backup.schedule=daily
backup.dir=D:/BlueMoon/backups
```

## 5. Tài khoản Quản trị đầu tiên

- **Không có tài khoản hay mật khẩu mặc định** trong mã nguồn hay trong repository.
- Khi khởi động, nếu bảng tài khoản **còn trống**, ứng dụng tạo đúng **một** tài khoản: tên đăng nhập là `admin.username`, họ tên "Quản trị hệ thống", vai trò Quản trị hệ thống, mật khẩu là `admin.password` (được băm bằng PBKDF2-HMAC-SHA256 với muối ngẫu nhiên, không lưu mật khẩu rõ).
- Khi bảng tài khoản **đã có dữ liệu**, `admin.username` và `admin.password` **bị bỏ qua** (đổi chúng trong file không đổi mật khẩu của tài khoản đã tạo).
- Nếu bảng còn trống mà `admin.password` chưa đặt, ứng dụng dừng với thông báo: *"Chưa có tài khoản nào. Hãy đặt admin.password trong bluemoon.local.properties (xem file mẫu bluemoon.local.properties.example) rồi chạy lại."* Nếu mật khẩu ngắn hơn mức tối thiểu: *"admin.password phải có ít nhất 8 ký tự."* (số 8 theo `auth.min-password-length`).
- **Ứng dụng KHÔNG bắt đổi mật khẩu ở lần đăng nhập đầu.** Chức năng "buộc đổi mật khẩu" chưa có (đã ghi ở `docs/Luu_Y_Cho_PO_S2.md`, mục E4). Hãy tự đăng nhập và đổi ngay ở **Hệ thống > Đổi mật khẩu...**; sau đó nên xóa dòng `admin.password` khỏi file cấu hình.
- Các tài khoản khác (ví dụ Thủ quỹ) do Quản trị tạo trong ứng dụng ở **Hệ thống > Quản lý tài khoản...** Dữ liệu trình diễn **không** tạo tài khoản nào (mật khẩu không được phép nằm trong repository).
- Tài khoản bị khóa tạm thời khi sai mật khẩu liên tiếp `auth.max-failed-attempts` lần, trong `auth.lock-minutes` phút (đang khóa thì đúng mật khẩu cũng bị từ chối). Bộ đếm được tính lại từ 0 khi đăng nhập đúng hoặc khi hết thời gian khóa.
- **Chưa có cách đặt lại mật khẩu cho Quản trị duy nhất bị quên** ngoài việc can thiệp trực tiếp vào cơ sở dữ liệu. Nếu có từ hai Quản trị trở lên, người còn lại dùng **Quản lý tài khoản > Đặt lại mật khẩu...** Đây là một điểm mở (xem `docs/Ket_Qua_Kiem_Thu_Cuoi_S3.md`).

## 6. Chạy ứng dụng và dữ liệu trình diễn

Sau khi build (mục 2), tạo cơ sở dữ liệu (mục 3.1) và cấu hình (mục 4), chạy từ thư mục chứa `bluemoon.local.properties`:

```
java -jar Frontend/target/bluemoon.jar
```

Màn hình đầu tiên là "BlueMoon - Đăng nhập". Cờ có thật trong `App.java`:

| Cờ | Tác dụng | Điều kiện, hậu quả |
|---|---|---|
| (không cờ) | Chạy bình thường | |
| `--demo` | Nạp **dữ liệu trình diễn nhỏ**: `90_du_lieu_gia.sql` rồi `91_du_lieu_gia_s2.sql` (5 hộ A-101, A-102, B-201, B-202, C-301 và 10 nhân khẩu; khoản thu, khoản phải thu và thanh toán mẫu để thấy đủ ba trạng thái đóng phí và đóng góp tự nguyện). Mọi tên, số điện thoại, số giấy tờ đều là bịa đặt | **Chỉ nạp được khi chưa có hộ gia đình nào.** Nếu đã có hộ, ứng dụng hiện hộp thoại lỗi "Đã có dữ liệu hộ gia đình, không nạp dữ liệu giả để tránh trùng lặp." rồi **đóng** (xem mục 9) |
| `--demo-large` | Nạp **dữ liệu thử lớn** `92_du_lieu_lon.sql`: 500 hộ (T1-0101 đến T5-2005), 2.000 nhân khẩu, khoản phải thu và thanh toán, để thử tốc độ. Có thể nạp riêng hoặc sau `--demo` | Nạp lần hai thì hiện hộp thoại **thông tin** ("... Ứng dụng vẫn tiếp tục với dữ liệu hiện có.") rồi vẫn mở màn đăng nhập. Nạp trong một giao dịch: lỗi thì không ghi gì |
| `--demo --demo-large` | Cả hai: `--demo` nạp trước, `--demo-large` nạp sau | |

Ví dụ: `java -jar Frontend/target/bluemoon.jar --demo`.

Lưu ý:
- Cờ dữ liệu trình diễn **chỉ dùng cho máy thử / trình diễn**, đừng nạp vào cơ sở dữ liệu thật của Ban quản trị. Dữ liệu trình diễn không có cách xóa gọn trong ứng dụng; muốn bỏ thì tạo lại cơ sở dữ liệu hoặc khôi phục từ một bản sao lưu trước đó.
- Ngày thanh toán trong dữ liệu trình diễn đặt vào các tháng 9 đến 11 năm 2026.
- Ứng dụng dùng múi giờ Việt Nam (`Asia/Ho_Chi_Minh`) cho mọi ngày giờ.
- Đóng cửa sổ chính hoặc chọn **Hệ thống > Thoát** để thoát; ứng dụng dừng bộ sao lưu theo lịch một cách nhẹ nhàng (chờ tối đa 15 giây cho lượt đang chạy).

## 7. Sao lưu và khôi phục

Chỉ vai trò **Quản trị hệ thống** làm được (quyền `BACKUP_RESTORE`); Thủ quỹ không thấy mục menu và bị chặn cả ở tầng dịch vụ.

### 7.1 Sao lưu bằng tay

**Hệ thống > Sao lưu dữ liệu...** → chọn thư mục (hộp chọn mở sẵn ở `backup.dir` nếu thư mục đó đã tồn tại) → bấm **"Sao lưu vào thư mục này"**. Một thao tác tạo **một tệp** tên `bluemoon_backup_yyyyMMdd_HHmmss.bmbak` (thêm `_2`, `_3` nếu hai lượt trùng giây). Hộp thoại báo tên tệp, số bản ghi từng bảng và tổng số tiền đã thu.

### 7.2 Sao lưu theo lịch

- `backup.schedule=daily` (**mặc định, kể cả khi bạn không ghi khóa này**): ứng dụng tự sao lưu **một bản mỗi ngày dương lịch** vào `backup.dir`, **chỉ khi ứng dụng đang chạy**. Máy tắt cả ngày thì ngày đó không có bản.
- Lần kiểm tra đầu tiên diễn ra khoảng **5 giây sau khi mở ứng dụng** (trước cả khi ai đăng nhập), sau đó **mỗi giờ**. Thư mục `backup.dir` được tạo nếu chưa có. Vì vậy chạy ứng dụng ở một thư mục lạ với cấu hình mặc định sẽ tạo thư mục `backups` ở đó.
- Muốn tắt: `backup.schedule=off` (chỉ còn sao lưu bằng tay).
- Ngày của bản gần nhất lấy từ **dấu thời gian trong tên tệp** ở `backup.dir`, nên khởi động lại ứng dụng không sinh bản thứ hai trong cùng ngày; một bản sao lưu **bằng tay** lưu vào chính `backup.dir` cũng được tính.
- **Cảnh báo cho Quản trị:** khi lịch là `daily` và bản gần nhất cũ hơn một ngày, hoặc lượt tự động gần nhất bị lỗi, thanh trạng thái ở cuối cửa sổ chính hiện chữ đỏ "Cảnh báo: sao lưu tự động chưa ổn (rê chuột vào đây để xem)", kèm một hộp thoại cảnh báo. Hộp thoại hiện **mỗi lần cửa sổ chính mở** (tức là mỗi lần Quản trị đăng nhập); chữ đỏ được làm mới mỗi 5 phút. Người không có quyền sao lưu không thấy gì.
- **Ứng dụng không tự xóa bản sao lưu cũ.** Thư mục sẽ đầy dần; hãy tự dọn hoặc đặt lịch dọn theo chính sách của Ban quản trị (chính sách giữ bao nhiêu bản đang chờ PO quyết định).

### 7.3 Nơi lưu và quyền tệp

- Nên đặt `backup.dir` **trên ổ đĩa khác** ổ chứa MySQL, nếu không sự cố ổ đĩa làm mất cả hai.
- Tệp sao lưu **chứa mã băm mật khẩu của mọi tài khoản và số giấy tờ đầy đủ chưa che** (việc che chỉ áp dụng khi hiển thị trên màn hình). Tệp **không được mã hóa** và không được đưa lên Git (`.gitignore` đã bỏ qua `backups/`, `*.bmbak`, `*.bmbak.tmp`).
- Ứng dụng tạo tệp để **chỉ chủ sở hữu đọc được**: trên hệ điều hành POSIX là quyền `rw-------`; trên Windows là danh sách quyền (ACL) chỉ còn người tạo tệp. Thư mục chỉ bị thu quyền khi **chính ứng dụng tạo ra nó**; thư mục có sẵn của bạn không bị đổi quyền. Nếu ổ đĩa không hỗ trợ (ví dụ một số ổ mạng), ứng dụng ghi cảnh báo vào nhật ký và **vẫn sao lưu**, nên hãy tự kiểm tra quyền thư mục. Việc đặt quyền trên Windows đã được thử bằng `icacls`; nhánh POSIX **chưa được thử**.
- Mã băm SHA-256 cuối tệp chỉ phát hiện tệp hỏng, bị cắt cụt hoặc ghi dở do vô ý. **Không** chống được người cố ý sửa nội dung rồi tính lại mã băm (chưa có HMAC, chờ PO).

### 7.4 Khôi phục

1. Đăng nhập bằng tài khoản Quản trị. Nên **sao lưu một bản ngay trước khi khôi phục** (ứng dụng chưa tự làm việc này) và **đóng ứng dụng đang mở ở các máy khác** (chưa có cơ chế khóa).
2. **Hệ thống > Khôi phục dữ liệu...** → chọn tệp `.bmbak` (hộp chọn lọc sẵn "Tệp sao lưu BlueMoon"), bấm nút **Chọn tệp**.
3. Ứng dụng đọc tệp và hiện **một hộp thoại "Xác nhận khôi phục dữ liệu"** gồm: đường dẫn tệp; phần **xem trước** (thời điểm sao lưu, số bản ghi từng bảng, tổng số tiền đã thu, danh sách tài khoản trong tệp gồm tên đăng nhập, vai trò, đang hoạt động hay đã vô hiệu hóa, tối đa 15 dòng, không hiện mã băm mật khẩu); lời **cảnh báo** toàn bộ dữ liệu hiện tại bị thay thế, mọi thay đổi sau thời điểm sao lưu mất và không hoàn tác, và bạn phải đăng nhập lại; lời nhắc chỉ khôi phục tệp do chính bạn sao lưu hoặc từ nguồn tin cậy. Hai nút là **"Khôi phục"** và **"Hủy"**; nút mặc định là **"Hủy"**.
4. Bấm **"Khôi phục"**. Việc khôi phục là **một giao dịch**: lỗi giữa chừng thì cơ sở dữ liệu giữ nguyên. Sau khi nạp, ứng dụng đối chiếu số bản ghi và tổng tiền đã thu với tệp; lệch thì hoàn tác.
5. Thành công thì phiên đăng nhập kết thúc và ứng dụng về màn hình đăng nhập. Hãy đăng nhập bằng **tài khoản có trong bản sao lưu** (mật khẩu theo bản sao lưu).

Khôi phục là **thay thế hoàn toàn**, không có chế độ trộn hay khôi phục từng bảng. Ứng dụng từ chối khôi phục khi: tệp không phải tệp sao lưu BlueMoon; tệp bị cắt cụt hoặc hỏng; cấu trúc cột các bảng khác với cơ sở dữ liệu hiện tại; tệp **không có tài khoản Quản trị nào đang hoạt động** (để không tự khóa mình ngoài hệ thống); tệp đổi nội dung kể từ lúc xem trước; tệp lớn hơn 256 MB.

**Khôi phục vào một cơ sở dữ liệu mới (sau sự cố mất máy):**
1. Cài lại theo mục 2 đến 4 và tạo cơ sở dữ liệu rỗng (mục 3.1).
2. Đặt `admin.password` trong cấu hình rồi chạy ứng dụng một lần để nó tạo bảng và tài khoản Quản trị tạm.
3. Đăng nhập bằng tài khoản tạm đó, rồi làm các bước 2 đến 5 ở trên. Sau khôi phục, tài khoản tạm biến mất (bị thay bằng tài khoản trong tệp).

**Sao lưu của ứng dụng khác `mysqldump`:** chỉ sao lưu **dữ liệu** của 11 bảng của ứng dụng. Không sao lưu cấu trúc bảng, chỉ mục, người dùng và quyền MySQL, cấu hình MySQL, file `bluemoon.local.properties`. Tệp **chỉ khôi phục được bằng ứng dụng này**. Với hệ thống lớn hoặc cần sao lưu vật lý, nên dùng thêm công cụ sao lưu của MySQL.

**Chưa kiểm chứng trên MySQL 8 thật:** sao lưu và khôi phục trọn vòng với dữ liệu lớn, việc bộ đếm tự tăng sau khôi phục không đụng mã cũ, giao dịch khôi phục lớn so với giới hạn của MySQL. Nên chạy thử các việc này trước khi tin cậy vào bản sao lưu cho dữ liệu thật (xem `docs/Luu_Y_Cho_PO_S3.md`, mục 6.8).

## 8. Kiểm tra sau khi cài

1. Đăng nhập bằng tài khoản Quản trị: thấy cửa sổ "BlueMoon - Quản lý chung cư" và dòng "Xin chào, Quản trị hệ thống (Quản trị hệ thống)" ở cuối cửa sổ.
2. Đổi mật khẩu (Hệ thống > Đổi mật khẩu...).
3. Tạo một tài khoản Thủ quỹ (Hệ thống > Quản lý tài khoản... > Thêm tài khoản), đăng xuất rồi đăng nhập thử bằng tài khoản đó: menu Hệ thống chỉ còn Đổi mật khẩu, Đăng xuất, Thoát.
4. Chạy thử **Hệ thống > Sao lưu dữ liệu...** một lần và mở thư mục kiểm tra có tệp `.bmbak`.
5. (Tùy chọn) Chạy lệnh test để chắc bản build đúng: `./mvnw test` (kết quả mong đợi: `BUILD SUCCESS`; số test và kết quả mới nhất ở `docs/Ket_Qua_Kiem_Thu_Cuoi_S3.md`).

## 9. Xử lý sự cố thường gặp

| Hiện tượng | Nguyên nhân thường gặp | Cách xử lý |
|---|---|---|
| Hộp thoại **"BlueMoon - không khởi động được"**: "Không kết nối được cơ sở dữ liệu MySQL. ... Chi tiết kỹ thuật: ..." | MySQL chưa chạy; chưa tạo cơ sở dữ liệu `bluemoon`; `db.url`, `db.user`, `db.password` sai; không có file cấu hình ở thư mục chạy lệnh; người dùng MySQL thiếu quyền | Kiểm tra từng ý. Dòng "Chi tiết kỹ thuật" là thông báo gốc của trình điều khiển MySQL (bằng tiếng Anh): đọc nó để biết sai ở đâu (từ chối quyền, không có cơ sở dữ liệu, không nối được máy chủ). Ứng dụng **chưa ghi nhật ký ra tệp**, nên đây là nơi duy nhất có chi tiết |
| "Chưa có tài khoản nào. Hãy đặt admin.password trong bluemoon.local.properties ..." | Lần chạy đầu mà chưa đặt `admin.password`, hoặc file cấu hình không được tìm thấy ở thư mục chạy lệnh | Đặt `admin.password` rồi chạy lại. Kiểm tra bạn đang đứng đúng thư mục, hoặc dùng `-Dbluemoon.config=...` |
| "admin.password phải có ít nhất 8 ký tự." | Mật khẩu quản trị ngắn hơn `auth.min-password-length` | Đặt mật khẩu dài hơn |
| "Giá trị cấu hình backup.schedule phải là off hoặc daily, hiện là: ..." | Viết sai giá trị lịch sao lưu | Sửa thành `off` hoặc `daily` |
| "Giá trị cấu hình auth.... phải là số nguyên, hiện là: ..." | Khóa `auth.*` có chữ | Sửa thành số nguyên |
| "Không đọc được file cấu hình ..." | File cấu hình có nhưng không đọc được (quyền, đang bị khóa) | Kiểm tra quyền đọc file |
| **`--demo` làm ứng dụng đóng** với "Đã có dữ liệu hộ gia đình, không nạp dữ liệu giả để tránh trùng lặp." | Cơ sở dữ liệu đã có hộ (đã nạp `--demo` trước đó hoặc đã nhập thật) | Chạy lại **không** có cờ `--demo`. (Khác với `--demo-large`, cờ `--demo` hiện chưa biến lỗi này thành hộp thoại thông tin: đây là chỗ hai cờ cư xử khác nhau, đã ghi ở `docs/Ket_Qua_Kiem_Thu_Cuoi_S3.md`) |
| `--demo-large` báo đã có dữ liệu giả lớn, hoặc báo trùng khoản thu "Phí vệ sinh", "Phí an ninh", "Quỹ khuyến học" | Đã nạp bộ lớn trước đó, hoặc đã có khoản thu trùng tên và kỳ với bộ này | Hộp thoại chỉ thông báo; ứng dụng vẫn chạy với dữ liệu hiện có. Muốn nạp lại phải dùng cơ sở dữ liệu sạch |
| Đăng nhập: "Đăng nhập tạm thời bị khóa do nhập sai nhiều lần. Vui lòng thử lại sau." | Sai mật khẩu liên tiếp `auth.max-failed-attempts` lần | Chờ `auth.lock-minutes` phút, hoặc nhờ Quản trị khác vào **Quản lý tài khoản > Đặt lại mật khẩu...** (đặt lại sẽ gỡ khóa) |
| Đăng nhập: "Tên đăng nhập hoặc mật khẩu không đúng." dù chắc chắn đúng | Tài khoản đã bị Quản trị **vô hiệu hóa** (cùng thông báo chung, để không lộ lý do), hoặc gõ nhầm | Nhờ Quản trị kiểm tra trạng thái ở Quản lý tài khoản và **Kích hoạt lại** nếu cần |
| Thông báo "Không truy cập được cơ sở dữ liệu. Hãy kiểm tra MySQL đã chạy và cấu hình kết nối." giữa lúc đang làm việc | Mất kết nối MySQL | Kiểm tra MySQL và mạng; thao tác đó chưa được ghi, hãy làm lại sau khi nối lại |
| Chữ "Cảnh báo: sao lưu tự động chưa ổn" màu đỏ cuối cửa sổ | Bản sao lưu tự động gần nhất cũ hơn một ngày, hoặc lần tự động gần nhất bị lỗi, hoặc thư mục `backup.dir` không ghi được | Rê chuột vào chữ đỏ để đọc nguyên nhân. Kiểm tra thư mục còn tồn tại, còn dung lượng, có quyền ghi; sao lưu bằng tay ở menu Hệ thống; kiểm tra ứng dụng có chạy đủ lâu trong ngày. Nếu không muốn sao lưu tự động: `backup.schedule=off` (cảnh báo cũng tắt theo) |
| Khôi phục: "Khôi phục không thành công; dữ liệu hiện tại được giữ nguyên. ..." | Tệp do phiên bản khác, hoặc đã bị sửa, hoặc cấu trúc bảng khác | Thử một tệp sao lưu khác; dữ liệu hiện tại **không** bị đổi |
| Khôi phục: "Tệp sao lưu đã thay đổi kể từ lúc xem trước. Hãy chọn tệp và xem trước lại ..." | Tệp bị đổi giữa lúc xem trước và lúc bấm khôi phục | Chọn lại tệp và xem trước lại |
| Khôi phục: "Tệp sao lưu quá lớn (tối đa 256 MB)." | Giới hạn của ứng dụng | Với 500 hộ tệp chỉ vài MB nên chưa chạm; tệp quá lớn cần xử lý ngoài ứng dụng |
| Sao lưu: "Không ghi được tệp sao lưu vào thư mục ..." | Thư mục không tồn tại, hết dung lượng, không có quyền ghi | Chọn thư mục khác hoặc cấp quyền |
| Hộp thoại hoặc hộp chọn tệp còn chữ tiếng Anh | Ứng dụng đặt chữ tiếng Việt cho các nút chuẩn của Swing (Đồng ý, Hủy, Có, Không, hộp chọn tệp), nhưng chưa được xem bằng mắt; giao diện của hệ điều hành có thể không áp dụng hết | Không ảnh hưởng chức năng; ghi lại để nhóm xử lý |
| Máy không có mạng, `./mvnw` không tải được Maven | Lần chạy đầu cần Internet | Chạy lần đầu có mạng. Cờ `-o` chỉ dùng khi thư mục `.m2` đã đủ thư viện |

## 10. Những điều tài liệu này chưa kiểm chứng

- Chưa cài và chạy trên MySQL 8 thật (mọi test dùng H2 ở chế độ MySQL): đặc biệt là việc tạo chỉ mục qua `DatabaseMetaData`, mã lỗi trùng tên chỉ mục, bộ đếm tự tăng sau khôi phục, hành vi `LIKE` theo collation `utf8mb4_unicode_ci`.
- Chưa có người làm theo tài liệu này trên một máy sạch.
- Giao diện Swing chưa được mở bằng mắt (hộp thoại chọn tệp, hộp thoại xác nhận khôi phục, thanh trạng thái cảnh báo).
- Chưa thử sao lưu, khôi phục trên dữ liệu lớn `--demo-large`.
<!-- <<< [S3-T43] kết thúc -->
