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




