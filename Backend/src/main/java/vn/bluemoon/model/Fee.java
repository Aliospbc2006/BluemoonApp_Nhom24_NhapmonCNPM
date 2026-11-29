package vn.bluemoon.model;

import java.math.BigDecimal;
import java.time.LocalDate;

// >>> [S2-T01] bắt đầu: thực thể khoản thu (bảng fees)
/**
 * [S2-T01] Khoản thu. id = 0 khi chưa lưu. {@code unitPrice} và {@code calcBasis} là null với khoản thu tự nguyện
 * (không có số tiền cố định). {@code unitPrice} là đơn giá HIỆN HÀNH; lịch sử nằm ở {@link FeePriceVersion} ([S2-T05]).
 */
public record Fee(long id, String name, FeeType type, String period, FeeCalcBasis calcBasis, BigDecimal unitPrice,
                  LocalDate dueDate, FeeStatus status) {

    public boolean isActive() {
        return status == FeeStatus.ACTIVE;
    }
}
// <<< [S2-T01] kết thúc
