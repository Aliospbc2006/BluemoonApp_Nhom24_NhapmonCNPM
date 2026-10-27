-- [S1-T18] Bảng hộ gia đình (căn hộ).
-- AC-US06: số căn hộ là duy nhất; diện tích phải > 0.
CREATE TABLE IF NOT EXISTS households (
    id BIGINT NOT NULL AUTO_INCREMENT,
    apartment_number VARCHAR(20) NOT NULL,
    owner_name VARCHAR(100) NOT NULL,
    area_m2 DECIMAL(8,2) NOT NULL,
    contact VARCHAR(100) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_households_apartment UNIQUE (apartment_number),
    CONSTRAINT ck_households_area CHECK (area_m2 > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
