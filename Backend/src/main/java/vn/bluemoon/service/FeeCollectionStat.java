package vn.bluemoon.service;

import java.time.YearMonth;

import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeType;

/**
 * [S3-T12] Thống kê thu phí của MỘT khoản thu (đã gắn với một kỳ), US-32. Khoản BẮT BUỘC: có tổng phải thu, đã thu, còn lại và số hộ đã đóng / đóng một phần /
 * chưa đóng. Khoản TỰ NGUYỆN: chỉ có số đã thu (đóng góp) và số lượt đóng góp; không có phải thu, còn lại hay số hộ chưa đóng (không phải nợ).
 * Chỉ {@link FeeStatisticsService} tạo.
 */
public record FeeCollectionStat(Fee fee, CollectionFigures figures) {

    // >>> [S3-T12] bắt đầu: loại khoản thu, tháng của kỳ
    public boolean voluntary() {
        return fee.type() == FeeType.VOLUNTARY;
    }

    /** Tháng của kỳ nếu kỳ có dạng "MM/yyyy"; null nếu kỳ khác (ví dụ "Đợt Tết 2027"). */
    public YearMonth month() {
        return FeeStatisticsService.monthOf(fee.period());
    }
    // <<< [S3-T12] kết thúc
}
