package vn.bluemoon.model;

import java.math.BigDecimal;

// >>> [S2-T10] bắt đầu: thực thể khoản phải thu (bảng receivables), kèm số căn hộ, tên chủ hộ và tên khoản thu để hiển thị
/**
 * [S2-T10] Một khoản phải thu của một hộ cho một khoản thu trong một kỳ. {@code areaM2}, {@code unitPrice}, {@code roundingRule}
 * là BẢN CHỤP lúc sinh (không đổi theo diện tích / đơn giá về sau). {@code areaM2} là null với khoản thu cố định mỗi hộ
 * ({@link FeeCalcBasis#FIXED}) vì diện tích không tham gia phép tính. {@code feeName}, {@code apartmentNumber}, {@code ownerName}
 * lấy từ bảng khoản thu / hộ để hiển thị.
 */
public record Receivable(long id, long householdId, String apartmentNumber, String ownerName, long feeId, String feeName,
                         String period, FeeCalcBasis calcBasis, BigDecimal areaM2, BigDecimal unitPrice,
                         RoundingRule roundingRule, BigDecimal amountDue) {
}
// <<< [S2-T10] kết thúc
