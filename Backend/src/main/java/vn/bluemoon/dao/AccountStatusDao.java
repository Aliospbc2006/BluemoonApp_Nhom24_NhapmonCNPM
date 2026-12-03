package vn.bluemoon.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

import vn.bluemoon.model.AccountStatus;

// >>> [S2-T38][S2-T39] bắt đầu: truy cập bảng account_status (vô hiệu hóa thay vì xóa); không có phương thức xóa tài khoản
/**
 * [S2-T38] Truy cập bảng {@code account_status} (script 11). Tài khoản không có dòng nào là đang hoạt động. Ghi bằng "kiểm tra rồi UPDATE / INSERT"
 * trong cùng giao dịch (không dùng MERGE hay ON DUPLICATE KEY để chạy giống nhau trên H2 và MySQL). KHÔNG có phương thức xóa tài khoản.
 */
public final class AccountStatusDao {

    /** Tài khoản có đang bị vô hiệu hóa không. */
    public boolean isDisabled(Connection c, long accountId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT status FROM account_status WHERE account_id = ?")) {
            ps.setLong(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && AccountStatus.DISABLED.name().equals(rs.getString(1));
            }
        }
    }

    /** Trạng thái của mọi tài khoản đã có dòng ở bảng (tài khoản vắng mặt là ACTIVE). */
    public Map<Long, AccountStatus> findAll(Connection c) throws SQLException {
        Map<Long, AccountStatus> result = new HashMap<>();
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT account_id, status FROM account_status")) {
            while (rs.next()) {
                result.put(rs.getLong(1), AccountStatus.valueOf(rs.getString(2)));
            }
        }
        return result;
    }

    /** Đặt trạng thái, ghi người thao tác và thời điểm (giờ cơ sở dữ liệu). */
    public void setStatus(Connection c, long accountId, AccountStatus status, String changedBy) throws SQLException {
        boolean exists;
        try (PreparedStatement ps = c.prepareStatement("SELECT 1 FROM account_status WHERE account_id = ?")) {
            ps.setLong(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                exists = rs.next();
            }
        }
        String sql = exists
                ? "UPDATE account_status SET status = ?, changed_by = ?, changed_at = CURRENT_TIMESTAMP WHERE account_id = ?"
                : "INSERT INTO account_status (status, changed_by, account_id) VALUES (?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setString(2, changedBy);
            ps.setLong(3, accountId);
            ps.executeUpdate();
        }
    }

    /**
     * Khóa các dòng tài khoản quản trị (SELECT ... FOR UPDATE) để hai quản trị viên không cùng vô hiệu hóa / hạ vai trò hai quản trị khác
     * cùng lúc rồi để lại hệ thống không còn quản trị nào. Gọi TRƯỚC {@link #countActiveAdmins}.
     */
    public void lockAdmins(Connection c) throws SQLException {
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT id FROM accounts WHERE role = 'ADMIN' ORDER BY id FOR UPDATE")) {
            while (rs.next()) {
                // chỉ cần giữ khóa
            }
        }
    }

    /**
     * Khóa dòng của MỘT tài khoản (SELECT ... FOR UPDATE) để hai quản trị viên cùng vô hiệu hóa / kích hoạt lại cùng một tài khoản phải chạy
     * lần lượt (người đến sau thấy trạng thái người trước vừa ghi, không cùng INSERT dòng trạng thái đầu tiên: phát hiện F4). Với tài khoản
     * quản trị, gọi SAU {@link #lockAdmins} để mọi giao dịch khóa theo cùng một thứ tự (các dòng quản trị theo id, rồi tới dòng đích), tránh
     * khóa chết khi hai quản trị vô hiệu hóa lẫn nhau.
     * @return true nếu tài khoản tồn tại
     */
    public boolean lockAccount(Connection c, long accountId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT id FROM accounts WHERE id = ? FOR UPDATE")) {
            ps.setLong(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Số tài khoản Quản trị hệ thống ĐANG HOẠT ĐỘNG (không tính tài khoản đã vô hiệu hóa). */
    public long countActiveAdmins(Connection c) throws SQLException {
        String sql = "SELECT COUNT(*) FROM accounts a WHERE a.role = 'ADMIN' AND NOT EXISTS"
                + " (SELECT 1 FROM account_status s WHERE s.account_id = a.id AND s.status = 'DISABLED')";
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getLong(1);
        }
    }
}
// <<< [S2-T38][S2-T39] kết thúc
