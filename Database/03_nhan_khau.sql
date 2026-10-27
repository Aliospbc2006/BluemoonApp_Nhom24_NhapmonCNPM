-- [S1-T22] Bảng nhân khẩu, thuộc một hộ gia đình.
-- AC-US10: họ tên, ngày sinh, giới tính, quan hệ với chủ hộ bắt buộc; số CCCD/CMND tùy chọn.
-- AC-US11-03: không xóa cứng nhân khẩu. Trạng thái cư trú KHÔNG lưu ở đây mà suy ra từ bảng biến động theo ngày hiệu lực.
CREATE TABLE IF NOT EXISTS residents (
    id BIGINT NOT NULL AUTO_INCREMENT,
    household_id BIGINT NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    date_of_birth DATE NOT NULL,
    gender VARCHAR(10) NOT NULL,
    relation_to_owner VARCHAR(50) NOT NULL,
    id_number VARCHAR(20) NULL DEFAULT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_residents_household FOREIGN KEY (household_id) REFERENCES households (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
