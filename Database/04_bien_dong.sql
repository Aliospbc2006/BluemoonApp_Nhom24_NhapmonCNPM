-- [S1-T37] Bảng biến động nhân khẩu (chuyển đến, sinh, chuyển đi, mất).
-- Mỗi dòng có ngày hiệu lực; trạng thái cư trú của nhân khẩu tại một ngày được suy ra từ các dòng này,
-- nên biến động ghi trước cho ngày tương lai chưa làm thay đổi trạng thái hôm nay (AC-US12, T40).
CREATE TABLE IF NOT EXISTS movements (
    id BIGINT NOT NULL AUTO_INCREMENT,
    resident_id BIGINT NOT NULL,
    movement_type VARCHAR(20) NOT NULL,
    effective_date DATE NOT NULL,
    note VARCHAR(255) NULL DEFAULT NULL,
    recorded_by VARCHAR(50) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_movements_resident FOREIGN KEY (resident_id) REFERENCES residents (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
