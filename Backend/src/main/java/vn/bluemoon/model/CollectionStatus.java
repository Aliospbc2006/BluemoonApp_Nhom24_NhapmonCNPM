package vn.bluemoon.model;

import java.math.BigDecimal;

// >>> [S2-T20][S2-T23][S2-T24] bắt đầu: trạng thái đóng phí của một khoản thu cho một hộ (Chưa đóng / Đóng một phần / Đã đóng), tính từ số tiền phải đóng và tổng đã nộp
/**
 * [S2-T20] Trạng thái đóng phí của một khoản thu BẮT BUỘC cho một hộ. KHÔNG lưu vào CSDL: luôn được TÍNH từ số tiền phải đóng
 * ({@code receivables.amount_due}) và tổng các thanh toán còn hiệu lực ({@code payment_status = 'ACTIVE'}), nên khối D (sửa / hủy thanh toán,
 * S2-T32) chỉ cần gọi lại {@link #of} (hoặc {@code PaymentService.balanceOfReceivable}) sau khi đổi dữ liệu, không có cột nào phải cập nhật.
 * [S2-T23][S2-T24] {@link #PARTIAL} là "Đóng một phần": đã nộp một phần nhưng chưa đủ.
 * Khoản thu TỰ NGUYỆN không có trạng thái này (không phải khoản nợ, US-21).
 */
public enum CollectionStatus {
    UNPAID("Chưa đóng"),
    PARTIAL("Đóng một phần"),
    PAID("Đã đóng");

    private final String label;

    CollectionStatus(String label) {
        this.label = label;
    }

    /**
     * Quy tắc DUY NHẤT tính trạng thái: tổng đã nộp bằng 0 (hoặc âm) là chưa đóng; đã nộp từ số tiền phải đóng trở lên là đã đóng
     * (nộp vượt không xảy ra vì service từ chối, xem OQ-05); còn lại là đóng một phần. Dùng {@code compareTo}, không dùng {@code equals}
     * (2.00 và 2 là cùng một số tiền).
     */
    public static CollectionStatus of(BigDecimal amountDue, BigDecimal paid) {
        if (paid.signum() <= 0) {
            return UNPAID;
        }
        return paid.compareTo(amountDue) >= 0 ? PAID : PARTIAL;
    }

    /** Số tiền còn phải đóng = phải đóng trừ đã nộp, không bao giờ âm. */
    public static BigDecimal remaining(BigDecimal amountDue, BigDecimal paid) {
        BigDecimal left = amountDue.subtract(paid);
        return left.signum() < 0 ? BigDecimal.ZERO.setScale(2) : left;
    }

    @Override
    public String toString() {
        return label;
    }
}
// <<< [S2-T20][S2-T23][S2-T24] kết thúc
