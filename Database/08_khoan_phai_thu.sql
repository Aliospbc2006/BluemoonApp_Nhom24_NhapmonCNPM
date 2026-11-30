-- >>> [S2-T10] bắt đầu: bảng khoản phải thu (receivables)
-- [S2-T10] Bảng khoản phải thu: số tiền mỗi hộ phải đóng cho một khoản thu trong một kỳ (US-19, US-20).
-- Quy tắc dữ liệu:
--   * Mỗi dòng là BẢN CHỤP lúc sinh: area_m2 (diện tích của hộ), unit_price (đơn giá hiện hành của khoản thu) và rounding_rule
--     (tên quy tắc làm tròn VND, ví dụ VND_HALF_UP) được SAO CHÉP vào đây, không tra lại bảng households / fee_price_versions về sau.
--     Nhờ vậy đổi đơn giá hay sửa diện tích không làm đổi khoản phải thu đã sinh (AC-US17-01, AC-US20-02).
--   * amount_due = làm tròn(area_m2 x unit_price) với PER_M2, hoặc làm tròn(unit_price) với FIXED; làm tròn MỘT lần ở kết quả cuối.
--     Với FIXED, diện tích không phải đầu vào của phép tính nên area_m2 để NULL.
--   * period_label / period_key là kỳ của khoản thu tại thời điểm sinh (period_key là bản chữ thường để chống trùng).
--     UNIQUE (household_id, fee_id, period_key) chặn sinh trùng cùng hộ, cùng khoản thu, cùng kỳ (AC-US19-02); service kiểm tra trước,
--     ràng buộc này là chốt cuối khi hai người sinh cùng lúc.
--   * Khoản thu tự nguyện không có khoản phải thu (US-21: không phải khoản nợ).
--   * Chưa có cột trạng thái thanh toán: khối thanh toán tính từ bảng thanh toán, không sửa dòng ở đây. Không có thao tác xóa dòng.
-- Số tiền dùng DECIMAL, không dùng số thực. amount_due DECIMAL(17,2) đủ cho diện tích tối đa 10.000 m2 x đơn giá tối đa 1 tỷ đồng.
CREATE TABLE IF NOT EXISTS receivables (
    id BIGINT NOT NULL AUTO_INCREMENT,
    household_id BIGINT NOT NULL,
    fee_id BIGINT NOT NULL,
    period_label VARCHAR(50) NOT NULL,
    period_key VARCHAR(100) COLLATE utf8mb4_bin NOT NULL,
    calc_basis VARCHAR(20) NOT NULL,
    area_m2 DECIMAL(8,2) NULL DEFAULT NULL,
    unit_price DECIMAL(15,2) NOT NULL,
    rounding_rule VARCHAR(30) NOT NULL,
    amount_due DECIMAL(17,2) NOT NULL,
    created_by VARCHAR(50) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_receivables_household_fee_period UNIQUE (household_id, fee_id, period_key),
    CONSTRAINT fk_receivables_household FOREIGN KEY (household_id) REFERENCES households (id),
    CONSTRAINT fk_receivables_fee FOREIGN KEY (fee_id) REFERENCES fees (id),
    CONSTRAINT ck_receivables_basis CHECK (calc_basis IN ('PER_M2', 'FIXED')),
    CONSTRAINT ck_receivables_price CHECK (unit_price > 0),
    CONSTRAINT ck_receivables_amount CHECK (amount_due > 0),
    CONSTRAINT ck_receivables_area CHECK (calc_basis <> 'PER_M2' OR (area_m2 IS NOT NULL AND area_m2 > 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
-- <<< [S2-T10] kết thúc
