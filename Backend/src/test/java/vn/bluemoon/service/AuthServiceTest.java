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

    // >>> [S1-T13] bắt đầu: test AC-US02-01: mật khẩu chỉ lưu dạng băm có muối
    // ---------- US-02: Bảo vệ mật khẩu và khóa tài khoản ----------

    @Test
    @DisplayName("AC-US02-01: mật khẩu chỉ lưu dạng băm có muối, không có chuỗi mật khẩu đọc được trong DB")
    void ac_us02_01_passwords_stored_only_as_salted_hash() {
        TestApp app = TestApp.create();
        app.addAccount("nguoi.a", Role.TREASURER, "MatKhau#Chung");
        app.addAccount("nguoi.b", Role.TREASURER, "MatKhau#Chung");
        List<String> dump = app.db.read(c -> {
            java.util.ArrayList<String> rows = new java.util.ArrayList<>();
            try (var st = c.createStatement(); var rs = st.executeQuery("SELECT * FROM accounts")) {
                int columns = rs.getMetaData().getColumnCount();
                while (rs.next()) {
                    StringBuilder row = new StringBuilder();
                    for (int i = 1; i <= columns; i++) {
                        row.append(rs.getString(i)).append('|');
                    }
                    rows.add(row.toString());
                }
            }
            return rows;
        });
        assertEquals(3, dump.size());
        for (String row : dump) {
            assertFalse(row.contains("MatKhau#Chung"), "Cột nào đó chứa mật khẩu đọc được");
            assertFalse(row.contains(TestApp.ADMIN_PASSWORD), "Cột nào đó chứa mật khẩu quản trị đọc được");
        }
        List<String> hashes = app.db.read(c -> {
            java.util.ArrayList<String> list = new java.util.ArrayList<>();
            try (var st = c.createStatement();
                 var rs = st.executeQuery("SELECT password_hash FROM accounts WHERE username LIKE 'nguoi.%'")) {
                while (rs.next()) {
                    list.add(rs.getString(1));
                }
            }
            return list;
        });
        assertNotEquals(hashes.get(0), hashes.get(1), "Cùng mật khẩu nhưng muối khác nên băm phải khác");
    }
    // <<< [S1-T13] kết thúc

    // >>> [S1-T14] bắt đầu: test case AC-US02: khóa sau 5 lần sai, hết khóa, đặt lại bộ đếm
    @Test
    @DisplayName("AC-US02-02: sai liên tiếp N=5 lần thì khóa; đúng mật khẩu vẫn bị từ chối khi đang khóa")
    void ac_us02_02_locks_after_n_failures_even_with_correct_password() {
        TestApp app = TestApp.create();
        for (int i = 1; i <= 4; i++) {
            LoginFailedException e = assertThrows(LoginFailedException.class, () -> app.ctx.auth.login("admin", "sai"));
            assertFalse(e.isLocked(), "Lần sai thứ " + i + " chưa được khóa");
        }
        assertTrue(assertThrows(LoginFailedException.class, () -> app.ctx.auth.login("admin", "sai")).isLocked());
        LoginFailedException e = assertThrows(LoginFailedException.class,
                () -> app.ctx.auth.login("admin", TestApp.ADMIN_PASSWORD));
        assertTrue(e.isLocked());
        assertTrue(app.ctx.session.current().isEmpty());
    }

    @Test
    @DisplayName("AC-US02-02: hết thời gian khóa thì đăng nhập lại được; thời gian khóa lấy từ cấu hình")
    void ac_us02_02_lock_expires_after_configured_duration() {
        TestApp app = TestApp.create(Map.of("auth.max-failed-attempts", "3", "auth.lock-minutes", "10"));
        for (int i = 0; i < 3; i++) {
            assertThrows(LoginFailedException.class, () -> app.ctx.auth.login("admin", "sai"));
        }
        assertThrows(LoginFailedException.class, () -> app.ctx.auth.login("admin", TestApp.ADMIN_PASSWORD));
        app.clock.advance(Duration.ofMinutes(9));
        assertTrue(assertThrows(LoginFailedException.class,
                () -> app.ctx.auth.login("admin", TestApp.ADMIN_PASSWORD)).isLocked());
        app.clock.advance(Duration.ofMinutes(2));
        assertEquals("admin", app.ctx.auth.login("admin", TestApp.ADMIN_PASSWORD).username());
    }

    @Test
    @DisplayName("AC-US02-02: sau khi hết khóa, bộ đếm bắt đầu lại từ 0 (không bị khóa lại ngay ở lần sai đầu)")
    void ac_us02_02_counter_restarts_after_lock_expiry() {
        TestApp app = TestApp.create(Map.of("auth.max-failed-attempts", "2", "auth.lock-minutes", "5"));
        assertThrows(LoginFailedException.class, () -> app.ctx.auth.login("admin", "sai"));
        assertThrows(LoginFailedException.class, () -> app.ctx.auth.login("admin", "sai"));
        app.clock.advance(Duration.ofMinutes(6));
        assertFalse(assertThrows(LoginFailedException.class, () -> app.ctx.auth.login("admin", "sai")).isLocked());
    }

    @Test
    @DisplayName("AC-US02-03: đăng nhập đúng thì đặt lại bộ đếm sai liên tiếp")
    void ac_us02_03_success_resets_failure_counter() {
        TestApp app = TestApp.create();
        for (int i = 0; i < 4; i++) {
            assertThrows(LoginFailedException.class, () -> app.ctx.auth.login("admin", "sai"));
        }
        app.ctx.auth.login("admin", TestApp.ADMIN_PASSWORD);
        app.ctx.auth.logout();
        int stored = app.db.read(c -> new AccountDao().findByUsername(c, "admin").orElseThrow().failedAttempts());
        assertEquals(0, stored);
        for (int i = 0; i < 4; i++) {
            assertFalse(assertThrows(LoginFailedException.class, () -> app.ctx.auth.login("admin", "sai")).isLocked());
        }
    }

    @Test
    @DisplayName("AC-US02-02: khóa một tài khoản không ảnh hưởng tài khoản khác")
    void ac_us02_02_lock_is_per_account() {
        TestApp app = TestApp.create();
        app.addAccount("thu.quy", Role.TREASURER, "MatKhau#Thuquy1");
        for (int i = 0; i < 5; i++) {
            assertThrows(LoginFailedException.class, () -> app.ctx.auth.login("admin", "sai"));
        }
        assertEquals("thu.quy", app.ctx.auth.login("thu.quy", "MatKhau#Thuquy1").username());
    }
    // <<< [S1-T14] kết thúc

    // >>> [S1-T13] bắt đầu: test tên không tồn tại không lộ thông tin
    @Test
    @DisplayName("T13: đăng nhập sai với tên không tồn tại không bị khóa và không khác biệt về thông báo")
    void t13_unknown_usernames_never_reveal_existence() {
        TestApp app = TestApp.create();
        for (int i = 0; i < 8; i++) {
            LoginFailedException e = assertThrows(LoginFailedException.class,
                    () -> app.ctx.auth.login("khong-ton-tai", "sai"));
            assertEquals(LoginFailedException.GENERIC_MESSAGE, e.getMessage());
        }
    }
    // <<< [S1-T13] kết thúc
}
