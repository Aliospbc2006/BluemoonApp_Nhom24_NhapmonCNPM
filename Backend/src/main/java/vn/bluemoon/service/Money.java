package vn.bluemoon.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.regex.Pattern;

// >>> [S2-T02][S2-T03] bắt đầu: định dạng và đọc số tiền VND dùng chung (BigDecimal, không dùng double)
/**
 * [S2-T02][S2-T03] Định dạng và đọc số tiền VND. HÀM CHUNG: mọi màn hình / báo cáo hiển thị tiền gọi {@link #format}.
 *
 * <p>Quy ước nhập (ĐỀ XUẤT, xem docs/Luu_Y_Cho_PO_S2.md): dấu chấm là dấu ngăn hàng nghìn kiểu Việt Nam khi đứng trước đúng
 * ba chữ số ("7.000" = 7000); dấu phẩy là dấu thập phân ("7000,5"); số chỉ có chữ số và một dấu thập phân (chấm hoặc phẩy)
 * kèm 1-2 chữ số cũng được đọc là số thập phân ("7.5", "7,50"). Chuỗi mơ hồ như "7,500" bị từ chối thay vì đoán. Chấp nhận
 * hậu tố "đ", "vnd", "vnđ".
 */
public final class Money {

    /** Số tiền lớn nhất chấp nhận cho một đơn giá / số tiền: 1 tỷ đồng. */
    public static final BigDecimal MAX = new BigDecimal("1000000000");

    private static final Pattern THOUSANDS = Pattern.compile("[0-9]{1,3}(\\.[0-9]{3})+(,[0-9]{1,2})?");
    private static final Pattern PLAIN = Pattern.compile("[0-9]+([.,][0-9]{1,2})?");

    private Money() {
    }

    /** "7.000 đ" (có phần thập phân khi cần: "7.000,5 đ"). Null trả về chuỗi rỗng. */
    public static String format(BigDecimal amount) {
        return amount == null ? "" : formatNumber(amount) + " đ";
    }

    /** "7.000" (không hậu tố) để điền vào ô nhập; đọc lại được bằng {@link #parse}. */
    public static String formatNumber(BigDecimal amount) {
        if (amount == null) {
            return "";
        }
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.ROOT);
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');
        DecimalFormat format = new DecimalFormat("#,##0.##", symbols);
        format.setParseBigDecimal(true);
        format.setRoundingMode(RoundingMode.HALF_UP);
        return format.format(amount);
    }

    /**
     * Đọc số tiền dương. Ghi lỗi vào {@code errors} (theo {@code field}) và trả về null nếu không hợp lệ: không phải số, bằng 0
     * hoặc âm, quá 2 chữ số thập phân, hoặc lớn hơn {@link #MAX}. Kết quả có đúng 2 chữ số thập phân.
     */
    static BigDecimal parsePositive(String text, String field, String label, Errors errors) {
        String value = text == null ? "" : text.trim().toLowerCase(Locale.ROOT).replace(" ", "");
        for (String suffix : new String[] {"vnđ", "vnd", "đ"}) {
            if (value.endsWith(suffix)) {
                value = value.substring(0, value.length() - suffix.length());
                break;
            }
        }
        if (value.startsWith("-")) {
            errors.add(field, label + " phải lớn hơn 0.");
            return null;
        }
        String normalized;
        if (THOUSANDS.matcher(value).matches()) {
            normalized = value.replace(".", "").replace(',', '.');
        } else if (PLAIN.matcher(value).matches()) {
            normalized = value.replace(',', '.');
        } else {
            errors.add(field, label + " không hợp lệ, hãy nhập số tiền như 7.000 hoặc 7000.");
            return null;
        }
        BigDecimal amount = new BigDecimal(normalized);
        if (amount.signum() <= 0) {
            errors.add(field, label + " phải lớn hơn 0.");
            return null;
        }
        if (amount.compareTo(MAX) > 0) {
            errors.add(field, label + " không được vượt quá " + format(MAX) + ".");
            return null;
        }
        return amount.setScale(2, RoundingMode.UNNECESSARY);
    }
}
// <<< [S2-T02][S2-T03] kết thúc
