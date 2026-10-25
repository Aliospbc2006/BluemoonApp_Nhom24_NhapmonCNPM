package vn.bluemoon.db;

/** [S1-T02] Lỗi truy cập dữ liệu (bọc SQLException). Thông báo gốc chỉ ghi log, không hiển thị cho người dùng. */
public class DataAccessException extends RuntimeException {

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
