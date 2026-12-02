-- >>> [S2-T30] bắt đầu: bảng lịch sử sửa / hủy thanh toán (payment_revisions)
-- [S2-T30] Mỗi lần SỬA hoặc HỦY một thanh toán thêm MỘT dòng vào đây; dòng thanh toán gốc trong bảng payments KHÔNG bị xóa (US-26).
-- Quy tắc dữ liệu (kiểm tra ở PaymentService, ràng buộc ở đây là lớp bảo vệ thứ hai):
--   * revision_type: 'EDIT' (sửa số tiền / ngày nộp / hình thức) hoặc 'CANCEL' (hủy). Thanh toán đã hủy là cuối cùng, không sửa hay hủy lại được.
--   * reason: LÝ DO bắt buộc (AC-US26-03), không rỗng. Lý do hủy cũng nằm ở đây vì bảng payments không có cột lý do.
--   * old_amount, old_paid_on, old_method: GIÁ TRỊ CŨ ngay trước thao tác (AC-US26-02: giá trị cũ vẫn hiển thị trong lịch sử).
--   * new_amount, new_paid_on, new_method: giá trị mới sau khi sửa; NULL với dòng 'CANCEL' (hủy không đổi các giá trị này).
--   * changed_by, changed_at: ai thao tác, khi nào (nhật ký). Tổng đã nộp chỉ cộng payments.payment_status = 'ACTIVE' nên hủy không cần sửa số nào.
-- Script này được chạy lại mỗi lần khởi động nên CHỈ dùng CREATE TABLE IF NOT EXISTS (không ALTER TABLE ADD COLUMN, MySQL 8 không có IF NOT EXISTS cho cột).
-- Số tiền dùng DECIMAL, không dùng số thực.
CREATE TABLE IF NOT EXISTS payment_revisions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    payment_id BIGINT NOT NULL,
    revision_type VARCHAR(10) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    old_amount DECIMAL(17,2) NOT NULL,
    old_paid_on DATE NOT NULL,
    old_method VARCHAR(20) NOT NULL,
    new_amount DECIMAL(17,2) NULL DEFAULT NULL,
    new_paid_on DATE NULL DEFAULT NULL,
    new_method VARCHAR(20) NULL DEFAULT NULL,
    changed_by VARCHAR(50) NOT NULL,
    changed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_payment_revisions_payment FOREIGN KEY (payment_id) REFERENCES payments (id),
    CONSTRAINT ck_payment_revisions_type CHECK (revision_type IN ('EDIT', 'CANCEL')),
    CONSTRAINT ck_payment_revisions_reason CHECK (CHAR_LENGTH(TRIM(reason)) > 0),
    CONSTRAINT ck_payment_revisions_new CHECK (revision_type = 'CANCEL'
        OR (new_amount IS NOT NULL AND new_paid_on IS NOT NULL AND new_method IS NOT NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
-- <<< [S2-T30] kết thúc
