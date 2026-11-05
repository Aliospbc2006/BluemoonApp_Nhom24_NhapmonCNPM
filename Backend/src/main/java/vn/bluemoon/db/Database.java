package vn.bluemoon.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import vn.bluemoon.config.AppConfig;

/**
 * [S1-T02][S1-T03] Điểm truy cập cơ sở dữ liệu: mở kết nối, chạy một đơn vị công việc trong giao dịch.
 * Các DAO nhận Connection từ đây nên nhiều thao tác có thể nằm chung một giao dịch.
 */
public final class Database {

    // >>> [S1-T02] bắt đầu: thông tin kết nối và hàm tạo
    private final String url;
    private final String user;
    private final String password;

    public Database(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }
    // <<< [S1-T02] kết thúc

    // >>> [S1-T03] bắt đầu: Database.from(config): tạo từ cấu hình cục bộ
    /** [S1-T03] Tạo từ cấu hình cục bộ. */
    public static Database from(AppConfig config) {
        return new Database(config.dbUrl(), config.dbUser(), config.dbPassword());
    }
    // <<< [S1-T03] kết thúc

    // >>> [S1-T02] bắt đầu: open() và read(): mở kết nối, chạy thao tác chỉ đọc
    public Connection open() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    /** Chạy một thao tác chỉ đọc / một câu lệnh đơn lẻ (tự commit). */
    public <T> T read(SqlFunction<Connection, T> work) {
        try (Connection connection = open()) {
            return work.apply(connection);
        } catch (SQLException e) {
            throw new DataAccessException("Lỗi truy cập cơ sở dữ liệu", e);
        }
    }
    // <<< [S1-T02] kết thúc

    // >>> [S1-T39] bắt đầu: inTransaction: nhiều thao tác trong một giao dịch (tạo nhân khẩu + biến động)
    /**
     * Chạy nhiều thao tác trong một giao dịch: commit khi thành công, rollback khi có bất kỳ ngoại lệ nào.
     * [S1-T39] Dùng để tạo nhân khẩu + biến động cùng lúc hoặc không gì cả.
     */
    public <T> T inTransaction(SqlFunction<Connection, T> work) {
        try (Connection connection = open()) {
            connection.setAutoCommit(false);
            try {
                T result = work.apply(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Lỗi truy cập cơ sở dữ liệu", e);
        }
    }
    // <<< [S1-T39] kết thúc
}
