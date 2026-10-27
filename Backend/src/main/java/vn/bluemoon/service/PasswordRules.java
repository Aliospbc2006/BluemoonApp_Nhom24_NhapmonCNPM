package vn.bluemoon.service;

/** [S1-T16] Quy tắc mật khẩu mới (AC-US03): độ dài tối thiểu lấy từ cấu hình, tối đa 128, không chỉ gồm khoảng trắng. */
final class PasswordRules {

    static final int MAX_LENGTH = 128;

    private PasswordRules() {
    }

    static void check(String password, int minLength, String field, Errors errors) {
        if (password == null || password.isEmpty()) {
            errors.add(field, "Vui lòng nhập mật khẩu mới.");
        } else if (password.isBlank()) {
            errors.add(field, "Mật khẩu không được chỉ gồm khoảng trắng.");
        } else if (password.length() < minLength) {
            errors.add(field, "Mật khẩu phải có ít nhất " + minLength + " ký tự.");
        } else if (password.length() > MAX_LENGTH) {
            errors.add(field, "Mật khẩu không được dài quá " + MAX_LENGTH + " ký tự.");
        }
    }
}
