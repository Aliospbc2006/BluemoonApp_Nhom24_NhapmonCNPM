package vn.bluemoon.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

// >>> [S2-T09] bắt đầu: quy tắc làm tròn VND (ĐỀ XUẤT, chờ PO chốt) đặt sau một tên rõ ràng
/**
 * [S2-T09] Quy tắc làm tròn số tiền VND. <b>ĐỀ XUẤT, chờ PO chốt</b> (xem docs/Luu_Y_Cho_PO_S2.md mục B1): quy tắc mặc định đang dùng là
 * {@link #VND_HALF_UP}, đặt ở MỘT chỗ duy nhất: {@code ReceivableCalculator.DEFAULT_ROUNDING}. PO đổi ý thì chỉ sửa hằng số đó.
 *
 * <p>Tên quy tắc được lưu cùng mỗi khoản phải thu (cột {@code rounding_rule}), nên đổi mặc định về sau không làm đổi các khoản đã sinh
 * và màn hình diễn giải vẫn cho biết khoản đó đã làm tròn theo quy tắc nào. Không đổi tên hằng số đã có dữ liệu.
 * Kết quả luôn là số nguyên đồng nhưng giữ scale 2 như cột {@code DECIMAL(17,2)}.
 */
public enum RoundingRule {
    /** Về đồng nguyên, từ 0,5 đồng trở lên thì lên (mặc định đề xuất). */
    VND_HALF_UP("làm tròn về đồng nguyên, từ 0,5 đồng trở lên thì lên", RoundingMode.HALF_UP),
    /** Về đồng nguyên, đúng 0,5 đồng thì về số chẵn (làm tròn của ngân hàng). */
    VND_HALF_EVEN("làm tròn về đồng nguyên, đúng 0,5 đồng thì về số chẵn", RoundingMode.HALF_EVEN),
    /** Bỏ phần lẻ. */
    VND_DOWN("bỏ phần lẻ dưới 1 đồng", RoundingMode.DOWN),
    /** Có phần lẻ thì lên đồng kế tiếp. */
    VND_UP("có phần lẻ thì lên đồng kế tiếp", RoundingMode.UP);

    private final String description;
    private final RoundingMode mode;

    RoundingRule(String description, RoundingMode mode) {
        this.description = description;
        this.mode = mode;
    }

    /** Mô tả bằng tiếng Việt, dùng cho màn hình diễn giải. */
    public String description() {
        return description;
    }

    /** Làm tròn về đồng nguyên theo quy tắc này; kết quả có scale 2 (ví dụ 474383.00). */
    public BigDecimal apply(BigDecimal amount) {
        return amount.setScale(0, mode).setScale(2);
    }
}
// <<< [S2-T09] kết thúc
