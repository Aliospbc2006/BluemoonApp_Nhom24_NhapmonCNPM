package vn.bluemoon.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import vn.bluemoon.model.Gender;
import vn.bluemoon.model.Resident;

/**
 * [S1-T22][S1-T24][S1-T28][S1-T34] Truy cập bảng residents.
 * AC-US11-03: cố ý KHÔNG có phương thức xóa nhân khẩu; rời hộ chỉ qua biến động.
 */
public final class ResidentDao {

    // >>> [S1-T22] bắt đầu: danh sách cột của bảng residents
    private static final String COLUMNS = "id, household_id, full_name, date_of_birth, gender, relation_to_owner, id_number";
    // <<< [S1-T22] kết thúc

    // >>> [S1-T24] bắt đầu: thêm nhân khẩu
    /** [S1-T24] Thêm nhân khẩu. */
    public long insert(Connection c, Resident r) throws SQLException {
        String sql = "INSERT INTO residents (household_id, full_name, date_of_birth, gender, relation_to_owner,"
                + " id_number) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, r.householdId());
            ps.setString(2, r.fullName());
            ps.setObject(3, r.dateOfBirth());
            ps.setString(4, r.gender().name());
            ps.setString(5, r.relationToOwner());
            ps.setString(6, r.idNumber());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }
    // <<< [S1-T24] kết thúc

    // >>> [S1-T34] bắt đầu: cập nhật thông tin nhân khẩu
    /** [S1-T34] Cập nhật thông tin nhân khẩu (không đổi hộ, không đổi trạng thái). */
    public void update(Connection c, Resident r) throws SQLException {
        String sql = "UPDATE residents SET full_name = ?, date_of_birth = ?, gender = ?, relation_to_owner = ?,"
                + " id_number = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, r.fullName());
            ps.setObject(2, r.dateOfBirth());
            ps.setString(3, r.gender().name());
            ps.setString(4, r.relationToOwner());
            ps.setString(5, r.idNumber());
            ps.setLong(6, r.id());
            ps.executeUpdate();
        }
    }
    // <<< [S1-T34] kết thúc

    // >>> [S1-T22] bắt đầu: tìm nhân khẩu theo mã
    public Optional<Resident> findById(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT " + COLUMNS + " FROM residents WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }
    // <<< [S1-T22] kết thúc

    // >>> [S1-T28] bắt đầu: nhân khẩu của một hộ (cho màn hình chi tiết hộ)
    /** [S1-T28] Nhân khẩu của một hộ (kể cả đã rời đi, vì vẫn nằm trong lịch sử). */
    public List<Resident> findByHousehold(Connection c, long householdId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT " + COLUMNS + " FROM residents WHERE household_id = ? ORDER BY id")) {
            ps.setLong(1, householdId);
            try (ResultSet rs = ps.executeQuery()) {
                return collect(rs);
            }
        }
    }
    // <<< [S1-T28] kết thúc

    // >>> [S1-T22][S1-T28] bắt đầu: đọc toàn bộ nhân khẩu và ánh xạ dòng sang đối tượng
    public List<Resident> findAll(Connection c) throws SQLException {
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT " + COLUMNS + " FROM residents ORDER BY household_id, id")) {
            return collect(rs);
        }
    }

    private static List<Resident> collect(ResultSet rs) throws SQLException {
        List<Resident> result = new ArrayList<>();
        while (rs.next()) {
            result.add(map(rs));
        }
        return result;
    }

    private static Resident map(ResultSet rs) throws SQLException {
        return new Resident(
                rs.getLong("id"),
                rs.getLong("household_id"),
                rs.getString("full_name"),
                rs.getObject("date_of_birth", LocalDate.class),
                Gender.valueOf(rs.getString("gender")),
                rs.getString("relation_to_owner"),
                rs.getString("id_number"));
    }
    // <<< [S1-T22][S1-T28] kết thúc
}
