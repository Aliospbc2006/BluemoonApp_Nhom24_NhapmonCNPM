package vn.bluemoon.service;

import vn.bluemoon.model.FeeCalcBasis;
import vn.bluemoon.model.FeeType;

// >>> [S2-T04][S2-T08] bắt đầu: dữ liệu mẫu dùng chung cho test khoản thu (form hợp lệ)
/** [S2-T04][S2-T08] Form khoản thu mẫu cho các test (khối sau có thể dùng lại). */
final class FeeTestData {

    private FeeTestData() {
    }

    /** Khoản thu bắt buộc tính theo m², đơn giá 7.000 đ, hạn nộp 30/11/2026. */
    static FeeForm mandatory(String name, String period) {
        return new FeeForm(name, FeeType.MANDATORY, period, FeeCalcBasis.PER_M2, "7.000", "30/11/2026");
    }

    /** Khoản đóng góp tự nguyện: không có đơn giá. */
    static FeeForm voluntary(String name, String period) {
        return new FeeForm(name, FeeType.VOLUNTARY, period, null, "", "20/01/2027");
    }
}
// <<< [S2-T04][S2-T08] kết thúc
