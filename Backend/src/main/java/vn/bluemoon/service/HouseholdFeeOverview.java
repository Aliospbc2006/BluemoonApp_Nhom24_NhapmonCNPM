package vn.bluemoon.service;

import java.math.BigDecimal;
import java.util.List;

import vn.bluemoon.model.Household;

/**
 * [S3-T05] Tổng quan khoản thu của MỘT hộ (US-29): các dòng khoản thu và tổng của các khoản BẮT BUỘC. Khoản tự nguyện không có phải đóng / còn lại
 * nên không vào các tổng phải đóng, còn lại; tổng đã đóng góp tự nguyện tách riêng ({@link #totalVoluntary}).
 */
public record HouseholdFeeOverview(Household household, List<HouseholdFeeLine> lines, BigDecimal totalDue, BigDecimal totalPaid,
                                   BigDecimal totalRemaining, BigDecimal totalVoluntary) {

    // >>> [S3-T05] bắt đầu: hộ chưa có khoản thu nào thì danh sách dòng rỗng (giao diện hiển thị thông báo)
    public boolean isEmpty() {
        return lines.isEmpty();
    }
    // <<< [S3-T05] kết thúc
}
