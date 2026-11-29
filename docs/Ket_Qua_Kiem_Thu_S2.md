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





