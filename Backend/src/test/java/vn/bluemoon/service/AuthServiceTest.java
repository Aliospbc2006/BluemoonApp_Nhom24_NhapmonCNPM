package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.dao.AccountDao;
import vn.bluemoon.model.Role;

/** [S1-T11] Test case AC-US01. [S1-T14] Test case AC-US02. [S1-T13] Kiểm tra mật khẩu không đọc được và không lộ thông tin. */
class AuthServiceTest {

    // >>> [S1-T11] bắt đầu: test case AC-US01: đăng nhập, thông báo lỗi chung, chặn khi chưa đăng nhập
    // ---------- US-01: Đăng nhập ----------

    @Test
    @DisplayName("AC-US01-01: đăng nhập đúng mở phiên với vai trò của tài khoản")
    void ac_us01_01_login_success_opens_session_with_role() {
        TestApp app = TestApp.create();
        Session session = app.loginAdmin();
        assertEquals("admin", session.username());
        assertEquals(Role.ADMIN, session.role());
        assertTrue(app.ctx.session.current().isPresent());
        assertTrue(session.can(Permission.ACCOUNT_MANAGE));
    }

    @Test
    @DisplayName("AC-US01-02: sai tên, sai mật khẩu, để trống đều cùng MỘT thông báo chung và không tạo phiên")
    void ac_us01_02_every_failure_gives_same_generic_message_and_no_session() {
        TestApp app = TestApp.create();
        List<String[]> attempts = List.of(
                new String[] {"admin", "sai-mat-khau"},
                new String[] {"khong-ton-tai", TestApp.ADMIN_PASSWORD},
                new String[] {"", ""},
                new String[] {"admin", ""},
                new String[] {null, null});
        for (String[] attempt : attempts) {
            LoginFailedException e = assertThrows(LoginFailedException.class,
                    () -> app.ctx.auth.login(attempt[0], attempt[1]));
            assertEquals(LoginFailedException.GENERIC_MESSAGE, e.getMessage());
            assertFalse(e.isLocked());
            assertTrue(app.ctx.session.current().isEmpty());
        }
    }

    @Test
    @DisplayName("AC-US01-02: thông báo lỗi không chứa tên đăng nhập hay chi tiết nội bộ")
    void ac_us01_02_message_leaks_nothing() {
        TestApp app = TestApp.create();
        LoginFailedException e = assertThrows(LoginFailedException.class,
                () -> app.ctx.auth.login("admin", "sai-mat-khau"));
        assertFalse(e.getMessage().contains("admin"));
        assertFalse(e.getMessage().toLowerCase().contains("sql"));
    }

    @Test
    @DisplayName("AC-US01-03: chưa đăng nhập thì mọi chức năng quản lý bị chặn ở tầng service")
    void ac_us01_03_management_functions_blocked_before_login() {
        TestApp app = TestApp.create();
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.households.search(""));
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.households.create(TestApp.householdForm("A-1")));
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.households.getDetail(1));
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.residents.listAll(""));
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.accounts.list());
        assertThrows(AuthenticationRequiredException.class,
                () -> app.ctx.auth.changePassword("a", "b", "b"));
    }

    @Test
    @DisplayName("AC-US01-03: sau khi đăng xuất, quay lại trạng thái bị chặn")
    void ac_us01_03_logout_blocks_again() {
        TestApp app = TestApp.create();
        app.loginAdmin();
        app.ctx.households.search("");
        app.ctx.auth.logout();
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.households.search(""));
    }

    @Test
    @DisplayName("T10: tên đăng nhập không phân biệt hoa thường và bỏ khoảng trắng hai đầu")
    void username_is_case_insensitive_and_trimmed() {
        TestApp app = TestApp.create();
        assertEquals("admin", app.ctx.auth.login("  ADMIN ", TestApp.ADMIN_PASSWORD).username());
    }
    // <<< [S1-T11] kết thúc



}
