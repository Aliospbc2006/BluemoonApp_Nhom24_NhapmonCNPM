<!-- >>> [S3-T45] bắt đầu: kết quả kiểm thử cuối Sprint 3 và danh sách lỗi, việc còn mở (BẢN NHÁP) -->
# Kết quả kiểm thử cuối Sprint 3 và danh sách việc còn mở – BẢN NHÁP

> **Đọc trước.** File này tổng hợp số liệu của lần chạy cuối và liệt kê trung thực những gì **chưa** được kiểm chứng. Không có chỗ nào ở đây khẳng định "đạt" cho điều chưa ai kiểm. Ba giới hạn lớn nhất:
> 1. Mọi kiểm thử chạy trên **H2 trong bộ nhớ, ở chế độ MySQL**; **chưa từng chạy trên MySQL 8 thật**.
> 2. Giao diện Swing **chưa từng được mở và xem bằng mắt**; không có kiểm thử tự động cho giao diện (module Frontend có 0 test).
> 3. **Tác dụng của chỉ mục chưa chứng minh được** (xem mục 4).
>
> Chi tiết theo khối nằm ở `Ket_Qua_Kiem_Thu_S3.md`, `Ket_Qua_Hoi_Quy_S3.md`, `Ra_Soat_Chu_Va_Thong_Bao_S3.md`; các điểm chờ PO ở `Luu_Y_Cho_PO_S3.md`.

## 1. Số liệu lần chạy cuối

| Lệnh | Kết quả |
|---|---|
| `./mvnw -o test` (thư mục `sprint3_code`) | **418 test, 0 thất bại, 0 lỗi, 0 bỏ qua; `BUILD SUCCESS`**, kết thúc 2026-11-26 23:17 (+07:00), chạy sau khi đã viết xong cả bốn tài liệu. Cả ba module `SUCCESS` (Backend 418 test; Frontend 0 test). Hai lần chạy trước đó trong cùng ngày (21:59 và 22:16) cũng ra 418 |
| `node tools/check_regions_s3.js` | Xem mục 6 |

Máy chạy: Windows 11, Java 25.0.1, 16 luồng, H2 2.2.224 ở chế độ MySQL, JUnit 5.10.2. Mã nhắm tới Java 17 (`maven.compiler.release=17`) nhưng **chưa chạy trên JDK 17**.

Chỉ số 418 lấy từ dòng tổng của Maven. Trong `Backend/target/surefire-reports` còn vài tệp XML cũ của các lớp thử tạm từ lần chạy trước; đừng cộng thư mục đó.

## 2. Kết quả theo story đã xếp Sprint

Cột "Test tự động" là các lớp test có nhắc mã story hoặc mã tiêu chí của story đó (số trong ngoặc là **số test cả lớp**, một lớp có thể phục vụ nhiều story nên **không cộng theo cột**). Cột "Kiểm bằng" cho biết loại bằng chứng. "Test xanh" nghĩa là các test đó xanh trên H2; **không** có nghĩa tiêu chí đã được người thật nghiệm thu.

| Sprint | Story | Nội dung | Test tự động | Kiểm bằng | Còn thiếu |
|---|---|---|---|---|---|
| S1 | US-01 | Đăng nhập | AuthServiceTest (13), RegressionSprint1Test (16) | Test xanh, tầng service | Màn hình đăng nhập chưa xem bằng mắt |
| S1 | US-02 | Bảo vệ đăng nhập, khóa tạm thời | AuthServiceTest, PasswordHasherTest (4), RegressionSprint1Test | Test xanh | Giá trị 5 lần, 15 phút chờ PO |
| S1 | US-03 | Đổi mật khẩu | ChangePasswordTest (7) | Test xanh | Không buộc đổi ở lần đầu (chưa làm) |
| S1 | US-05 | Vai trò và quyền | PermissionTest (7), PermissionAuditTest (10), RegressionSprint1Test | Test xanh; kiểm bằng phản chiếu mọi hàm service | Ma trận quyền chờ PO (OQ-04) |
| S1 | US-06 | Thêm hộ | HouseholdAddTest (6) | Test xanh | |
| S1 | US-07 | Chi tiết hộ và nhân khẩu | HouseholdDetailTest (3) | Test xanh | |
| S1 | US-08 | Sửa hộ | HouseholdEditTest (5) | Test xanh | |
| S1 | US-10 | Thêm nhân khẩu | ResidentAddTest (5), ResidentListTest (1) | Test xanh | |
| S1 | US-11 | Sửa nhân khẩu | ResidentEditTest (4), ResidentBirthDateGuardTest (4) | Test xanh (L-01 đã sửa) | |
| S1 | US-12 | Biến động nhân khẩu | MovementServiceTest (17) | Test xanh | |
| S1 | US-14 | Tạm trú, tạm vắng | TemporaryPeriodServiceTest (7) | Test xanh | Đợt chồng ngày vẫn lưu được (O-02, chờ PO) |
| S2 | US-16 | Tạo khoản thu | FeeCreateTest (16), FeeLedgerGuardTest (3) | Test xanh | |
| S2 | US-17 | Sửa đơn giá, hạn nộp; ngừng áp dụng | FeeEditTest (15), FeePriceVersionTest (6) | Test xanh | |
| S2 | US-19 | Sinh khoản phải thu | ReceivableGenerateTest (16), ReceivableCalculatorTest (7) | Test xanh | Quy tắc làm tròn chờ PO |
| S2 | US-20 | Xem cách tính | ReceivableExplainTest (7) | Test xanh | |
| S2 | US-21 | Đợt đóng góp tự nguyện | VoluntaryPaymentTest (11) | Test xanh | |
| S2 | US-22 | Ghi nhận thanh toán | PaymentRecordTest (13), WriteIsolationTest (8) | Test xanh; thử đồng thời **trong một máy** | Chưa thử nhiều máy, MySQL thật |
| S2 | US-23 | Thanh toán một phần | PartialPaymentTest (11) | Test xanh | |
| S2 | US-25 | Biên lai | PaymentReceiptTest (5) | Test xanh trên nội dung văn bản | **Chưa in thử trên máy in thật** |
| S2 | US-26 | Sửa, hủy thanh toán | PaymentCorrectionTest (19) | Test xanh | Quy tắc tính lại chờ PO |
| S2/S3 | US-41 | Quản lý tài khoản | AccountManageTest (19) | Test xanh | Phiên đang mở không bị thu hồi (O-01) |
| S3 | US-27 | Tìm hộ | HouseholdSearchTest (12) | Test xanh | O-05, O-5 |
| S3 | US-28 | Tìm nhân khẩu | ResidentSearchTest (9) | Test xanh | |
| S3 | US-29 | Khoản thu và lịch sử thanh toán của hộ | HouseholdFeeOverviewTest (11) | Test xanh | |
| S3 | US-31 | Hộ chưa đóng | UnpaidHouseholdTest (8) | Test xanh | |
| S3 | US-32 | Thống kê thu phí | FeeStatisticsTest (8), FeeStatisticsReconciliationTest (2), FeeStatisticsSnapshotTest (2) | Test xanh | |
| S3 | US-33 | Thống kê đóng góp tự nguyện | ContributionStatisticsTest (9) | Test xanh | |
| S3 | US-35 | Che số giấy tờ | IdNumberMaskTest (10) | Test xanh | Việc xem số đầy đủ chưa ghi nhật ký |
| S3 | US-38 | Sao lưu, khôi phục | BackupRestoreTest (13), BackupHardeningTest (6), BackupSchedulerTest (6), BackupSchedulerGuardTest (4) | Test xanh | **Chưa chạy trên MySQL 8 thật**; nhánh phân quyền tệp POSIX chưa thử; chưa có HMAC; không giữ N bản |
| S3 | US-39 | Hiệu năng, dữ liệu lớn, chỉ mục | LargeDemoDataTest (9), IndexSchemaTest (6), ResponseTimeTest (1) | Test xanh trên H2 | Mục 4 |
| S3 | US-40 | Tiếng Việt, tiền, thông báo | RegressionSprint3Test (12) và rà soát đọc mã ở `Ra_Soat_Chu_Va_Thong_Bao_S3.md` | Test xanh cho chữ không lộ mã kỹ thuật; còn lại là **đọc mã** | **AC-US40-04 cần người đọc, chưa kiểm**; chữ nút chuẩn Swing chưa xem bằng mắt (R-04) |

Test tổng hợp không gắn riêng một story: SchemaAndSeedTest (7), EndToEndSprint2Test (1), RegressionSprint2Test (9), ReviewOpusFixesTest (8). Tổng các lớp trong lần chạy là 418 test.

**Story chưa xếp Sprint nên chưa kiểm thử theo tiêu chí riêng:** US-04, 09, 13, 15, 18, 24, 30, 34, 36, 37 (xem `README.md` mục 7). Không tính các story này là đã làm. (PaymentReceiptTest có nhắc US-24 nhưng chỉ để ghi chú ranh giới.)

## 3. Điều kiện của phép kiểm và những gì phép kiểm KHÔNG cho thấy

| Giới hạn | Hệ quả |
|---|---|
| H2 ở chế độ MySQL, không phải MySQL 8 | Chưa kiểm: quy tắc so sánh chữ (collation `utf8mb4_unicode_ci`) khi tìm hộ, tạo chỉ mục qua `DatabaseMetaData`, bộ đếm tự tăng sau khôi phục, giao dịch khôi phục lớn, hành vi khóa dòng thật |
| Giao diện Swing chưa chạy bằng mắt, không có test giao diện | Chưa kiểm: bố cục, màu, hộp chọn tệp, hộp thoại xác nhận khôi phục, thanh trạng thái cảnh báo, in biên lai, chữ tiếng Việt của hộp thoại chuẩn |
| Chỉ có tầng service được đo thời gian | Số đo ở mục 5 **không gồm** giao diện Swing, mạng, MySQL |
| Chạy đồng thời chỉ trong một tiến trình | Chưa thử nhiều máy cùng ghi vào một MySQL |
| Chưa chạy trên JDK 17 | Mã biên dịch với `release 17` nhưng thử trên Java 25 |
| Chưa có người dùng thật thử | Hướng dẫn `Huong_Dan_Su_Dung.md`, `Huong_Dan_Cai_Dat.md` chưa ai làm theo trên máy sạch |

## 4. Chỉ mục và hiệu năng: chưa chứng minh được tác dụng

- Bảy chỉ mục ở `Database/12_chi_muc.sql` đã được kiểm là **tồn tại** sau khi tạo schema (IndexSchemaTest), **không** phải là chúng giúp truy vấn nhanh hơn.
- Tìm hộ, tìm nhân khẩu hiện tải hết hộ, nhân khẩu rồi lọc trong Java (để bỏ dấu), nên chỉ mục không giúp các đường này. Khi số hộ tăng nhiều lần thì chúng quét toàn bộ (`Luu_Y_Cho_PO_S3.md` mục 8.3).
- Chưa có phép so "có chỉ mục" với "không chỉ mục" trên MySQL thật, nên **không kết luận lợi ích của chỉ mục**.

## 5. Thời gian phản hồi (tầng service, H2 trong bộ nhớ, 500 hộ và 2.000 nhân khẩu)

Nguồn: tệp `Backend/target/response-time-s3.txt` do ResponseTimeTest sinh ra ở lần chạy 23:17; ngưỡng 3.000 ms, yêu cầu ít nhất 95% số lần trong ngưỡng. Kết quả: cả **13 lượt thao tác** đều **100% số mẫu trong ngưỡng**, ở cả phép đo một người dùng (30 mẫu mỗi lượt) và ba người dùng đồng thời (90 mẫu mỗi lượt). Mẫu chậm nhất của cả hai phép đo ở lần này là 171,4 ms (xem dòng tương ứng trong tệp; các lần chạy trước ra khoảng 87 đến 92 ms, nên số đo dao động nhiều giữa các lần chạy). Số này là **số đo trên H2 trong bộ nhớ, trên một máy phát triển**, không dùng để suy ra thời gian trên MySQL hay trên giao diện. Giá trị từng lượt thay đổi mỗi lần chạy vài mili giây. Mục tiêu 3 giây và cách đo chờ PO (`Luu_Y_Cho_PO_S3.md` mục 8.4).

## 6. Kiểm tra vùng đánh dấu task

Lệnh `node tools/check_regions_s3.js`, chạy ở lần cuối sau khi viết xong cả bốn tài liệu:

```
Đã quét 264 file; vùng S3: 234, vùng S1/S2: 442; dòng chứa mã vùng nhưng không bắt đầu bằng chú thích (bỏ qua): 3
(1)+(2) Vi phạm khớp cặp / lồng vùng: 0
(3) Task cần có vùng nhưng chưa có: không
```

Nghĩa là **0 vi phạm** khớp cặp hoặc lồng vùng và **mọi task cần vùng đều đã có** (T42, T43, T44, T45 có vùng trong tài liệu). Công cụ chỉ kiểm cách đánh dấu, **không** kiểm nội dung tài liệu đúng hay sai.

## 7. Danh sách lỗi và việc còn mở

**Mức độ là đề xuất của người viết tài liệu**, chưa được nhóm hay PO duyệt (Cao: có thể gây mất dữ liệu, mất quyền hoặc sai tiền; Vừa: sai lệch rõ nhưng có cách tránh; Thấp: chữ, tiện dụng, hiếm gặp). Chưa có lỗi nào mức Cao được biết; điều này chỉ nghĩa là chưa tìm thấy, **không** nghĩa là không có.

### 7.1 Lỗi và quan sát về chức năng

| Mã | Mô tả | Mức đề xuất | Trạng thái | Chi tiết ở |
|---|---|---|---|---|
| O-05 | Ô tìm của màn **Hộ gia đình** và **Nhân khẩu** (Sprint 1) chỉ không phân biệt hoa thường, không bỏ dấu và dấu gạch; màn **Tìm kiếm** và **Tìm nhân khẩu** (Sprint 3) thì có. Cùng từ khóa cho kết quả khác nhau | Vừa | **Mở**, chờ PO quyết định có thống nhất không | `Ket_Qua_Hoi_Quy_S3.md` mục 3.2; `Luu_Y_Cho_PO_S3.md` mục 9.6 và 10.4 |
| O-5 | `HouseholdSearchService.rows()` đòi `FEE_VIEW`, nên vai trò thiếu quyền này không dùng được cả màn Tìm kiếm | Thấp (hai vai trò hiện có đều có quyền này) | **Mở**, không sửa vì là quyết định phân quyền | `Ghi_Chu_Ma_S3.md` mục 10.3; `Luu_Y_Cho_PO_S3.md` mục 10.4 |
| Không có HMAC | Mã băm SHA-256 cuối tệp sao lưu không chống người cố ý sửa tệp rồi tính lại mã; ứng dụng chỉ chặn tệp không còn Quản trị nào hoạt động và hiện danh sách tài khoản khi xem trước (F-03, F-04) | Vừa (chỉ khi kẻ xấu chạm được tệp và đánh lừa Quản trị) | **Mở**, chờ PO quyết định HMAC | `Luu_Y_Cho_PO_S3.md` mục 10.1 |
| Không giữ N bản | Ứng dụng không tự xóa bản sao lưu cũ, không có chính sách giữ N bản | Thấp (nhưng thư mục sẽ đầy dần) | **Mở** | `Huong_Dan_Cai_Dat.md` mục 7.2; `Luu_Y_Cho_PO_S3.md` mục 6.3 |
| O-1 | Khôi phục từ chối tệp lớn hơn 256 MB | Thấp | Giới hạn đã biết, không sửa | `Luu_Y_Cho_PO_S3.md` mục 10.3 |
| O-2 | Khôi phục chỉ so **tên** cột, không so kiểu cột | Thấp | Giới hạn đã biết, không sửa | như trên |
| O-4 | Phiên đăng nhập trên máy khác vẫn còn sau khôi phục (mỗi máy giữ phiên riêng trong bộ nhớ) | Vừa | Giới hạn đã biết, không sửa; hướng dẫn dặn đóng ứng dụng ở các máy khác | như trên |
| O-01 | Phiên đang mở không bị kết thúc khi chính tài khoản đó bị vô hiệu hóa hoặc bị hạ vai trò | Vừa | Thiết kế từ Sprint 2, chờ PO | `Ket_Qua_Hoi_Quy_S3.md` mục 3.2; `Luu_Y_Cho_PO_S3.md` mục 9.7 |
| O-02 | Hai đợt tạm trú, tạm vắng của cùng một nhân khẩu chồng ngày vẫn lưu được | Thấp | Mở, chờ PO | `Ket_Qua_Hoi_Quy_S3.md` mục 3.2 |
| O-03 | Kỳ thu "13/2026" tạo được; thống kê xếp vào nhóm "kỳ không theo tháng" | Thấp | Mở, chờ PO | như trên |
| Nhật ký | Chưa có nhật ký thao tác (US-36, US-37 chưa xếp Sprint); việc xem số giấy tờ đầy đủ không được ghi lại | Vừa | **Mở** | `Luu_Y_Cho_PO_S3.md` mục 7.6; `README.md` mục 7 |
| Quản trị duy nhất quên mật khẩu | Không có cách đặt lại ngoài can thiệp vào cơ sở dữ liệu; không buộc đổi mật khẩu lần đầu | Vừa | **Mở** | `Luu_Y_Cho_PO_S2.md` mục E4; `Huong_Dan_Cai_Dat.md` mục 5 |
| Hai cờ demo | `--demo` khi đã có hộ hiện hộp thoại lỗi rồi **thoát**; `--demo-large` khi đã nạp chỉ hiện thông tin và chạy tiếp | Thấp | **Mở**, phát hiện khi viết tài liệu, không sửa mã ở khối 10 | `Huong_Dan_Cai_Dat.md` mục 9; `Ghi_Chu_Ma_S3.md` mục 11.2 |
| Nhãn "Tìm theo họ tên" | Màn Tìm nhân khẩu còn khớp ngày sinh và số căn hộ nhưng nhãn chỉ nói "họ tên" | Thấp | **Mở**, phát hiện khi viết tài liệu | `Huong_Dan_Su_Dung.md` mục 17 |
| Chú thích cũ | Javadoc lớp `MainFrame` vẫn gọi "Khoản thu, Tìm kiếm, Thống kê" là chỗ giữ chỗ | Thấp | **Mở** (chỉ là chú thích) | `Ghi_Chu_Ma_S3.md` mục 11.2 |

### 7.2 Rà soát chữ còn để lại (R-13 đến R-20, đều mức Thấp theo bảng rà soát)

| Mã | Nội dung | Trạng thái | Chi tiết ở |
|---|---|---|---|
| R-13 | Lỗi khởi động còn kèm "Chi tiết kỹ thuật" của MySQL (chưa có nhật ký tệp nên đây là cách chẩn đoán duy nhất) | Để lại, chờ PO | `Ra_Soat_Chu_Va_Thong_Bao_S3.md` |
| R-14 | Câu "Không tìm thấy ..." nêu nguyên nhân nhưng không nói cách khắc phục | Để lại | như trên |
| R-15 | "Số CCCD/CMND" ở ô nhập và "Số giấy tờ" ở cột: hai tên cho một dữ liệu | Để lại, chờ PO | như trên |
| R-16 | Kết quả phép nhân ở phần giải thích hiện đến 4 chữ số thập phân | Không phải lỗi | như trên |
| R-17 | "7.000 đ" thay vì "VND" | Để lại, chờ PO | như trên; `Luu_Y_Cho_PO_S3.md` mục 9.4 |
| R-18 | Thông báo lỗi tệp sao lưu hơi kỹ thuật (số dòng, "mã băm không khớp") | Để lại | như trên |
| R-19 | Nhãn `dd/MM/yyyy` bằng chữ tiếng Anh ở 9 ô | Để lại | như trên |
| R-20 | "Trạng thái" và "Tình trạng" là hai từ gần nghĩa trên cùng màn hình | Để lại | như trên |

### 7.3 Điều chưa kiểm chứng (không phải lỗi đã biết)

- Mọi thứ trong mục 3: MySQL 8 thật, giao diện bằng mắt, JDK 17, nhiều máy, người dùng thật.
- Tiêu chí AC-US40-04 (người dùng hiểu thông báo) cần người đọc.
- Nhánh đặt quyền tệp POSIX (`rw-------`) chưa thử, mới thử nhánh ACL Windows bằng `icacls`.
- Sao lưu và khôi phục trên dữ liệu lớn (`--demo-large`) và trên MySQL thật.
- In biên lai trên máy in thật.
- Lợi ích của chỉ mục (mục 4).
<!-- <<< [S3-T45] kết thúc -->
