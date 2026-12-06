# Bản ghi kết quả kiểm thử tự động – Sprint 3 – BẢN NHÁP

> **Bản nháp ghi kết quả chạy tự động, chờ người thật xác nhận.** Không có kết quả nghiệm thu, không có số liệu đo bằng tay trong file này. Các khối việc Sprint 3 **nối thêm phần của mình vào cuối file**.
> Số đếm được đọc từ `Backend/target/surefire-reports` sau lệnh `./mvnw -o -B test` (trong `sprint3_code`); các bảng do người viết mã tổng hợp tay từ kết quả đó.

<!-- >>> [S3-T04] bắt đầu: bản ghi kiểm thử của khối 1 (US-27 tìm hộ gia đình) -->
## Khối 1 – Tìm hộ gia đình (S3-T01 đến S3-T04)

| Mục | Giá trị |
|---|---|
| Môi trường | **H2 chế độ MySQL (bộ nhớ), KHÔNG phải MySQL thật**; câu SQL tổng hợp nợ của `HouseholdSearchDao` chưa kiểm chứng trên MySQL 8 |
| Tổng số test sau khi thêm khối 1 | **260** (248 của Sprint 1 + Sprint 2, cộng 12 của khối 1), 0 lỗi, 0 thất bại, 0 bỏ qua; `BUILD SUCCESS` |
| Phạm vi | Tầng service / DAO trên bộ dữ liệu trình diễn (`90_` + `91_`), thủ quỹ đã đăng nhập (`PaymentTestData.demo()`). Giao diện Swing `HouseholdSearchPanel` chỉ biên dịch, **chưa chạy thử bằng tay**. Không thay thế nghiệm thu PO |

| Task | Lớp test | Số test | AC được phủ |
|---|---|:-:|---|
| S3-T04 (kiểm thử logic của T01, T02, T03) | `HouseholdSearchTest` | 12 | AC-US27-01 (4), AC-US27-02 (2), AC-US27-03 (1), AC-US27-04 (3), quyền (1), chuẩn hóa chữ tìm kiếm (1) |

Chi tiết từng test:

| AC | Test | Kiểm tra |
|---|---|---|
| AC-US27-01 | `ac_us27_01_search_by_apartment_shows_total_outstanding` | Tìm theo số căn hộ trả đúng hộ và tổng còn nợ trên dữ liệu trình diễn: A-101 = 0 đ (đã đóng đủ), A-102 = 225.000 đ, B-201 = 150.000 đ, B-202 = 293.750 đ, C-301 = 550.000 đ; hiển thị bằng `Money.format` |
| AC-US27-01 | `ac_us27_01_apartment_match_ignores_case_dash_and_accepts_partial` | Không phân biệt hoa thường, bỏ gạch ("a101"), khớp một phần ("B-2", "a-10") theo thứ tự căn hộ |
| AC-US27-01 | `ac_us27_01_outstanding_counts_only_mandatory_and_ignores_cancelled_payments` | Khoản tự nguyện không phải nợ; cộng thêm khoản bắt buộc thứ hai; hủy một thanh toán làm nợ tăng lại |
| AC-US27-01 | `ac_us27_01_outstanding_equals_payment_service_for_every_household` | Tổng nợ từng hộ trùng `PaymentService.totalOutstanding` (cùng một quy tắc nợ) |
| AC-US27-02 | `ac_us27_02_search_by_owner_name_lists_every_match` | Tên đầy đủ hoặc một phần liệt kê MỌI hộ phù hợp ("Văn" 3 hộ, "Thị" 2 hộ) |
| AC-US27-02 | `ac_us27_02_name_match_ignores_case_and_diacritics` | Không phân biệt hoa thường và dấu, kể cả "Đặng Văn Đức", khoảng trắng thừa |
| AC-US27-03 | `ac_us27_03_no_result_has_not_found_message` | Không kết quả: danh sách rỗng và thông báo "Không tìm thấy hộ gia đình nào..." nêu từ khóa; `%`, `_` không khớp mọi thứ |
| AC-US27-04 | `ac_us27_04_listing_without_keyword_is_in_apartment_order` | Từ khóa rỗng / khoảng trắng / null = tất cả hộ theo thứ tự căn hộ |
| AC-US27-04 | `ac_us27_04_apartment_order_is_natural` | "2A" trước "10A", "A-9" trước "A-10"; hàm so sánh tự nhiên |
| AC-US27-04 | `ac_us27_04_empty_system_and_every_row_has_outstanding` | Chưa có hộ: rỗng, không lỗi; mọi dòng đều có tổng nợ không âm |
| Quyền | `search_requires_login_and_household_view` | Chưa đăng nhập bị từ chối; Thủ quỹ và Quản trị được dùng |
| (T02) | `search_text_folding` | `SearchText.fold` / `compact` |

Giới hạn của biên bản:
- Test chạy trên H2; chưa có lần chạy nào trên MySQL 8 (đặc biệt câu SQL tổng hợp nợ và việc đọc `SUM` kiểu `DECIMAL`).
- **Chưa kiểm thử "một truy vấn tổng hợp, không N+1" bằng việc đếm câu lệnh SQL**; đây là đặc tính của thiết kế (`HouseholdSearchDao.totalOutstandingByHousehold` chạy đúng một lần cho mỗi lần tải danh sách), được đọc từ mã chứ không do test khẳng định.
- Chưa kiểm thử quyền cho vai trò "có `HOUSEHOLD_VIEW` mà thiếu `FEE_VIEW`" vì hiện không có vai trò như vậy (xem `Ma_Tran_Vai_Tro_S3.md`).
- Chưa đo thời gian trên dữ liệu lớn (thuộc S3-T31); chưa mở giao diện bấm thử (không có người thật trong lần làm này).

Kiểm tra vùng đánh dấu (`node tools/check_regions_s3.js` trong `sprint3_code`, sau khối 1): **0 vi phạm khớp cặp / lồng vùng**; các task chưa có vùng là task của khối sau (chưa làm), không phải lỗi.
<!-- <<< [S3-T04] kết thúc -->















