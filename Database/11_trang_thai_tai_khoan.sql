-- >>> [S2-T38][S2-T39] bắt đầu: bảng trạng thái tài khoản (account_status)
-- [S2-T38] Vô hiệu hóa thay vì xóa (US-41, AC-US41-03, AS-17): bảng accounts của Sprint 1 không có cột trạng thái và script 01 không được sửa,
-- nên trạng thái nằm ở bảng riêng, MỖI TÀI KHOẢN TỐI ĐA MỘT DÒNG.
-- Quy tắc dữ liệu (kiểm tra ở AccountService, ràng buộc ở đây là lớp bảo vệ thứ hai):
--   * Tài khoản KHÔNG có dòng nào ở đây được coi là đang hoạt động (ACTIVE): mọi tài khoản tạo từ Sprint 1 vẫn đăng nhập được, không cần nạp lại dữ liệu.
--   * status: 'ACTIVE' hoặc 'DISABLED'. Kích hoạt lại chỉ đổi giá trị về 'ACTIVE' (giữ dòng để còn dấu vết ai đổi gần nhất).
--   * changed_by: tên đăng nhập của quản trị viên thao tác lần gần nhất, changed_at: thời điểm (giờ máy chủ cơ sở dữ liệu).
--   * Khóa ngoại tới accounts (id): không có lệnh nào xóa tài khoản, nên khóa ngoại cũng ngăn việc xóa cứng làm mất lịch sử của tài khoản.
-- Script này được chạy lại mỗi lần khởi động nên CHỈ dùng CREATE TABLE IF NOT EXISTS (không ALTER TABLE ADD COLUMN).
-- Đổi mật khẩu của quản trị viên ([S2-T39]) dùng lại cột mật khẩu băm và bộ đếm đăng nhập sai có sẵn của bảng accounts nên không cần bảng mới.
CREATE TABLE IF NOT EXISTS account_status (
    account_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL,
    changed_by VARCHAR(50) NOT NULL,
    changed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (account_id),
    CONSTRAINT fk_account_status_account FOREIGN KEY (account_id) REFERENCES accounts (id),
    CONSTRAINT ck_account_status CHECK (status IN ('ACTIVE', 'DISABLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
-- <<< [S2-T38][S2-T39] kết thúc
