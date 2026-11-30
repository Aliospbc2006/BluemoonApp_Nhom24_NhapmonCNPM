-- >>> [S2-T17][S2-T26] bắt đầu: bảng thanh toán (payments)
-- [S2-T17] Bảng thanh toán: mỗi dòng là MỘT lần hộ nộp tiền cho MỘT khoản thu (US-21, US-22, US-23).
-- Quy tắc dữ liệu (kiểm tra ở PaymentService, ràng buộc ở đây là lớp bảo vệ thứ hai):
--   * household_id + fee_id luôn có: thanh toán tham chiếu TRỰC TIẾP (hộ, khoản thu). period_label là kỳ của khoản thu được CHÉP lúc ghi (AC-US22-01 lưu "kỳ").
--   * receivable_id: khoản thu BẮT BUỘC thì trỏ tới khoản phải thu của hộ (bảng receivables, script 08) để tính còn nợ / trạng thái.
--     [S2-T26] Khoản thu TỰ NGUYỆN không có khoản phải thu (khối B từ chối sinh) nên receivable_id = NULL; số tiền nộp là đóng góp,
--     KHÔNG so sánh với số tiền phải đóng và KHÔNG bao giờ tạo nợ. Cột này NULL được chỉ vì lý do đó; service bảo đảm bắt buộc <=> có receivable_id.
--   * amount > 0, đồng nguyên do service kiểm tra; nhiều dòng cho cùng một khoản phải thu là thanh toán một phần (US-23). Tổng các dòng ACTIVE
--     so với receivables.amount_due cho ra trạng thái Chưa đóng / Đóng một phần / Đã đóng. Trạng thái đó được TÍNH, không lưu thành cột.
--   * payment_status: 'ACTIVE' (còn hiệu lực) hoặc 'CANCELLED' (đã hủy). Khối C chỉ ghi 'ACTIVE'; cột và giá trị 'CANCELLED' có sẵn để khối D
--     (sửa / hủy thanh toán, lý do hủy, giá trị cũ) chỉ cần đổi giá trị cột, và mọi phép tính tổng đều lọc payment_status = 'ACTIVE'.
--     Script này được chạy lại mỗi lần khởi động (CREATE TABLE IF NOT EXISTS) nên khối D KHÔNG dùng ALTER TABLE ADD COLUMN trong script 10
--     (MySQL 8 không có ADD COLUMN IF NOT EXISTS, chạy lần hai sẽ lỗi); hãy tạo bảng mới (ví dụ lịch sử sửa / hủy thanh toán) bằng CREATE TABLE IF NOT EXISTS.
--   * payment_method: CASH (tiền mặt), BANK_TRANSFER (chuyển khoản), OTHER (khác) - danh sách ĐỀ XUẤT, chờ PO.
-- Số tiền dùng DECIMAL, không dùng số thực.
CREATE TABLE IF NOT EXISTS payments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    household_id BIGINT NOT NULL,
    fee_id BIGINT NOT NULL,
    receivable_id BIGINT NULL DEFAULT NULL,
    period_label VARCHAR(50) NOT NULL,
    amount DECIMAL(17,2) NOT NULL,
    paid_on DATE NOT NULL,
    payment_method VARCHAR(20) NOT NULL,
    payment_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    recorded_by VARCHAR(50) NOT NULL,
    recorded_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_payments_household FOREIGN KEY (household_id) REFERENCES households (id),
    CONSTRAINT fk_payments_fee FOREIGN KEY (fee_id) REFERENCES fees (id),
    CONSTRAINT fk_payments_receivable FOREIGN KEY (receivable_id) REFERENCES receivables (id),
    CONSTRAINT ck_payments_amount CHECK (amount > 0),
    CONSTRAINT ck_payments_method CHECK (payment_method IN ('CASH', 'BANK_TRANSFER', 'OTHER')),
    CONSTRAINT ck_payments_status CHECK (payment_status IN ('ACTIVE', 'CANCELLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
-- <<< [S2-T17][S2-T26] kết thúc
