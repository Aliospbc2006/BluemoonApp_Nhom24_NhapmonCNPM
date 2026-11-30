# Bản ghi kết quả kiểm thử tự động – Sprint 2

> Các khối việc Sprint 2 **nối thêm phần của mình vào cuối file**. Số đếm được đọc từ `Backend/target/surefire-reports` sau lệnh `./mvnw -q -B clean test`; các bảng dưới đây do người viết mã tổng hợp tay từ kết quả đó (không sinh tự động như bản Sprint 1).

<!-- >>> [S2-T04][S2-T08] bắt đầu: bản ghi kiểm thử của khối A (US-16, US-17) -->
## Khối A – Khoản thu (S2-T04, S2-T08)

| Mục | Giá trị |
|---|---|
| Môi trường | **H2 chế độ MySQL (bộ nhớ), KHÔNG phải MySQL thật**; script `06`, `07`, `91` chưa kiểm chứng trên MySQL 8 |
| Tổng số test sau khi thêm khối A | 123 (86 của Sprint 1 + 37 của khối A), 0 lỗi, 0 bỏ qua |
| Phạm vi | Tầng service / DAO. Giao diện Swing chỉ biên dịch, **chưa chạy thử bằng tay**. Không thay thế nghiệm thu PO (S2-T43) |

| Task | Lớp test | Số test | AC được phủ |
|---|---|:-:|---|
| S2-T04 | `FeeCreateTest` | 16 | AC-US16-01 (2), AC-US16-02 (3), AC-US16-03 (2), AC-US16-04 (4), kiểm tra theo loại, định dạng VND, quyền (T02/T03) |
| S2-T05 | `FeePriceVersionTest` | 6 | quy tắc dữ liệu phiên bản đơn giá, dữ liệu giả Sprint 2 |
| S2-T08 | `FeeEditTest` | 15 | AC-US17-01 (5), AC-US17-02 (4), AC-US17-03 (4), quyền (2) |

Giới hạn của biên bản: AC-US17-01/02 được kiểm thử bằng bảng giả lập `sim_receivables` và cổng `FeeUsageGate`, vì bảng khoản phải thu / thanh toán thuộc khối sau. [S2-T42 sửa] Khối B đã nối bảng thật và bổ sung test (xem khối B: `ReceivableGenerateTest.ac_US17_*` và khối C).
Không có kết quả nghiệm thu, không có số liệu đo bằng tay trong mục này.
<!-- <<< [S2-T04][S2-T08] kết thúc -->

<!-- >>> [S2-T14][S2-T16] bắt đầu: bản ghi kiểm thử của khối B (US-19, US-20) -->
## Khối B – Khoản phải thu và diễn giải (S2-T14, S2-T16)

| Mục | Giá trị |
|---|---|
| Môi trường | **H2 chế độ MySQL (bộ nhớ), KHÔNG phải MySQL thật**; script `08` và phần dữ liệu giả mới trong `91` chưa kiểm chứng trên MySQL 8 |
| Tổng số test sau khi thêm khối B | **153** (123 của Sprint 1 + khối A, cộng 30 của khối B), 0 lỗi, 0 bỏ qua; đếm từ `Backend/target/surefire-reports/*.txt` sau `./mvnw -q -B clean test` |
| Phạm vi | Tầng service / DAO trên bộ dữ liệu trình diễn (`90_` + `91_`). Giao diện Swing chỉ biên dịch (riêng `ReceivablePanel` đã dựng thử không giao diện), **chưa chạy thử bằng tay**. Không thay thế nghiệm thu PO (S2-T43) |
| Quy tắc làm tròn | Test dùng quy tắc mặc định **đề xuất, chờ PO chốt** (`VND_HALF_UP`, xem `Luu_Y_Cho_PO_S2.md` B1); khi PO chốt quy tắc khác, các test có số lẻ (`ReceivableCalculatorTest`, `ac_US19_01_fractional_amounts_are_rounded`, `ac_US20_01_explanation_describes_rounding`) phải cập nhật |

| Task | Lớp test | Số test | AC được phủ |
|---|---|:-:|---|
| S2-T09, S2-T11 | `ReceivableCalculatorTest` | 7 | phép tính diện tích × đơn giá, 4 quy tắc làm tròn trên cùng phép nhân, FIXED, diện tích không hợp lệ, giá trị lớn nhất |
| S2-T14 | `ReceivableGenerateTest` | 16 | AC-US19-01 (4), AC-US19-02 (4), AC-US19-03 (4), quyền (1), AC-US17-01/02/03 trên bảng thật (3) |
| S2-T16 | `ReceivableExplainTest` | 7 | AC-US20-01 (4), AC-US20-02 (3) |

Giới hạn của biên bản:
- **AC-US19-03 chạy với ràng buộc diện tích của bảng `households` được nới ngay trong test** (`ALTER TABLE ... DROP CONSTRAINT ck_households_area` và cho phép NULL, chỉ trên H2). Với lược đồ thật của Sprint 1 không thể có hộ thiếu / bằng 0 diện tích; test mô phỏng dữ liệu cũ để chứng minh service bỏ qua và cảnh báo.
- AC-US17-01 (đổi đơn giá và sửa diện tích không đổi khoản phải thu đã có) và AC-US17-02 (khoản thu đã có khoản phải thu bị từ chối xóa bằng `ValidationException`, không phải lỗi CSDL) nay đã được kiểm thử trên **bảng thật** `receivables`, bổ sung cho phần bảng giả lập của khối A.
- Chưa có test đồng thời hai người cùng sinh (ràng buộc UNIQUE chỉ được kiểm thử bằng cách chèn trực tiếp qua DAO).
- Không có kết quả nghiệm thu, không có số liệu đo bằng tay trong mục này.
<!-- <<< [S2-T14][S2-T16] kết thúc -->

<!-- >>> [S2-T22][S2-T25][S2-T28] bắt đầu: bản ghi kiểm thử của khối C (US-21, US-22, US-23) -->
## Khối C – Thanh toán (S2-T22, S2-T25, S2-T28)

| Mục | Giá trị |
|---|---|
| Môi trường | **H2 chế độ MySQL (bộ nhớ), KHÔNG phải MySQL thật**; script `09` và 6 câu INSERT thanh toán trong `91` chưa kiểm chứng trên MySQL 8 |
| Tổng số test sau khi thêm khối C | **188** (153 của Sprint 1 + khối A + khối B, cộng 35 của khối C), 0 lỗi, 0 bỏ qua; đếm từ `Backend/target/surefire-reports/*.txt` sau `./mvnw -q -B clean test` |
| Phạm vi | Tầng service / DAO trên bộ dữ liệu trình diễn (`90_` + `91_`), thủ quỹ đã đăng nhập. Giao diện Swing: `PaymentFormDialog` chỉ biên dịch; `PaymentPanel`, `ReceivablePanel` đã dựng thử không giao diện và in đúng dữ liệu, **chưa chạy thử bằng tay**. Không thay thế nghiệm thu PO (S2-T44) |

| Task | Lớp test | Số test | AC được phủ |
|---|---|:-:|---|
| S2-T22 | `PaymentRecordTest` | 13 | AC-US22-01 (2), AC-US22-02 (2), AC-US22-03 (4), AC-US22-04 (2, chỉ luồng thiết kế, xem dưới), quyền / người ghi / lịch sử (3) |
| S2-T25 (cùng T19, T20, T23, T24) | `PartialPaymentTest` | 11 | AC-US23-01 (2), AC-US23-02 (1), AC-US23-03 (2); hàm trạng thái `CollectionStatus` (1); trạng thái "Đóng một phần" trên truy vấn của màn hình (2); nợ gồm khoản một phần (1); khóa chống ghi chồng hai luồng (1); tính lại sau khi một dòng bị hủy (1) |
| S2-T28 (cùng T26, T27) | `VoluntaryPaymentTest` | 11 | AC-US21-01 (2), AC-US21-02 (3, gồm loại khoản tự nguyện khỏi nợ chung), AC-US21-03 (4), khoản tự nguyện ngừng áp dụng / không xóa được khi có đóng góp (2) |

Giới hạn của biên bản:
- **AC-US22-04 KHÔNG được đo bằng JUnit.** Điều kiện của AC là số bước thao tác của một người không phải lập trình viên, chỉ đo được bằng người thật (S2-T21, **CHƯA THỰC HIỆN**, mẫu ở `Luu_Y_Cho_PO_S2.md` mục C8). Hai test `ac_US22_04_*` chỉ chứng minh rằng luồng "chọn hộ + chọn khoản thu + xác nhận" chạy được nhờ gợi ý điền sẵn (`suggestForm`) và gợi ý đúng số còn lại; không có số bước nào được ghi nhận ở đây.
- Test khóa chống ghi chồng (`concurrent_payment_waits_for_lock_and_cannot_overpay`) dùng hai luồng trên H2: một luồng giữ khóa `FOR UPDATE` 0,6 giây, luồng kia ghi nhận cùng lúc. Đã thử bỏ `FOR UPDATE` thì test thất bại (nên test có phân biệt được); chưa thử trên MySQL / InnoDB và chưa thử nhiều kết nối thật.
- Chưa có test từ chối vì thiếu quyền `PAYMENT_RECORD` (`AccessDeniedException`): hai vai trò hiện có đều có quyền này (xem `Ma_Tran_Vai_Tro_S2.md` khối C). Chỉ có test chưa đăng nhập.
- Lúc khối C viết, phần sửa / hủy thanh toán và biên lai (US-25, US-26) chưa có ([S2-T42 sửa] khối D đã làm, xem khối D bên dưới); test `cancelled_payment_is_excluded_when_recomputing` chỉ mô phỏng hủy bằng cách đổi cột `payment_status` để chứng minh hàm tính lại dùng được cho khối D.
- Không có kết quả nghiệm thu, không có số liệu đo bằng tay trong mục này.
<!-- <<< [S2-T22][S2-T25][S2-T28] kết thúc -->



