package vn.bluemoon.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import vn.bluemoon.db.SqlErrors;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeCalcBasis;
import vn.bluemoon.model.FeeStatus;
import vn.bluemoon.model.FeeType;

// >>> [S2-T01][S2-T07] bắt đầu: truy cập bảng fees (thêm, tìm, liệt kê, kiểm tra trùng; sửa / đổi trạng thái / xóa cho T07)
/**
 * [S2-T01] Truy cập bảng fees. [S2-T07] Sửa hạn nộp / đơn giá, đổi trạng thái và xóa.
 * Mọi hàm nhận Connection để service gộp nhiều thao tác vào một giao dịch. Kiểm tra quyền và quy tắc nghiệp vụ nằm ở FeeService.
 */
public final class FeeDao {

    private static final String COLUMNS =
            "id, fee_name, fee_type, period_label, calc_basis, unit_price, due_date, fee_status";

    /** Thêm khoản thu. {@code nameKey}/{@code periodKey} là bản chuẩn hóa (chữ thường) dùng cho ràng buộc trùng. */
    public long insert(Connection c, Fee fee, String nameKey, String periodKey, String createdBy) throws SQLException {
        String sql = "INSERT INTO fees (fee_name, name_key, fee_type, period_label, period_key, calc_basis, unit_price,"
                + " due_date, fee_status, created_by) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, fee.name());
            ps.setString(2, nameKey);
            ps.setString(3, fee.type().name());
            ps.setString(4, fee.period());
            ps.setString(5, periodKey);
            if (fee.calcBasis() == null) {
                ps.setNull(6, Types.VARCHAR);
            } else {
                ps.setString(6, fee.calcBasis().name());
            }
            if (fee.unitPrice() == null) {
                ps.setNull(7, Types.DECIMAL);
            } else {
                ps.setBigDecimal(7, fee.unitPrice());
            }
            ps.setDate(8, Date.valueOf(fee.dueDate()));
            ps.setString(9, fee.status().name());
            ps.setString(10, createdBy);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        } catch (SQLException e) {
            if (SqlErrors.isDuplicateKey(e)) {
                throw new DuplicateKeyException("Khoản thu trùng tên và kỳ", e);
            }
            throw e;
        }
    }

    public Optional<Fee> findById(Connection c, long id) throws SQLException {
        return find(c, id, "");
    }

    /** Đọc và khóa dòng cho tới hết giao dịch (SELECT ... FOR UPDATE) để sửa / đổi trạng thái / xóa không chạy chồng nhau. */
    public Optional<Fee> findByIdForUpdate(Connection c, long id) throws SQLException {
        return find(c, id, " FOR UPDATE");
    }

    private Optional<Fee> find(Connection c, long id, String suffix) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT " + COLUMNS + " FROM fees WHERE id = ?" + suffix)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    /** Liệt kê theo loại và/hoặc trạng thái (null = không lọc), hạn nộp muộn nhất trước. */
    public List<Fee> list(Connection c, FeeType type, FeeStatus status) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT " + COLUMNS + " FROM fees WHERE 1 = 1");
        if (type != null) {
            sql.append(" AND fee_type = ?");
        }
        if (status != null) {
            sql.append(" AND fee_status = ?");
        }
        sql.append(" ORDER BY due_date DESC, fee_name, id");
        try (PreparedStatement ps = c.prepareStatement(sql.toString())) {
            int index = 1;
            if (type != null) {
                ps.setString(index++, type.name());
            }
            if (status != null) {
                ps.setString(index, status.name());
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Fee> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(map(rs));
                }
                return result;
            }
        }
    }

    /** Đã có khoản thu cùng tên và cùng kỳ (theo bản chuẩn hóa) chưa. */
    public boolean existsByKeys(Connection c, String nameKey, String periodKey) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT 1 FROM fees WHERE name_key = ? AND period_key = ?")) {
            ps.setString(1, nameKey);
            ps.setString(2, periodKey);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** [S2-T07] Cập nhật đơn giá hiện hành (null với khoản tự nguyện) và hạn nộp. */
    public void updatePriceAndDueDate(Connection c, long id, BigDecimal unitPrice, LocalDate dueDate)
            throws SQLException {
        String sql = "UPDATE fees SET unit_price = ?, due_date = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            if (unitPrice == null) {
                ps.setNull(1, Types.DECIMAL);
            } else {
                ps.setBigDecimal(1, unitPrice);
            }
            ps.setDate(2, Date.valueOf(dueDate));
            ps.setLong(3, id);
            ps.executeUpdate();
        }
    }

    /** [S2-T07] Đổi trạng thái (ngừng áp dụng / áp dụng lại). */
    public void updateStatus(Connection c, long id, FeeStatus status) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE fees SET fee_status = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?")) {
            ps.setString(1, status.name());
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    /** [S2-T07] Xóa khoản thu. Chỉ gọi sau khi service đã kiểm tra khoản thu chưa được sử dụng và đã xóa các phiên bản đơn giá. */
    public void delete(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM fees WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }

    private static Fee map(ResultSet rs) throws SQLException {
        String basis = rs.getString("calc_basis");
        return new Fee(rs.getLong("id"), rs.getString("fee_name"), FeeType.valueOf(rs.getString("fee_type")),
                rs.getString("period_label"), basis == null ? null : FeeCalcBasis.valueOf(basis),
                rs.getBigDecimal("unit_price"), rs.getDate("due_date").toLocalDate(),
                FeeStatus.valueOf(rs.getString("fee_status")));
    }
}
// <<< [S2-T01][S2-T07] kết thúc
