package vn.bluemoon.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import vn.bluemoon.db.SqlErrors;
import vn.bluemoon.model.Account;
import vn.bluemoon.model.PasswordHash;
import vn.bluemoon.model.Role;

/**
 * [S1-T06] Truy cập bảng accounts.
 * [S1-T12] Đếm đăng nhập sai và khóa/mở khóa.
 * [S1-T16] Cập nhật mật khẩu băm.
 * [S1-T46] Vai trò của tài khoản.
 * Không có phương thức xóa tài khoản.
 */
public final class AccountDao {

    // >>> [S1-T06] bắt đầu: cột của bảng accounts, tìm theo tên đăng nhập / mã
    private static final String COLUMNS = "id, username, full_name, role, password_salt, password_hash,"
            + " password_iterations, failed_attempts, locked_until";

    public Optional<Account> findByUsername(Connection c, String username) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT " + COLUMNS + " FROM accounts WHERE username = ?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public Optional<Account> findById(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT " + COLUMNS + " FROM accounts WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }
    // <<< [S1-T06] kết thúc

    // >>> [S1-T46] bắt đầu: liệt kê tài khoản
    public List<Account> findAll(Connection c) throws SQLException {
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT " + COLUMNS + " FROM accounts ORDER BY username")) {
            List<Account> result = new ArrayList<>();
            while (rs.next()) {
                result.add(map(rs));
            }
            return result;
        }
    }
    // <<< [S1-T46] kết thúc

    // >>> [S1-T06] bắt đầu: đếm tài khoản
    public long count(Connection c) throws SQLException {
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM accounts")) {
            rs.next();
            return rs.getLong(1);
        }
    }
    // <<< [S1-T06] kết thúc

    // >>> [S1-T46] bắt đầu: đếm theo vai trò (giữ quản trị cuối cùng)
    public long countByRole(Connection c, Role role) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM accounts WHERE role = ?")) {
            ps.setString(1, role.name());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }
    // <<< [S1-T46] kết thúc

    // >>> [S1-T06] bắt đầu: thêm tài khoản, báo trùng tên đăng nhập
    /** Thêm tài khoản; ném DuplicateKeyException nếu trùng tên đăng nhập. */
    public long insert(Connection c, String username, String fullName, Role role, PasswordHash password)
            throws SQLException {
        String sql = "INSERT INTO accounts (username, full_name, role, password_salt, password_hash,"
                + " password_iterations) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, username);
            ps.setString(2, fullName);
            ps.setString(3, role.name());
            ps.setString(4, password.salt());
            ps.setString(5, password.hash());
            ps.setInt(6, password.iterations());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        } catch (SQLException e) {
            if (SqlErrors.isDuplicateKey(e)) {
                throw new DuplicateKeyException("Tên đăng nhập đã tồn tại", e);
            }
            throw e;
        }
    }
    // <<< [S1-T06] kết thúc

    // >>> [S1-T16] bắt đầu: đổi mật khẩu
    /** [S1-T16] Đặt mật khẩu mới và xóa trạng thái đăng nhập sai. */
    public void updatePassword(Connection c, long id, PasswordHash password) throws SQLException {
        String sql = "UPDATE accounts SET password_salt = ?, password_hash = ?, password_iterations = ?,"
                + " failed_attempts = 0, locked_until = NULL WHERE id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, password.salt());
            ps.setString(2, password.hash());
            ps.setInt(3, password.iterations());
            ps.setLong(4, id);
            ps.executeUpdate();
        }
    }
    // <<< [S1-T16] kết thúc

    // >>> [S1-T46] bắt đầu: gán vai trò
    /** [S1-T46] Gán vai trò; có hiệu lực ở lần đăng nhập sau. */
    public void updateRole(Connection c, long id, Role role) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE accounts SET role = ? WHERE id = ?")) {
            ps.setString(1, role.name());
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }
    // <<< [S1-T46] kết thúc

    // >>> [S1-T12] bắt đầu: đếm đăng nhập sai, khóa và mở khóa tài khoản
    /** [S1-T12] Tăng bộ đếm đăng nhập sai liên tiếp và trả về giá trị mới. */
    public int incrementFailedAttempts(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE accounts SET failed_attempts = failed_attempts + 1 WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = c.prepareStatement("SELECT failed_attempts FROM accounts WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** [S1-T12] Khóa tài khoản đến thời điểm {@code until}. */
    public void lock(Connection c, long id, LocalDateTime until) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE accounts SET locked_until = ? WHERE id = ?")) {
            ps.setObject(1, until);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    /** [S1-T12] AC-US02-03: đăng nhập đúng thì đặt lại bộ đếm và gỡ khóa. */
    public void clearFailures(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE accounts SET failed_attempts = 0, locked_until = NULL WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }
    // <<< [S1-T12] kết thúc

    // >>> [S1-T06] bắt đầu: ánh xạ dòng bảng sang Account
    private static Account map(ResultSet rs) throws SQLException {
        return new Account(
                rs.getLong("id"),
                rs.getString("username"),
                rs.getString("full_name"),
                Role.valueOf(rs.getString("role")),
                new PasswordHash(rs.getString("password_salt"), rs.getString("password_hash"),
                        rs.getInt("password_iterations")),
                rs.getInt("failed_attempts"),
                rs.getObject("locked_until", LocalDateTime.class));
    }
    // <<< [S1-T06] kết thúc
}
