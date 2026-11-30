package vn.bluemoon.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import vn.bluemoon.db.SqlErrors;
import vn.bluemoon.model.FeeCalcBasis;
import vn.bluemoon.model.Receivable;
import vn.bluemoon.model.RoundingRule;

// >>> [S2-T10][S2-T12] bắt đầu: truy cập bảng receivables (thêm, tìm, liệt kê, báo trùng theo hộ + khoản thu + kỳ)
/**
 * [S2-T10] Truy cập bảng receivables. Mọi hàm nhận Connection để service gộp nhiều thao tác vào một giao dịch. Chỉ có thêm và đọc:
 * không có hàm sửa hay xóa (khoản phải thu là bản chụp lúc sinh). [S2-T12] {@link #insert} ném {@link DuplicateKeyException} khi
 * trùng (hộ, khoản thu, kỳ). Kiểm tra quyền và quy tắc nghiệp vụ nằm ở ReceivableService.
 */
public final class ReceivableDao {

    private static final String SELECT = "SELECT r.id, r.household_id, h.apartment_number, h.owner_name, r.fee_id, f.fee_name,"
            + " r.period_label, r.calc_basis, r.area_m2, r.unit_price, r.rounding_rule, r.amount_due"
            + " FROM receivables r JOIN households h ON h.id = r.household_id JOIN fees f ON f.id = r.fee_id";
    private static final String ORDER = " ORDER BY h.apartment_number, r.id";

    /** Thêm một khoản phải thu (bản chụp). {@code periodKey} là kỳ viết thường dùng cho ràng buộc trùng. @return mã mới */
    public long insert(Connection c, long householdId, long feeId, String periodLabel, String periodKey, FeeCalcBasis basis,
                       BigDecimal areaM2, BigDecimal unitPrice, RoundingRule rule, BigDecimal amountDue, String createdBy)
            throws SQLException {
        String sql = "INSERT INTO receivables (household_id, fee_id, period_label, period_key, calc_basis, area_m2, unit_price,"
                + " rounding_rule, amount_due, created_by) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, householdId);
            ps.setLong(2, feeId);
            ps.setString(3, periodLabel);
            ps.setString(4, periodKey);
            ps.setString(5, basis.name());
            if (areaM2 == null) {
                ps.setNull(6, Types.DECIMAL);
            } else {
                ps.setBigDecimal(6, areaM2);
            }
            ps.setBigDecimal(7, unitPrice);
            ps.setString(8, rule.name());
            ps.setBigDecimal(9, amountDue);
            ps.setString(10, createdBy);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        } catch (SQLException e) {
            if (SqlErrors.isDuplicateKey(e)) {
                throw new DuplicateKeyException("Khoản phải thu trùng hộ, khoản thu và kỳ", e);
            }
            throw e;
        }
    }

    public Optional<Receivable> findById(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + " WHERE r.id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    /** Khoản phải thu của một hộ cho một khoản thu (mỗi khoản thu có đúng một kỳ nên tối đa một dòng). */
    public Optional<Receivable> findByHouseholdAndFee(Connection c, long householdId, long feeId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + " WHERE r.household_id = ? AND r.fee_id = ?" + ORDER)) {
            ps.setLong(1, householdId);
            ps.setLong(2, feeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    /** Các khoản phải thu của một khoản thu, theo số căn hộ. */
    public List<Receivable> listByFee(Connection c, long feeId) throws SQLException {
        return list(c, " WHERE r.fee_id = ?", feeId);
    }

    /** Các khoản phải thu của một hộ. */
    public List<Receivable> listByHousehold(Connection c, long householdId) throws SQLException {
        return list(c, " WHERE r.household_id = ?", householdId);
    }

    private List<Receivable> list(Connection c, String where, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + where + ORDER)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                List<Receivable> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(map(rs));
                }
                return result;
            }
        }
    }

    /** [S2-T12] Mã các hộ đã có khoản phải thu của khoản thu này trong kỳ này (để kiểm tra trùng trước khi thêm). */
    public Set<Long> householdIdsWithReceivable(Connection c, long feeId, String periodKey) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT household_id FROM receivables WHERE fee_id = ? AND period_key = ?")) {
            ps.setLong(1, feeId);
            ps.setString(2, periodKey);
            try (ResultSet rs = ps.executeQuery()) {
                Set<Long> result = new HashSet<>();
                while (rs.next()) {
                    result.add(rs.getLong(1));
                }
                return result;
            }
        }
    }

    private static Receivable map(ResultSet rs) throws SQLException {
        return new Receivable(rs.getLong("id"), rs.getLong("household_id"), rs.getString("apartment_number"),
                rs.getString("owner_name"), rs.getLong("fee_id"), rs.getString("fee_name"), rs.getString("period_label"),
                FeeCalcBasis.valueOf(rs.getString("calc_basis")), rs.getBigDecimal("area_m2"),
                rs.getBigDecimal("unit_price"), RoundingRule.valueOf(rs.getString("rounding_rule")),
                rs.getBigDecimal("amount_due"));
    }
}
// <<< [S2-T10][S2-T12] kết thúc
