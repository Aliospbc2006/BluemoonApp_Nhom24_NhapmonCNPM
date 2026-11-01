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

}
