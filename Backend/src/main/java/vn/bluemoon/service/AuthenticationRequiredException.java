package vn.bluemoon.service;

/** [S1-T10] AC-US01-03: truy cập chức năng quản lý khi chưa đăng nhập. */
public class AuthenticationRequiredException extends RuntimeException {

    public AuthenticationRequiredException() {
        super("Vui lòng đăng nhập để tiếp tục.");
    }
}
