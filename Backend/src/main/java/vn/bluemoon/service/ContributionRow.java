package vn.bluemoon.service;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * [S3-T16] Một hộ đã đóng góp cho một đợt tự nguyện (US-33): tổng số tiền các lần đóng góp CÒN HIỆU LỰC của hộ (thanh toán đã hủy không tính),
 * số lần, ngày đóng góp đầu tiên và gần nhất. Hộ chưa đóng góp không có dòng nào. Chỉ {@link ContributionStatisticsService} tạo.
 */
public record ContributionRow(long householdId, String apartmentNumber, String ownerName, BigDecimal total, int paymentCount,
                              LocalDate firstPaidOn, LocalDate lastPaidOn) {

    // >>> [S3-T16] bắt đầu: hộ đóng góp nhiều lần thì giao diện hiển thị thêm số lần
    public boolean hasMultiplePayments() {
        return paymentCount > 1;
    }
    // <<< [S3-T16] kết thúc
}
