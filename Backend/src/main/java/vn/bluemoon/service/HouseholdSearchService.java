package vn.bluemoon.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import vn.bluemoon.dao.HouseholdDao;
import vn.bluemoon.db.Database;
import vn.bluemoon.model.Household;

/**
 * Tìm hộ gia đình (US-27).
 * [S3-T01] {@link #listAll}: mọi hộ theo thứ tự số căn hộ tự nhiên (AC-US27-04).
 * [S3-T02] {@link #search}: theo số căn hộ hoặc tên chủ hộ, không phân biệt hoa thường và dấu; {@link #noResultMessage} (AC-US27-01..03).
 * [S3-T03] Mỗi dòng kèm tổng số tiền còn nợ, tính bằng MỘT truy vấn tổng hợp (AC-US27-01).
 * Quyền: HOUSEHOLD_VIEW (Thủ quỹ và Quản trị); tổng nợ cần thêm FEE_VIEW (xem docs/Ma_Tran_Vai_Tro_S3.md).
 */
public final class HouseholdSearchService {

    // >>> [S3-T01] bắt đầu: thành phần phụ thuộc, listAll theo thứ tự số căn hộ tự nhiên, dựng dòng kết quả
    private final Database db;
    private final HouseholdDao households;
    private final SessionContext context;

    public HouseholdSearchService(Database db, HouseholdDao households, SessionContext context) {
        this.db = db;
        this.households = households;
        this.context = context;
    }

    /** Thứ tự số căn hộ tự nhiên: "2A" trước "10A", "A-9" trước "A-10"; bằng nhau thì theo mã hộ. */
    private static final Comparator<Household> BY_APARTMENT = (a, b) -> {
        int order = naturalCompare(a.apartmentNumber(), b.apartmentNumber());
        return order != 0 ? order : Long.compare(a.id(), b.id());
    };

    /** AC-US27-04: tất cả các hộ theo thứ tự số căn hộ (tự nhiên). Trả về danh sách rỗng nếu chưa có hộ nào. */
    public List<HouseholdSearchRow> listAll() {
        context.require(Permission.HOUSEHOLD_VIEW);
        return db.read(c -> rows(c, households.search(c, "")));
    }

    private List<HouseholdSearchRow> rows(Connection c, List<Household> found) throws SQLException {
        List<Household> sorted = new ArrayList<>(found);
        sorted.sort(BY_APARTMENT);
        List<HouseholdSearchRow> rows = new ArrayList<>(sorted.size());
        for (Household household : sorted) {
            rows.add(new HouseholdSearchRow(household));
        }
        // <<< [S3-T01] kết thúc
        // >>> [S3-T01] bắt đầu: trả về các dòng kết quả và so sánh số căn hộ tự nhiên
        return rows;
    }

    /**
     * So sánh tự nhiên, không phân biệt hoa thường: đoạn chữ số so theo giá trị số (bỏ số 0 đầu), đoạn khác so theo chữ; ở cùng vị trí,
     * đoạn chữ số đứng trước đoạn chữ.
     */
    static int naturalCompare(String left, String right) {
        String a = left == null ? "" : left.toLowerCase(Locale.ROOT);
        String b = right == null ? "" : right.toLowerCase(Locale.ROOT);
        int i = 0;
        int j = 0;
        while (i < a.length() && j < b.length()) {
            boolean digitsA = Character.isDigit(a.charAt(i));
            boolean digitsB = Character.isDigit(b.charAt(j));
            if (digitsA != digitsB) {
                return digitsA ? -1 : 1;
            }
            int endA = runEnd(a, i, digitsA);
            int endB = runEnd(b, j, digitsB);
            String partA = a.substring(i, endA);
            String partB = b.substring(j, endB);
            int order = digitsA ? compareNumbers(partA, partB) : partA.compareTo(partB);
            if (order != 0) {
                return order;
            }
            i = endA;
            j = endB;
        }
        return Integer.compare(a.length() - i, b.length() - j);
    }

    private static int runEnd(String text, int start, boolean digits) {
        int end = start;
        while (end < text.length() && Character.isDigit(text.charAt(end)) == digits) {
            end++;
        }
        return end;
    }

    private static int compareNumbers(String a, String b) {
        String x = a.replaceFirst("^0+(?=.)", "");
        String y = b.replaceFirst("^0+(?=.)", "");
        return x.length() != y.length() ? Integer.compare(x.length(), y.length()) : x.compareTo(y);
    }
    // <<< [S3-T01] kết thúc


}
