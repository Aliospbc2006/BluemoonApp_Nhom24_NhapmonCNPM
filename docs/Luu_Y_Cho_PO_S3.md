# Các điểm cần PO quyết định – Sprint 3 – BẢN NHÁP

> Đề xuất do người viết mã soạn. **Chưa được Product Owner (Thanh Tuấn) xác nhận.** Mọi giá trị "mặc định đã chọn" dưới đây chỉ là ĐỀ XUẤT để mã chạy được;
> khi PO đổi ý chỉ cần sửa ở chỗ được nêu. Các khối việc sau của Sprint 3 **nối thêm phần của mình vào cuối file**, mỗi khối một vùng đánh dấu riêng.

<!-- >>> [S3-T02][S3-T03] bắt đầu: điểm cần PO quyết định của khối 1 (US-27 tìm hộ gia đình) -->
## Khối 1 – Tìm hộ gia đình (US-27)

### 1.1 Cách khớp từ khóa (AC-US27-01, AC-US27-02) — chờ PO xác nhận
Đã chọn: khớp khi số căn hộ **hoặc** tên chủ hộ **chứa** từ khóa ở bất kỳ vị trí nào (không chỉ đầu chuỗi), **không phân biệt hoa thường và dấu tiếng Việt** (gõ "nguyen" tìm được "Nguyễn", "dang" tìm được "Đặng").
Số căn hộ còn khớp khi bỏ dấu gạch và khoảng trắng: "a101" và "a 101" tìm được "A-101". Hệ quả: từ khóa ngắn như "1" khớp mọi căn hộ có chữ số 1; kết quả luôn theo thứ tự số căn hộ nên hộ khớp chính xác không được đẩy lên đầu.
Phương án khác: chỉ khớp chính xác số căn hộ, hoặc xếp hộ khớp chính xác lên đầu. Nơi sửa: `HouseholdSearchService.matches` và `search`.

### 1.2 Chỉ tìm theo tên CHỦ HỘ (AC-US27-02)
Đã chọn: "tên chủ hộ" là cột `owner_name` của bảng hộ gia đình. Tên các nhân khẩu khác trong hộ **không** được tìm ở màn hình này (việc tìm nhân khẩu là US-28, S3-T19 đến T21).

### 1.3 Thứ tự "theo số căn hộ" (AC-US27-04) — chờ PO xác nhận
Đã chọn: thứ tự **tự nhiên** (số được so theo giá trị: "2A" trước "10A", "A-9" trước "A-10"; không phân biệt hoa thường; chữ số đứng trước chữ ở cùng vị trí). AC chỉ nói "theo thứ tự số căn hộ".
Màn hình Hộ gia đình của Sprint 1 vẫn sắp theo thứ tự chữ (`ORDER BY apartment_number`), nên hai màn hình có thể khác thứ tự khi số căn hộ có số chữ số khác nhau (ví dụ "A-9" và "A-10"). Dữ liệu trình diễn không bị ảnh hưởng.
Nơi sửa: `HouseholdSearchService.naturalCompare` và `BY_APARTMENT`.

### 1.4 "Tổng số tiền còn nợ hiện tại" gồm những gì (AC-US27-01) — chờ PO xác nhận
Đã chọn, thống nhất với `PaymentService` của Sprint 2: chỉ khoản thu **bắt buộc**; mỗi khoản = phải đóng trừ thanh toán còn hiệu lực (thanh toán đã hủy không tính); **mọi kỳ** của hộ cộng lại (không giới hạn theo tháng);
khoản tự nguyện không phải nợ; khoản phải thu của khoản thu **đã ngừng áp dụng vẫn được tính** (cùng giả định C6 trong `Luu_Y_Cho_PO_S2.md`: nếu PO quyết định loại thì phải sửa ở CẢ `PaymentDao.mandatoryBalances` / `outstanding` và `HouseholdSearchDao.totalOutstandingByHousehold`).
Hộ chưa có khoản phải thu nào (chưa sinh) hiển thị nợ 0, giống `PaymentService.totalOutstanding`.

### 1.5 Quyền xem số nợ trong kết quả tìm hộ
Đã chọn: không thêm quyền mới. `HouseholdSearchService` yêu cầu `HOUSEHOLD_VIEW` (tìm hộ) **và** `FEE_VIEW` (có số nợ). Hiện Thủ quỹ và Quản trị có cả hai nên không đổi gì; nếu PO tạo vai trò chỉ được xem hộ mà không được xem khoản thu thì cần quyết định: ẩn cột nợ hay cho vai trò đó xem nợ.
Xem `Ma_Tran_Vai_Tro_S3.md`.

### 1.6 Hiệu năng (NFR-006.2, mục tiêu 3 giây, chưa chốt)
Từ khóa được lọc trong Java sau khi đọc toàn bộ hộ, và tổng nợ tính bằng một truy vấn tổng hợp cho mọi hộ. Chưa đo trên dữ liệu lớn: việc đo (khoảng 500 hộ, trên H2 chứ chưa phải MySQL) thuộc S3-T31.
<!-- <<< [S3-T02][S3-T03] kết thúc -->












