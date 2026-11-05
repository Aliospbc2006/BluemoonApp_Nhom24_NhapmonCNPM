package vn.bluemoon.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import vn.bluemoon.model.PeriodType;
import vn.bluemoon.model.TemporaryPeriod;

/**
 * [S1-T41][S1-T43] Truy cập bảng temporary_periods. Chỉ thêm và đọc, không xóa.
 */
public final class TemporaryPeriodDao {

    // >>> [S1-T41] bắt đầu: cột và thứ tự đọc đợt tạm trú / tạm vắng
    private static final String COLUMNS = "p.id, p.resident_id, p.period_type, p.start_date, p.end_date, p.reason";
    private static final String ORDER = " ORDER BY p.start_date, p.id";
    // <<< [S1-T41] kết thúc


    // >>> [S1-T41] bắt đầu: đọc các đợt theo nhân khẩu, theo hộ, toàn bộ
    public List<TemporaryPeriod> findByResident(Connection c, long residentId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT " + COLUMNS + " FROM temporary_periods p WHERE p.resident_id = ?" + ORDER)) {
            ps.setLong(1, residentId);
            try (ResultSet rs = ps.executeQuery()) {
                return collect(rs);
            }
        }
    }

    public List<TemporaryPeriod> findByHousehold(Connection c, long householdId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT " + COLUMNS
                + " FROM temporary_periods p JOIN residents r ON r.id = p.resident_id WHERE r.household_id = ?" + ORDER)) {
            ps.setLong(1, householdId);
            try (ResultSet rs = ps.executeQuery()) {
                return collect(rs);
            }
        }
    }

    public List<TemporaryPeriod> findAll(Connection c) throws SQLException {
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT " + COLUMNS + " FROM temporary_periods p" + ORDER)) {
            return collect(rs);
        }
    }

    private static List<TemporaryPeriod> collect(ResultSet rs) throws SQLException {
        List<TemporaryPeriod> result = new ArrayList<>();
        while (rs.next()) {
            result.add(new TemporaryPeriod(
                    rs.getLong("id"),
                    rs.getLong("resident_id"),
                    PeriodType.valueOf(rs.getString("period_type")),
                    rs.getObject("start_date", LocalDate.class),
                    rs.getObject("end_date", LocalDate.class),
                    rs.getString("reason")));
        }
        return result;
    }
    // <<< [S1-T41] kết thúc
}
