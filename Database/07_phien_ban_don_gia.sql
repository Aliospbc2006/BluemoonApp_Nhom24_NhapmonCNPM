-- >>> [S2-T05] bắt đầu: bảng phiên bản đơn giá của khoản thu (fee_price_versions)
-- [S2-T05] Lịch sử đơn giá có hiệu lực theo thời điểm (US-17, AC-US17-01).
-- Quy tắc dữ liệu:
--   * Mỗi lần tạo khoản thu bắt buộc hoặc đổi đơn giá, FeeService ghi THÊM một dòng; KHÔNG sửa và KHÔNG xóa dòng cũ.
--   * effective_from lấy từ đồng hồ của ứng dụng (Clock), không phải CURRENT_TIMESTAMP của MySQL, làm tròn xuống giây.
--     effective_from của dòng mới không bao giờ nhỏ hơn dòng trước của cùng khoản thu.
--   * Đơn giá tại thời điểm T = dòng có effective_from <= T mới nhất (cùng thời điểm thì dòng có id lớn hơn).
--   * Khoản phải thu (khối B) PHẢI sao chép đơn giá lúc được sinh vào chính nó và không tra lại bảng này về sau,
--     nên đổi đơn giá không làm thay đổi các khoản phải thu và thanh toán đã có.
--   * Chỉ xóa các dòng của một khoản thu khi xóa chính khoản thu đó (chỉ khi khoản thu chưa được sử dụng).
CREATE TABLE IF NOT EXISTS fee_price_versions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    fee_id BIGINT NOT NULL,
    unit_price DECIMAL(15,2) NOT NULL,
    effective_from DATETIME NOT NULL,
    created_by VARCHAR(50) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_price_versions_fee FOREIGN KEY (fee_id) REFERENCES fees (id),
    CONSTRAINT ck_price_versions_price CHECK (unit_price > 0),
    INDEX ix_price_versions_fee_from (fee_id, effective_from)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
-- <<< [S2-T05] kết thúc
