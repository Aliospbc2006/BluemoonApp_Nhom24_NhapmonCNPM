package vn.bluemoon.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

// >>> [S2-T17] bắt đầu: thực thể thanh toán (bảng payments), kèm số căn hộ, tên chủ hộ, tên khoản thu để hiển thị
/**
 * [S2-T17] Một lần nộp tiền của một hộ cho một khoản thu. {@code receivableId} là null với khoản thu tự nguyện ([S2-T26]: đóng góp,
 * không qua khoản phải thu). {@code period} là kỳ của khoản thu được chép lúc ghi. {@code status} luôn là
 * {@link PaymentRecordStatus#ACTIVE} với dữ liệu do khối C ghi.
 */
public record Payment(long id, long householdId, String apartmentNumber, String ownerName, long feeId, String feeName,
                      Long receivableId, String period, BigDecimal amount, LocalDate paidOn, PaymentMethod method,
                      PaymentRecordStatus status, String recordedBy, LocalDateTime recordedAt) {

    public boolean isActive() {
        return status == PaymentRecordStatus.ACTIVE;
    }
}
// <<< [S2-T17] kết thúc
