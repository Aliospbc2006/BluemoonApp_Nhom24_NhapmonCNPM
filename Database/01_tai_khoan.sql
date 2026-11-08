-- [S1-T06] Bảng tài khoản đăng nhập.
-- Mật khẩu chỉ lưu dạng băm có muối (PBKDF2): không có cột nào chứa mật khẩu đọc được (AC-US02-01).
-- [S1-T12] failed_attempts / locked_until: đếm đăng nhập sai liên tiếp và thời điểm hết khóa (AC-US02-02, AC-US02-03).
-- [S1-T46] role: vai trò của tài khoản (ADMIN = Quản trị hệ thống, TREASURER = Thủ quỹ).
-- >>> [S1-T06] bắt đầu: bảng accounts: mã, tên đăng nhập, họ tên
CREATE TABLE IF NOT EXISTS accounts (
    id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    -- <<< [S1-T06] kết thúc
    -- >>> [S1-T46] bắt đầu: cột vai trò của tài khoản
    role VARCHAR(20) NOT NULL,
    -- <<< [S1-T46] kết thúc
    -- >>> [S1-T06] bắt đầu: mật khẩu chỉ lưu dạng băm có muối
    password_salt VARCHAR(64) NOT NULL,
    password_hash VARCHAR(128) NOT NULL,
    password_iterations INT NOT NULL,
    -- <<< [S1-T06] kết thúc
    -- >>> [S1-T12] bắt đầu: đếm đăng nhập sai và thời điểm hết khóa
    failed_attempts INT NOT NULL DEFAULT 0,
    locked_until DATETIME NULL DEFAULT NULL,
    -- <<< [S1-T12] kết thúc
    -- >>> [S1-T06] bắt đầu: ngày tạo và ràng buộc duy nhất tên đăng nhập
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_accounts_username UNIQUE (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
-- <<< [S1-T06] kết thúc
