package vn.bluemoon.service;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import vn.bluemoon.model.FeeCalcBasis;
import vn.bluemoon.model.Receivable;

// >>> [S2-T15] bắt đầu: sinh chuỗi diễn giải cách tính (diện tích x đơn giá = số tiền phải đóng) từ giá trị ĐÃ LƯU của khoản phải thu
/**
 * [S2-T15] Diễn giải cách tính của một khoản phải thu (US-20). Chỉ dùng các giá trị đã chụp trong {@link Receivable} (diện tích,
 * đơn giá, quy tắc làm tròn) nên luôn hiển thị đúng đơn giá và diện tích TẠI THỜI ĐIỂM SINH dù sau đó đã đổi (AC-US20-02).
 * Lớp thuần túy, không đụng CSDL, để kiểm thử chuỗi diễn giải. Số tiền dùng {@link Money#format} (hàm định dạng VND chung).
 */
public record ReceivableExplanation(Receivable receivable) {

    /** Kết quả phép tính trước khi làm tròn, tính lại từ các đầu vào đã lưu. */
    public BigDecimal rawAmount() {
        return ReceivableCalculator.rawAmount(receivable.calcBasis(), receivable.areaM2(), receivable.unitPrice());
    }

    /** Tên khoản thu và kỳ thu, ví dụ {@code Phí quản lý - kỳ 11/2026}. */
    public String title() {
        return receivable.feeName() + " - kỳ " + receivable.period();
    }

    /** Đơn giá kèm đơn vị: {@code 7.000 đ/m²} hoặc {@code 120.000 đ/hộ}. */
    public String unitPriceText() {
        return Money.format(receivable.unitPrice()) + (receivable.calcBasis() == FeeCalcBasis.PER_M2 ? "/m²" : "/hộ");
    }

    /** Diện tích đã lưu: {@code 72,5 m²}; khoản cố định mỗi hộ không dùng diện tích. */
    public String areaText() {
        return receivable.areaM2() == null ? "không dùng (số tiền cố định mỗi hộ)" : Money.formatNumber(receivable.areaM2()) + " m²";
    }

    /** Công thức: {@code 72,5 m² × 7.000 đ/m² = 507.500 đ}. */
    public String formula() {
        if (receivable.calcBasis() == FeeCalcBasis.FIXED) {
            return "Số tiền cố định mỗi hộ = " + Money.format(receivable.amountDue());
        }
        return areaText() + " × " + unitPriceText() + " = " + Money.format(receivable.amountDue());
    }

    /** Ghi chú làm tròn: nêu kết quả gốc và quy tắc đã dùng, hoặc cho biết không cần làm tròn. */
    public String roundingNote() {
        BigDecimal raw = rawAmount();
// <<< [S2-T15] kết thúc
// >>> [S3-T33] bắt đầu: quy tắc làm tròn chỉ nêu mô tả tiếng Việt, không lộ mã nội bộ VND_HALF_UP (rà soát R-02)
        String rule = receivable.roundingRule().description();
// <<< [S3-T33] kết thúc
// >>> [S2-T15] bắt đầu: tiếp tục ghi chú làm tròn và hàm định dạng số
        if (raw.compareTo(receivable.amountDue()) == 0) {
            return "Kết quả là số nguyên đồng nên không phải làm tròn. Quy tắc làm tròn đã lưu: " + rule + ".";
        }
        return "Kết quả phép nhân là " + plain(raw) + " đ, được " + receivable.roundingRule().description() + " thành "
                + Money.format(receivable.amountDue()) + ". Quy tắc: " + rule + ".";
    }

    /** Các dòng diễn giải theo thứ tự hiển thị. */
    public List<String> lines() {
        List<String> lines = new ArrayList<>();
        lines.add("Khoản thu: " + receivable.feeName());
        lines.add("Kỳ thu: " + receivable.period());
        lines.add("Hộ: " + receivable.apartmentNumber() + " - " + receivable.ownerName());
        if (receivable.calcBasis() == FeeCalcBasis.PER_M2) {
            lines.add("Diện tích căn hộ (đã lưu lúc sinh khoản phải thu): " + areaText());
        }
        lines.add("Đơn giá (đã lưu lúc sinh khoản phải thu): " + unitPriceText());
        lines.add("Cách tính: " + formula());
        lines.add("Làm tròn: " + roundingNote());
        lines.add("Số tiền phải đóng: " + Money.format(receivable.amountDue()));
        return lines;
    }

    /** Toàn bộ diễn giải thành một chuỗi nhiều dòng. */
    public String text() {
        return String.join("\n", lines());
    }

    /** Số có tối đa 4 chữ số thập phân (kết quả nhân diện tích 2 chữ số với đơn giá 2 chữ số), dấu chấm ngăn nghìn, phẩy thập phân. */
    private static String plain(BigDecimal amount) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.ROOT);
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');
        return new DecimalFormat("#,##0.####", symbols).format(amount);
    }
}
// <<< [S2-T15] kết thúc
