package vn.bluemoon.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import vn.bluemoon.model.Movement;
import vn.bluemoon.model.MovementType;

/**
 * [S1-T37][S1-T39] Truy cập bảng movements. Biến động chỉ thêm, không sửa, không xóa (giữ lịch sử).
 */
public final class MovementDao {

    // >>> [S1-T37] bắt đầu: cột và thứ tự đọc biến động
    private static final String COLUMNS = "m.id, m.resident_id, m.movement_type, m.effective_date, m.note, m.recorded_by";
    private static final String ORDER = " ORDER BY m.effective_date, m.id";
    // <<< [S1-T37] kết thúc

    // >>> [S1-T39] bắt đầu: ghi một biến động
    /** [S1-T39] Ghi một biến động. */
    public long insert(Connection c, Movement m) throws SQLException {
        String sql = "INSERT INTO movements (resident_id, movement_type, effective_date, note, recorded_by)"
                + " VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, m.residentId());
            ps.setString(2, m.type().name());
            ps.setObject(3, m.effectiveDate());
            ps.setString(4, m.note());
            ps.setString(5, m.recordedBy());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }
    // <<< [S1-T39] kết thúc

    // >>> [S1-T37] bắt đầu: lịch sử biến động của một nhân khẩu
    /** Lịch sử biến động của một nhân khẩu, theo ngày hiệu lực tăng dần. */
    public List<Movement> findByResident(Connection c, long residentId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT " + COLUMNS + " FROM movements m WHERE m.resident_id = ?" + ORDER)) {
            ps.setLong(1, residentId);
            try (ResultSet rs = ps.executeQuery()) {
                return collect(rs);
            }
        }
    }
    // <<< [S1-T37] kết thúc

    // >>> [S1-T28] bắt đầu: biến động của mọi nhân khẩu trong một hộ
    /** [S1-T28] Biến động của mọi nhân khẩu trong một hộ. */
    public List<Movement> findByHousehold(Connection c, long householdId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT " + COLUMNS
                + " FROM movements m JOIN residents r ON r.id = m.resident_id WHERE r.household_id = ?" + ORDER)) {
            ps.setLong(1, householdId);
            try (ResultSet rs = ps.executeQuery()) {
                return collect(rs);
            }
        }
    }
    // <<< [S1-T28] kết thúc

    // >>> [S1-T37] bắt đầu: đọc toàn bộ biến động và ánh xạ dòng
    public List<Movement> findAll(Connection c) throws SQLException {
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT " + COLUMNS + " FROM movements m" + ORDER)) {
            return collect(rs);
        }
    }

    private static List<Movement> collect(ResultSet rs) throws SQLException {
        List<Movement> result = new ArrayList<>();
        while (rs.next()) {
            result.add(new Movement(
                    rs.getLong("id"),
                    rs.getLong("resident_id"),
                    MovementType.valueOf(rs.getString("movement_type")),
                    rs.getObject("effective_date", LocalDate.class),
                    rs.getString("note"),
                    rs.getString("recorded_by")));
        }
        return result;
    }
    // <<< [S1-T37] kết thúc
}
