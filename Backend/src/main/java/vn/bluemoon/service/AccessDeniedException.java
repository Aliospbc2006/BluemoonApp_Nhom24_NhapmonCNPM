package vn.bluemoon.service;

/** [S1-T47] Đã đăng nhập nhưng vai trò không được phép thực hiện chức năng (AC-US05). */
public class AccessDeniedException extends RuntimeException {

    public AccessDeniedException() {
        super("Bạn không có quyền thực hiện chức năng này.");
    }
}
