package vn.bluemoon.service;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * [S3-T02] Chuẩn hóa chữ để so khớp khi tìm kiếm: không phân biệt hoa thường và dấu tiếng Việt. Dùng chung cho mọi
 * chức năng tìm kiếm (tìm nhân khẩu của Sprint 3 gọi lại hàm này).
 */
public final class SearchText {

    // >>> [S3-T02] bắt đầu: chuẩn hóa chữ tìm kiếm (bỏ dấu, hạ chữ thường, gộp khoảng trắng)
    private static final Pattern MARKS = Pattern.compile("\\p{M}+");
    private static final Pattern SPACES = Pattern.compile("\\s+");
    private static final Pattern NOT_ALNUM = Pattern.compile("[^\\p{L}\\p{N}]+");

    private SearchText() {
    }

    /**
     * Bỏ dấu (kể cả "đ" thành "d"), hạ chữ thường, bỏ khoảng trắng đầu cuối và gộp khoảng trắng liền nhau.
     * Null và chuỗi rỗng cho kết quả rỗng. Ví dụ: {@code fold("  Nguyễn  ĐỨC ")} là {@code "nguyen duc"}.
     */
    public static String fold(String text) {
        if (text == null) {
            return "";
        }
        String decomposed = Normalizer.normalize(text, Normalizer.Form.NFD);
        String plain = MARKS.matcher(decomposed).replaceAll("").replace('đ', 'd').replace('Đ', 'D');
        return SPACES.matcher(plain.toLowerCase(Locale.ROOT).trim()).replaceAll(" ");
    }

    /** Giữ lại chữ và số của một chuỗi đã {@link #fold}: "a-101" và "a 101" đều thành "a101". */
    public static String compact(String folded) {
        return NOT_ALNUM.matcher(folded).replaceAll("");
    }
    // <<< [S3-T02] kết thúc
}
