package vn.bluemoon.service;

import java.math.BigDecimal;
import java.util.List;

import vn.bluemoon.model.Fee;

/**
 * [S3-T16] Thống kê của MỘT đợt đóng góp tự nguyện (US-33): tổng số tiền đã đóng góp, các hộ đã đóng góp cùng số tiền và ngày, và thông báo cho giao diện khi
 * chưa có ai đóng góp. Chỉ có hộ đã đóng góp; hộ chưa đóng góp không có trong danh sách và không bị coi là còn nợ (AC-US33-02). Chỉ {@link ContributionStatisticsService} tạo.
 */
public record ContributionReport(Fee fee, BigDecimal total, List<ContributionRow> contributors, String emptyMessage) {

    // >>> [S3-T16] bắt đầu: số hộ đóng góp và đợt chưa có đóng góp
    public int contributorCount() {
        return contributors.size();
    }

    public boolean isEmpty() {
        return contributors.isEmpty();
    }
    // <<< [S3-T16] kết thúc
}
