package vn.bluemoon.service;

import java.math.BigDecimal;

import vn.bluemoon.model.FeeBalance;

/**
 * [S3-T05] Một dòng của màn hình tổng quan khoản thu của hộ (US-29): tình trạng đóng phí của MỘT khoản thu (và kỳ) cho hộ, kèm số thanh toán đã
 * hủy của khoản đó. Số liệu phải đóng / đã nộp / còn lại / trạng thái lấy nguyên từ {@link FeeBalance} của {@code PaymentService} (chỉ cộng thanh toán
 * còn hiệu lực), nên thanh toán đã hủy không bao giờ được tính là đã đóng (AC-US29-03). Chỉ {@link HouseholdFeeOverviewService} tạo dòng.
 */
public record HouseholdFeeLine(FeeBalance balance, int cancelledCount, BigDecimal cancelledAmount) {

    // >>> [S3-T05] bắt đầu: truy cập nhanh các số của dòng, nhãn trạng thái và ghi chú thanh toán đã hủy
    /** Nhãn trạng thái của khoản tự nguyện (không có Đã đóng / Đóng một phần / Chưa đóng vì không phải nợ). */
    public static final String VOLUNTARY_LABEL = "Tự nguyện (không bắt buộc)";

    public String feeName() {
        return balance.feeName();
    }

    public String period() {
        return balance.period();
    }

    public boolean voluntary() {
        return balance.voluntary();
    }

    /** Số tiền phải đóng; null với khoản tự nguyện. */
    public BigDecimal amountDue() {
        return balance.amountDue();
    }

    /** Số tiền đã nộp (chỉ thanh toán còn hiệu lực); với khoản tự nguyện là tổng đã đóng góp. */
    public BigDecimal paid() {
        return balance.paid();
    }

    /** Số tiền còn lại; null với khoản tự nguyện. */
    public BigDecimal remaining() {
        return balance.remaining();
    }

    /** Chữ hiển thị của trạng thái: Đã đóng / Đóng một phần / Chưa đóng, hoặc {@link #VOLUNTARY_LABEL}. */
    public String statusLabel() {
        return balance.voluntary() ? VOLUNTARY_LABEL : balance.status().toString();
    }

    /** Ghi chú về thanh toán đã hủy của khoản này (rỗng nếu không có), nêu rõ không tính là đã đóng. */
    public String cancelledNote() {
        if (cancelledCount == 0) {
            return "";
        }
        return cancelledCount + " thanh toán đã hủy (" + Money.format(cancelledAmount) + "), không tính là đã đóng";
    }
    // <<< [S3-T05] kết thúc
}
