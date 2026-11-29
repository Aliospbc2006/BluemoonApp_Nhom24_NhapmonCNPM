package vn.bluemoon.service;

import vn.bluemoon.model.FeeCalcBasis;
import vn.bluemoon.model.FeeType;

// >>> [S2-T02][S2-T03] bắt đầu: dữ liệu form tạo khoản thu (đơn giá và hạn nộp dạng chữ để báo lỗi theo từng trường)
/**
 * [S2-T02][S2-T03] Dữ liệu form tạo khoản thu. Khoá lỗi theo trường: name, type, period, calcBasis, unitPrice, dueDate.
 * Khoản thu tự nguyện: để {@code calcBasis} = null và {@code unitPriceText} rỗng.
 */
public record FeeForm(String name, FeeType type, String period, FeeCalcBasis calcBasis, String unitPriceText,
                      String dueDateText) {
}
// <<< [S2-T02][S2-T03] kết thúc
