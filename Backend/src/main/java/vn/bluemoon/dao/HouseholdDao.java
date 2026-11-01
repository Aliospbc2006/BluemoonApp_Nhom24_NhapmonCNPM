package vn.bluemoon.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import vn.bluemoon.db.SqlErrors;
import vn.bluemoon.model.Household;

/**
 * [S1-T18][S1-T20][S1-T31] Truy cập bảng households. Không có phương thức xóa hộ gia đình.
 */
public final class HouseholdDao {

    // >>> [S1-T18] bắt đầu: cột của bảng households
    private static final String COLUMNS = "id, apartment_number, owner_name, area_m2, contact";
    // <<< [S1-T18] kết thúc

    // >>> [S1-T20] bắt đầu: thêm hộ, báo trùng số căn hộ
    /** [S1-T20] Thêm hộ gia đình; ném DuplicateKeyException nếu trùng số căn hộ. */
    public long insert(Connection c, Household h) throws SQLException {
        String sql = "INSERT INTO households (apartment_number, owner_name, area_m2, contact) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, h.apartmentNumber());
            ps.setString(2, h.ownerName());
            ps.setBigDecimal(3, h.areaM2());
            ps.setString(4, h.contact());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        } catch (SQLException e) {
            if (SqlErrors.isDuplicateKey(e)) {
                throw new DuplicateKeyException("Số căn hộ đã tồn tại", e);
            }
            throw e;
        }
    }
    // <<< [S1-T20] kết thúc

    // >>> [S1-T31] bắt đầu: cập nhật hộ, báo trùng số căn hộ
    /** [S1-T31] Cập nhật hộ gia đình; ném DuplicateKeyException nếu số căn hộ mới trùng hộ khác. */
    public void update(Connection c, Household h) throws SQLException {
        String sql = "UPDATE households SET apartment_number = ?, owner_name = ?, area_m2 = ?, contact = ?,"
                + " updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, h.apartmentNumber());
            ps.setString(2, h.ownerName());
            ps.setBigDecimal(3, h.areaM2());
            ps.setString(4, h.contact());
            ps.setLong(5, h.id());
            ps.executeUpdate();
        } catch (SQLException e) {
            if (SqlErrors.isDuplicateKey(e)) {
                throw new DuplicateKeyException("Số căn hộ đã tồn tại", e);
            }
            throw e;
        }
    }
    // <<< [S1-T31] kết thúc

    // >>> [S1-T18] bắt đầu: tìm theo mã, tìm kiếm theo số căn hộ / tên chủ hộ, ánh xạ dòng
    public Optional<Household> findById(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT " + COLUMNS + " FROM households WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    /** Tìm theo số căn hộ hoặc tên chủ hộ (không phân biệt hoa thường); từ khóa rỗng trả về tất cả. */
    public List<Household> search(Connection c, String keyword) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM households WHERE LOWER(apartment_number) LIKE LOWER(?) ESCAPE '!'"
                + " OR LOWER(owner_name) LIKE LOWER(?) ESCAPE '!' ORDER BY apartment_number";
        String pattern = "%" + keyword.trim().replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                List<Household> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(map(rs));
                }
                return result;
            }
        }
    }

    private static Household map(ResultSet rs) throws SQLException {
        BigDecimal area = rs.getBigDecimal("area_m2");
        return new Household(rs.getLong("id"), rs.getString("apartment_number"), rs.getString("owner_name"), area,
                rs.getString("contact"));
    }
    // <<< [S1-T18] kết thúc
}
