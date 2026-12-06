package vn.bluemoon.service;

import java.time.YearMonth;

/**
 * [S3-T12] Thống kê thu phí của MỘT tháng (US-32): cộng các khoản thu có kỳ thuộc tháng đó. {@code month} null là nhóm "Kỳ khác" (kỳ không có dạng tháng/năm,
 * ví dụ đợt đóng góp "Đợt Tết 2027"). Tháng không có khoản thu nào cho bộ số liệu bằng 0, không báo lỗi (AC-US32-03).
 * Chỉ {@link FeeStatisticsService} tạo.
 */
public record MonthCollectionStat(YearMonth month, int feeCount, CollectionFigures figures) {

    // >>> [S3-T12] bắt đầu: nhãn hiển thị của tháng
    /** Nhãn nhóm kỳ không theo tháng. */
    public static final String OTHER_LABEL = "Kỳ khác (không theo tháng)";

    /** "11/2026" hoặc {@link #OTHER_LABEL}. */
    public String label() {
        return month == null ? OTHER_LABEL : String.format("%02d/%d", month.getMonthValue(), month.getYear());
    }
    // <<< [S3-T12] kết thúc
}
