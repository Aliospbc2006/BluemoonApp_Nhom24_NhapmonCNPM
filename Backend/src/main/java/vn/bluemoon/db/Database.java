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

    // >>> [S2-T42] bắt đầu: inWriteTransaction: giao dịch ghi của Sprint 2 chạy ở mức READ COMMITTED (sửa phát hiện F1 của lần rà soát Opus)
    /** Mức cô lập của giao dịch ghi Sprint 2 (xem {@link #inWriteTransaction}). Một chỗ đổi duy nhất. */
    public static final int WRITE_ISOLATION = Connection.TRANSACTION_READ_COMMITTED;

    /**
     * [S2-T42] Giống {@link #inTransaction} nhưng đặt mức cô lập READ COMMITTED cho giao dịch. Dùng cho mọi thao tác theo mẫu "khóa dòng
     * ({@code SELECT ... FOR UPDATE}) RỒI đọc tổng / đọc lại để quyết định": ghi nhận, sửa, hủy thanh toán và vô hiệu hóa / hạ vai trò tài khoản.
     *
     * <p>Lý do: MySQL 8 (InnoDB) mặc định REPEATABLE READ, ảnh chụp nhất quán được tạo ở câu SELECT thường ĐẦU TIÊN của giao dịch; câu
     * {@code FOR UPDATE} chỉ trả bản mới cho chính dòng bị khóa, còn mọi SELECT thường sau đó (tổng đã nộp, đếm quản trị, đọc lại thanh toán)
     * vẫn đọc ảnh chụp cũ nên người đến sau không thấy thao tác của người trước dù đã chờ được khóa. Ở READ COMMITTED mỗi câu SELECT thường
     * đọc dữ liệu đã commit mới nhất nên mẫu khóa-rồi-đọc đúng. H2 (dùng khi kiểm thử) vốn là READ COMMITTED. Mỗi lần mở một kết nối riêng
     * rồi đóng, nên mức cô lập đặt ở đây không rò sang giao dịch khác. LƯU Ý: chưa được chạy kiểm chứng trên MySQL 8 thật; ở MySQL, READ
     * COMMITTED với {@code binlog_format=STATEMENT} bị từ chối (mặc định của MySQL 8 là ROW nên không ảnh hưởng).
     */
    public <T> T inWriteTransaction(SqlFunction<Connection, T> work) {
        try (Connection connection = open()) {
            connection.setTransactionIsolation(WRITE_ISOLATION);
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
    // <<< [S2-T42] kết thúc
}
