package vn.bluemoon.dao;

/** [S1-T20][S1-T24] Vi phạm ràng buộc duy nhất (ví dụ trùng số căn hộ, trùng tên đăng nhập). */
// >>> [S1-T20][S1-T24] bắt đầu: vi phạm ràng buộc duy nhất (số căn hộ, tên đăng nhập)
public class DuplicateKeyException extends RuntimeException {

    public DuplicateKeyException(String message, Throwable cause) {
        super(message, cause);
    }
    // <<< [S1-T20][S1-T24] kết thúc
}
