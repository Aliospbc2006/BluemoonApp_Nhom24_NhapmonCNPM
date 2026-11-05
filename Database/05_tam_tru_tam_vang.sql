-- [S1-T41] Bảng tạm trú / tạm vắng của nhân khẩu.
-- AC-US14: loại, ngày bắt đầu, ngày kết thúc, lý do; ngày kết thúc không được trước ngày bắt đầu.
-- Trạng thái "đã hết hạn" được tính theo ngày kết thúc so với ngày hiện tại (không lưu).
CREATE TABLE IF NOT EXISTS temporary_periods (
    id BIGINT NOT NULL AUTO_INCREMENT,
    resident_id BIGINT NOT NULL,
    period_type VARCHAR(20) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    reason VARCHAR(255) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_periods_resident FOREIGN KEY (resident_id) REFERENCES residents (id),
    CONSTRAINT ck_periods_dates CHECK (end_date >= start_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
