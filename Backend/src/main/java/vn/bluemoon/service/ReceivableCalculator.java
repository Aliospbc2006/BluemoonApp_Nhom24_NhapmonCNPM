package vn.bluemoon.service;

import java.math.BigDecimal;

import vn.bluemoon.model.FeeCalcBasis;
import vn.bluemoon.model.RoundingRule;

// >>> [S2-T09][S2-T11] bắt đầu: phép tính số tiền phải đóng = diện tích x đơn giá, làm tròn MỘT lần ở kết quả cuối (BigDecimal)
/**
 * [S2-T11] Phép tính số tiền phải đóng của khoản phải thu (AC-US19-01), thuần túy (không đụng CSDL) để kiểm thử trực tiếp.
 * <ul>
 * <li>{@link FeeCalcBasis#PER_M2}: diện tích x đơn giá.</li>
 * <li>{@link FeeCalcBasis#FIXED}: đơn giá là số tiền cố định mỗi hộ, diện tích không tham gia.</li>
 * </ul>
 * Toàn bộ dùng BigDecimal, không dùng double. Phép nhân giữ nguyên độ chính xác rồi mới làm tròn một lần theo {@link RoundingRule}.
 */
public final class ReceivableCalculator {

    /**
     * [S2-T09] QUY TẮC LÀM TRÒN MẶC ĐỊNH - ĐỀ XUẤT, CHỜ PO CHỐT (docs/Luu_Y_Cho_PO_S2.md mục B1). Đổi quy tắc cho các khoản phải thu
     * sinh MỚI chỉ cần sửa dòng này. Các khoản đã sinh giữ quy tắc đã lưu trong bản ghi của chúng.
     */
    public static final RoundingRule DEFAULT_ROUNDING = RoundingRule.VND_HALF_UP;

    private ReceivableCalculator() {
    }

    /** Diện tích hợp lệ để tính phí theo m²: có giá trị và lớn hơn 0 (AC-US19-03). */
    public static boolean isValidArea(BigDecimal areaM2) {
        return areaM2 != null && areaM2.signum() > 0;
    }

    /** Kết quả phép tính CHƯA làm tròn (PER_M2: diện tích x đơn giá, có thể có phần lẻ; FIXED: chính đơn giá). */
    public static BigDecimal rawAmount(FeeCalcBasis basis, BigDecimal areaM2, BigDecimal unitPrice) {
        if (basis == FeeCalcBasis.FIXED) {
            return unitPrice;
        }
        if (!isValidArea(areaM2)) {
            throw new IllegalArgumentException("Diện tích phải lớn hơn 0 để tính phí theo m².");
        }
        return areaM2.multiply(unitPrice);
    }

    /** Số tiền phải đóng đã làm tròn theo {@code rule}, scale 2 (đồng nguyên). */
    public static BigDecimal amount(FeeCalcBasis basis, BigDecimal areaM2, BigDecimal unitPrice, RoundingRule rule) {
        return rule.apply(rawAmount(basis, areaM2, unitPrice));
    }
}
// <<< [S2-T09][S2-T11] kết thúc
