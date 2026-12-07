-- >>> [S3-T30] bắt đầu: chỉ mục cho các cột được tìm kiếm / lọc (US-39)
-- [S3-T30] Chỉ mục bổ sung cho các cột mà màn hình tìm kiếm và danh sách của Sprint 3 lọc hoặc nối bảng theo.
-- CÁCH CHẠY (khác các script bảng): file này chỉ chứa câu CREATE INDEX thuần, KHÔNG có IF NOT EXISTS vì MySQL 8 không hỗ trợ cú pháp đó (H2 thì có,
-- nên kiểm thử trên H2 không phát hiện được lỗi nếu dùng). SchemaLoader.createIndexes kiểm tra chỉ mục đã có chưa bằng DatabaseMetaData.getIndexInfo rồi mới
-- chạy từng câu, nên chạy lại nhiều lần an toàn. Đừng chạy file này trực tiếp nhiều lần bằng công cụ dòng lệnh MySQL (lần hai sẽ báo "Duplicate key name").
-- Mỗi câu có dạng: CREATE INDEX tên_chỉ_mục ON tên_bảng (cột, ...) (đúng một dòng, bộ nạp kiểm tra dạng này).
--
-- Đã kiểm tra các chỉ mục SẴN CÓ (không tạo lại):
--   households.apartment_number : UNIQUE uq_households_apartment (script 02)
--   residents.household_id, movements.resident_id, temporary_periods.resident_id : khóa ngoại (MySQL InnoDB và H2 tự tạo chỉ mục cho khóa ngoại)
--   receivables (household_id, fee_id, period_key) : UNIQUE (script 08), phục vụ tìm theo hộ
--   payments.household_id, payments.fee_id, payments.receivable_id, payment_revisions.payment_id : khóa ngoại
--   fees (name_key, period_key) : UNIQUE (script 06); fee_price_versions (fee_id, effective_from) : chỉ mục ix_price_versions_fee_from (script 07)
--   accounts.username : UNIQUE (script 01)
-- Lưu ý: tìm hộ / tìm nhân khẩu hiện lọc bằng LIKE '%từ khóa%' (hộ) hoặc trong Java sau khi bỏ dấu (nhân khẩu), nên chỉ mục trên tên chủ hộ và họ tên chủ yếu
-- giúp sắp xếp và nối bảng, KHÔNG giúp so khớp chứa chuỗi; xem docs/Ghi_Chu_Ma_S3.md mục 8 và docs/Luu_Y_Cho_PO_S3.md mục 8.
-- Tên chủ hộ (tìm hộ, sắp xếp)
CREATE INDEX ix_households_owner_name ON households (owner_name);
-- Họ tên nhân khẩu (tìm nhân khẩu, sắp xếp)
CREATE INDEX ix_residents_full_name ON residents (full_name);
-- Khoản phải thu của một khoản thu và kỳ (xem theo khoản thu, sinh trùng kỳ, danh sách hộ chưa đóng)
CREATE INDEX ix_receivables_fee_period ON receivables (fee_id, period_key);
-- Thanh toán còn hiệu lực của một khoản phải thu (tổng đã nộp, trạng thái đóng phí, tổng nợ, thống kê)
CREATE INDEX ix_payments_receivable_status ON payments (receivable_id, payment_status);
-- Thanh toán theo ngày nộp (sắp xếp lịch sử, lọc theo thời gian)
CREATE INDEX ix_payments_paid_on ON payments (paid_on);
-- Thanh toán theo khoản thu và kỳ (lọc danh sách thanh toán, thống kê đóng góp)
CREATE INDEX ix_payments_fee_period ON payments (fee_id, period_label);
-- Khoản thu theo kỳ (lọc theo kỳ, thống kê theo tháng)
CREATE INDEX ix_fees_period ON fees (period_key);
-- <<< [S3-T30] kết thúc
