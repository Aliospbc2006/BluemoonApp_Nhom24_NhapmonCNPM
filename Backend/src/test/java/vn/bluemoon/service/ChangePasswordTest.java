package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;

/** [S1-T17] Test case US-03 đổi mật khẩu (logic ở [S1-T16]). */
class ChangePasswordTest {

    // >>> [S1-T17] bắt đầu: test US-03 đổi mật khẩu (kiểm tra logic của T16)
    private static ValidationException failure(TestApp app, String current, String next, String confirm) {
        return assertThrows(ValidationException.class, () -> app.ctx.auth.changePassword(current, next, confirm));
    }

    @Test
    @DisplayName("AC-US03-01: đổi thành công, mật khẩu cũ hết hiệu lực, mật khẩu mới đăng nhập được")
    void ac_us03_01_change_succeeds() {
        TestApp app = TestApp.create();
        app.loginAdmin();
        app.ctx.auth.changePassword(TestApp.ADMIN_PASSWORD, "MatKhauMoi#99", "MatKhauMoi#99");
        app.ctx.auth.logout();
        assertThrows(LoginFailedException.class, () -> app.ctx.auth.login("admin", TestApp.ADMIN_PASSWORD));
        assertEquals("admin", app.ctx.auth.login("admin", "MatKhauMoi#99").username());
    }

    @Test
    @DisplayName("AC-US03-02: mật khẩu hiện tại sai bị từ chối và mật khẩu không đổi")
    void ac_us03_02_wrong_current_password_rejected() {
        TestApp app = TestApp.create();
        app.loginAdmin();
        ValidationException e = failure(app, "sai-mat-khau", "MatKhauMoi#99", "MatKhauMoi#99");
        assertTrue(e.fieldErrors().containsKey("currentPassword"));
        app.ctx.auth.logout();
        assertEquals("admin", app.ctx.auth.login("admin", TestApp.ADMIN_PASSWORD).username());
    }

    @Test
    @DisplayName("AC-US03-03: xác nhận không khớp bị từ chối với thông báo rõ ràng")
    void ac_us03_03_confirmation_mismatch_rejected() {
        TestApp app = TestApp.create();
        app.loginAdmin();
        ValidationException e = failure(app, TestApp.ADMIN_PASSWORD, "MatKhauMoi#99", "MatKhauMoi#00");
        assertEquals("Mật khẩu xác nhận không khớp.", e.fieldErrors().get("confirmPassword"));
    }

    @Test
    @DisplayName("AC-US03-03: mật khẩu mới ngắn hơn quy định, rỗng, chỉ khoảng trắng đều bị từ chối")
    void ac_us03_03_rule_violations_rejected() {
        TestApp app = TestApp.create();
        app.loginAdmin();
        assertTrue(failure(app, TestApp.ADMIN_PASSWORD, "ngan", "ngan").fieldErrors().containsKey("newPassword"));
        assertTrue(failure(app, TestApp.ADMIN_PASSWORD, "", "").fieldErrors().containsKey("newPassword"));
        assertTrue(failure(app, TestApp.ADMIN_PASSWORD, "         ", "         ").fieldErrors().containsKey("newPassword"));
        assertTrue(failure(app, TestApp.ADMIN_PASSWORD, "a".repeat(129), "a".repeat(129)).fieldErrors().containsKey("newPassword"));
    }

    @Test
    @DisplayName("T16: độ dài tối thiểu lấy từ cấu hình")
    void minimum_length_comes_from_config() {
        String adminPassword = "AdminMatKhau#12";
        TestApp app = TestApp.create(Map.of("auth.min-password-length", "12", "admin.password", adminPassword));
        app.ctx.auth.login("admin", adminPassword);
        assertTrue(failure(app, adminPassword, "MatKhau#11", "MatKhau#11").fieldErrors()
                .get("newPassword").contains("12"));
        app.ctx.auth.changePassword(adminPassword, "MatKhau#Dai12", "MatKhau#Dai12");
    }

    @Test
    @DisplayName("T16: mật khẩu mới phải khác mật khẩu hiện tại")
    void new_password_must_differ_from_current() {
        TestApp app = TestApp.create();
        app.loginAdmin();
        assertTrue(failure(app, TestApp.ADMIN_PASSWORD, TestApp.ADMIN_PASSWORD, TestApp.ADMIN_PASSWORD)
                .fieldErrors().containsKey("newPassword"));
    }

    @Test
    @DisplayName("T16: nhiều lỗi cùng lúc được báo theo từng trường")
    void multiple_field_errors_reported_together() {
        TestApp app = TestApp.create();
        app.loginAdmin();
        ValidationException e = failure(app, "", "ngan", "khac");
        assertTrue(e.fieldErrors().keySet().containsAll(java.util.List.of("currentPassword", "newPassword", "confirmPassword")));
    }
    // <<< [S1-T17] kết thúc
}
