package vn.bluemoon.db;

import java.sql.SQLException;

/** [S1-T02] Hàm làm việc với một kết nối, được phép ném SQLException. */
@FunctionalInterface
public interface SqlFunction<A, R> {
    R apply(A argument) throws SQLException;
}
