package vn.bluemoon.db;

import java.sql.SQLException;

/** [S1-T20][S1-T24] Nhận biết lỗi trùng khóa duy nhất ở cả MySQL (1062) lẫn H2 (23505). */
public final class SqlErrors {

    private SqlErrors() {
    }

    // >>> [S1-T20][S1-T24] bắt đầu: nhận biết trùng khóa duy nhất (MySQL 1062 / H2 23505) cho số căn hộ và nhân khẩu
    public static boolean isDuplicateKey(SQLException e) {
        return e.getErrorCode() == 1062 || "23505".equals(e.getSQLState());
    }
    // <<< [S1-T20][S1-T24] kết thúc
}
