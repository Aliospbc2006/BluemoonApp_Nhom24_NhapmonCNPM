package vn.bluemoon.service;

import java.math.BigDecimal;

import vn.bluemoon.model.CollectionStatus;
import vn.bluemoon.model.FeeBalance;

/**
 * [S3-T09] Một dòng của danh sách hộ chưa đóng (US-31): tình trạng đóng phí của MỘT khoản thu bắt buộc (và kỳ) cho một hộ còn số tiền phải đóng
 * lớn hơn 0. Số liệu lấy nguyên từ {@link FeeBalance} của {@code PaymentService} (chỉ cộng thanh toán còn hiệu lực). Chỉ
 * {@link UnpaidHouseholdService} tạo dòng.
 */
public record UnpaidHouseholdRow(FeeBalance balance) {

    // >>> [S3-T09] bắt đầu: truy cập nhanh các số của dòng hộ chưa đóng
    public long householdId() {
        return balance.householdId();
    }

    public String apartmentNumber() {
        return balance.apartmentNumber();
    }

    public String ownerName() {
        return balance.ownerName();
    }

    /** Số tiền hộ phải đóng cho khoản thu và kỳ này. */
    public BigDecimal amountDue() {
        return balance.amountDue();
    }

    /** Số tiền đã nộp (chỉ thanh toán còn hiệu lực). */
    public BigDecimal paid() {
        return balance.paid();
    }

    /** Số tiền còn lại, luôn lớn hơn 0 trong danh sách hộ chưa đóng. */
    public BigDecimal remaining() {
        return balance.remaining();
    }

    /** Chưa đóng hoặc Đóng một phần (không bao giờ Đã đóng). */
    public CollectionStatus status() {
        return balance.status();
    }
    // <<< [S3-T09] kết thúc
}
