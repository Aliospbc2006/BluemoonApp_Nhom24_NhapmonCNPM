-- >>> [S2-T01] bắt đầu: bảng khoản thu (fees)
-- [S2-T01] Bảng khoản thu. AC-US16: tên, loại (bắt buộc / tự nguyện), kỳ hoặc đợt thu, đơn giá, hạn nộp, trạng thái.
-- Quy tắc dữ liệu (kiểm tra ở FeeService, ràng buộc CHECK ở đây là lớp bảo vệ thứ hai):
--   * Khoản thu bắt buộc (MANDATORY) PHẢI có đơn giá > 0 và cách tính (calc_basis: PER_M2 = đơn giá nhân diện tích, FIXED = số tiền cố định mỗi hộ).
--   * Khoản thu tự nguyện (VOLUNTARY) KHÔNG có đơn giá và không có cách tính (không có số tiền cố định).
--   * Trùng khoản thu = cùng tên + cùng kỳ (không phân biệt hoa thường, khoảng trắng thừa): name_key / period_key là
--     bản chuẩn hóa (chữ thường, gộp khoảng trắng) do service ghi, dùng cho ràng buộc UNIQUE để MySQL và H2 xử lý giống nhau.
--   * [S2-T42, sửa sau rà soát F3] name_key / period_key khai báo COLLATE utf8mb4_bin (so sánh theo byte): dạng chuẩn hóa (Unicode NFC, chữ thường)
--     do service ghi nên MySQL và Java coi hai khoản là trùng ĐÚNG KHI chuỗi chuẩn hóa giống hệt nhau. Nếu để collation mặc định của MySQL 8
--     (utf8mb4_0900_ai_ci, không phân biệt dấu) thì "Quy ..." và "Quỹ ..." bị coi là cùng một khoản. CHƯA chạy kiểm chứng trên MySQL thật.
--   * unit_price luôn bằng đơn giá của phiên bản mới nhất trong fee_price_versions (script 07), cùng được cập nhật trong một giao dịch.
--   * fee_status: ACTIVE (đang áp dụng) hoặc INACTIVE (ngừng áp dụng). Khoản thu đã được sử dụng không bị xóa, chỉ ngừng áp dụng (AC-US17-02).
-- Số tiền dùng DECIMAL, không dùng số thực.
CREATE TABLE IF NOT EXISTS fees (
    id BIGINT NOT NULL AUTO_INCREMENT,
    fee_name VARCHAR(150) NOT NULL,
    name_key VARCHAR(300) COLLATE utf8mb4_bin NOT NULL,
    fee_type VARCHAR(20) NOT NULL,
    period_label VARCHAR(50) NOT NULL,
    period_key VARCHAR(100) COLLATE utf8mb4_bin NOT NULL,
    calc_basis VARCHAR(20) NULL DEFAULT NULL,
    unit_price DECIMAL(15,2) NULL DEFAULT NULL,
    due_date DATE NOT NULL,
    fee_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_by VARCHAR(50) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_fees_name_period UNIQUE (name_key, period_key),
    CONSTRAINT ck_fees_type CHECK (fee_type IN ('MANDATORY', 'VOLUNTARY')),
    CONSTRAINT ck_fees_status CHECK (fee_status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_fees_price CHECK (unit_price IS NULL OR unit_price > 0),
    CONSTRAINT ck_fees_mandatory CHECK (fee_type <> 'MANDATORY' OR (unit_price IS NOT NULL AND calc_basis IS NOT NULL)),
    CONSTRAINT ck_fees_voluntary CHECK (fee_type <> 'VOLUNTARY' OR (unit_price IS NULL AND calc_basis IS NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
-- <<< [S2-T01] kết thúc
