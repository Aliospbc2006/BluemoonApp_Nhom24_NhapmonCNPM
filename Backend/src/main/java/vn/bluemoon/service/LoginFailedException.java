package vn.bluemoon.service;

/**
 * [S1-T10] Đăng nhập thất bại. AC-US01-02: chỉ MỘT thông báo chung cho mọi nguyên nhân sai (sai tên, sai mật khẩu,
 * để trống) để không lộ tài khoản nào tồn tại. [S1-T12] Riêng trạng thái bị khóa có thông báo riêng (đề xuất, PO xác nhận).
 */
public class LoginFailedException extends RuntimeException {

    // >>> [S1-T10] bắt đầu: thông báo lỗi đăng nhập chung duy nhất
    public static final String GENERIC_MESSAGE = "Tên đăng nhập hoặc mật khẩu không đúng.";
    // <<< [S1-T10] kết thúc
    // >>> [S1-T12] bắt đầu: thông báo riêng khi tài khoản bị khóa (đề xuất, chờ PO)
    public static final String LOCKED_MESSAGE =
            "Đăng nhập tạm thời bị khóa do nhập sai nhiều lần. Vui lòng thử lại sau.";
            // <<< [S1-T12] kết thúc

    // >>> [S1-T10][S1-T12] bắt đầu: cờ trạng thái khóa và hàm tạo
    private final boolean locked;

    private LoginFailedException(String message, boolean locked) {
        super(message);
        this.locked = locked;
    }
    // <<< [S1-T10][S1-T12] kết thúc

    // >>> [S1-T10] bắt đầu: badCredentials: lỗi chung
    static LoginFailedException badCredentials() {
        return new LoginFailedException(GENERIC_MESSAGE, false);
    }
    // <<< [S1-T10] kết thúc

    // >>> [S1-T12] bắt đầu: locked() và isLocked(): trạng thái bị khóa
    static LoginFailedException locked() {
        return new LoginFailedException(LOCKED_MESSAGE, true);
    }

    public boolean isLocked() {
        return locked;
    }
    // <<< [S1-T12] kết thúc
}
