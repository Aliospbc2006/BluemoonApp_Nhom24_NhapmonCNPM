package vn.bluemoon.service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.regex.Pattern;

// >>> [S2-T07] bắt đầu: cổng kiểm tra "khoản thu đã được sử dụng" (đã nối với khoản phải thu và thanh toán trong AppContext)
/**
 * [S2-T07] Cổng cho biết một khoản thu đã được sử dụng chưa (đã có khoản phải thu, thanh toán...). FeeService.delete từ chối xóa
 * nếu BẤT KỲ cổng nào trả về true (AC-US17-02).
 *
 * <p>CÁCH NỐI (bảng mới tham chiếu khoản thu): trong AppContext, ở danh sách {@code feeUsageGates}, thêm
 * {@code FeeUsageGate.byReference("tên_bảng", "fee_id")}, hoặc một lambda {@code (c, feeId) -> ...} tự viết nếu bảng tham chiếu gián tiếp.
 * [S2-T42] Hiện đã nối HAI cổng trong AppContext: {@code receivables.fee_id} (khối B) và {@code payments.fee_id} (khối C, gồm đóng góp tự nguyện
 * không có khoản phải thu); bảng nào về sau tham chiếu khoản thu cũng phải nối thêm một cổng ở đó.
 */
@FunctionalInterface
public interface FeeUsageGate {

    boolean isUsed(Connection c, long feeId) throws SQLException;

    /** Tên bảng / cột chỉ gồm chữ, số, gạch dưới (được nối vào câu SQL nên phải kiểm tra). */
    Pattern IDENTIFIER = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");

    /** Cổng "đã dùng" khi có ít nhất một dòng của {@code table} có {@code column} = mã khoản thu. */
    static FeeUsageGate byReference(String table, String column) {
        if (!IDENTIFIER.matcher(table).matches() || !IDENTIFIER.matcher(column).matches()) {
            throw new IllegalArgumentException("Tên bảng / cột không hợp lệ: " + table + "." + column);
        }
        String sql = "SELECT 1 FROM " + table + " WHERE " + column + " = ? LIMIT 1";
        return (c, feeId) -> {
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setLong(1, feeId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next();
                }
            }
        };
    }
}
// <<< [S2-T07] kết thúc
