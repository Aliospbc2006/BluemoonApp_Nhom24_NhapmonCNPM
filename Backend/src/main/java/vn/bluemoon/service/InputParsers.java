package vn.bluemoon.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * [S1-T20][S1-T24][S1-T39][S1-T43] Đọc dữ liệu người dùng nhập dạng chữ: ngày dd/MM/yyyy (chặt chẽ, từ chối 31/02) và
 * diện tích (số dương, tối đa 2 chữ số thập phân).
 */
public final class InputParsers {


    // >>> [S1-T20] bắt đầu: hằng số kiểm tra diện tích
    private static final Pattern DECIMAL = Pattern.compile("[0-9]+([.][0-9]+)?");
    private static final BigDecimal MAX_AREA = new BigDecimal("10000");
    // <<< [S1-T20] kết thúc


    // >>> [S1-T20] bắt đầu: parseArea: diện tích dương, tối đa 2 chữ số thập phân, chấp nhận dấu phẩy
    /**
     * [S1-T20] AC-US06-03: rỗng, không phải số, bằng 0, âm đều bị từ chối bằng thông báo riêng cho trường "area".
     * Chấp nhận dấu phẩy thập phân kiểu Việt Nam (75,5).
     */
    static BigDecimal parseArea(String text, Errors errors) {
        String value = text == null ? "" : text.trim();
        if (value.isEmpty()) {
            errors.add("area", "Diện tích là bắt buộc.");
            return null;
        }
        if (value.indexOf('.') < 0) {
            value = value.replace(',', '.');
        }
        if (value.startsWith("-")) {
            errors.add("area", "Diện tích phải lớn hơn 0.");
            return null;
        }
        if (!DECIMAL.matcher(value).matches()) {
            errors.add("area", "Diện tích phải là một số (ví dụ 75.5).");
            return null;
        }
        BigDecimal area = new BigDecimal(value);
        if (area.signum() <= 0) {
            errors.add("area", "Diện tích phải lớn hơn 0.");
            return null;
        }
        if (area.stripTrailingZeros().scale() > 2) {
            errors.add("area", "Diện tích chỉ được có tối đa 2 chữ số thập phân.");
            return null;
        }
        if (area.compareTo(MAX_AREA) > 0) {
            errors.add("area", "Diện tích không được vượt quá 10.000 m².");
            return null;
        }
        return area.setScale(2);
    }
    // <<< [S1-T20] kết thúc


    // >>> [S1-T20][S1-T24][S1-T43] bắt đầu: requireText: chuỗi bắt buộc có giới hạn độ dài (chủ hộ, họ tên, lý do)
    /** Chuỗi bắt buộc, cắt khoảng trắng hai đầu, không dài quá {@code max}. */
    static String requireText(String text, String field, String label, int max, Errors errors) {
        String value = text == null ? "" : text.trim();
        if (value.isEmpty()) {
            errors.add(field, label + " là bắt buộc.");
            return null;
        }
        if (value.length() > max) {
            errors.add(field, label + " không được dài quá " + max + " ký tự.");
            return null;
        }
        return value;
    }
    // <<< [S1-T20][S1-T24][S1-T43] kết thúc
}
