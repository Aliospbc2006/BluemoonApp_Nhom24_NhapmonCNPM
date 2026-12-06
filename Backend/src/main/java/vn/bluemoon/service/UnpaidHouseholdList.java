package vn.bluemoon.service;

import java.math.BigDecimal;
import java.util.List;

import vn.bluemoon.model.Fee;

/**
 * [S3-T09] Kết quả "hộ chưa đóng" của MỘT khoản thu và kỳ (US-31): các hộ còn số tiền lớn hơn 0, tổng số tiền còn lại, và thông báo cho giao diện khi
 * danh sách rỗng (khoản tự nguyện, chưa sinh khoản phải thu, hoặc mọi hộ đã đóng đủ). Chỉ {@link UnpaidHouseholdService} tạo kết quả.
 */
public record UnpaidHouseholdList(Fee fee, List<UnpaidHouseholdRow> rows, BigDecimal totalRemaining, String emptyMessage) {

    // >>> [S3-T09] bắt đầu: danh sách rỗng thì giao diện hiển thị emptyMessage thay cho bảng trống
    public boolean isEmpty() {
        return rows.isEmpty();
    }
    // <<< [S3-T09] kết thúc
}
