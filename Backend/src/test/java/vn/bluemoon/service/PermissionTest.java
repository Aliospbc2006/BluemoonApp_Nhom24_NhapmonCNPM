package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.model.Household;
import vn.bluemoon.model.MovementType;
import vn.bluemoon.model.PeriodType;
import vn.bluemoon.model.Resident;
import vn.bluemoon.model.Role;

/** [S1-T49] Test mọi ô bị cấm trong ma trận vai trò - chức năng (AC-US05); logic ở [S1-T46][S1-T47], ma trận ở [S1-T45]. */
class PermissionTest {



    // >>> [S1-T46][S1-T49] bắt đầu: đổi vai trò có hiệu lực ở lần đăng nhập sau, quản trị cuối cùng, tạo tài khoản
    @Test
    @DisplayName("AC-US05: vai trò gán mới có hiệu lực ở lần đăng nhập sau")
    void ac_us05_role_change_takes_effect_on_next_login() {
        TestApp app = TestApp.create();
        app.addAccount("nhan.vien", Role.TREASURER, "MatKhau#Nhanvien1");

        app.loginAdmin();
        long id = app.ctx.accounts.list().stream().filter(a -> a.username().equals("nhan.vien")).findFirst().orElseThrow().id();
        app.ctx.accounts.assignRole(id, Role.ADMIN);
        app.ctx.auth.logout();

        Session session = app.ctx.auth.login("nhan.vien", "MatKhau#Nhanvien1");
        assertEquals(Role.ADMIN, session.role());
        assertTrue(session.can(Permission.HOUSEHOLD_EDIT));
    }

    @Test
    @DisplayName("AC-US05: phiên đang mở giữ nguyên vai trò cho đến khi đăng nhập lại")
    void ac_us05_open_session_keeps_old_role() {
        TestApp app = TestApp.create();
        app.addAccount("nhan.vien", Role.ADMIN, "MatKhau#Nhanvien1");
        Session session = app.ctx.auth.login("nhan.vien", "MatKhau#Nhanvien1");
        long ownId = app.ctx.accounts.list().stream().filter(a -> a.username().equals("nhan.vien")).findFirst().orElseThrow().id();
        // còn một quản trị khác (admin) nên được phép hạ vai trò của chính mình; phiên đang mở KHÔNG đổi ngay
        app.ctx.accounts.assignRole(ownId, Role.TREASURER);
        assertEquals(Role.ADMIN, session.role());
        assertEquals(Role.ADMIN, app.ctx.session.requireLogin().role());
        assertEquals(2, app.ctx.accounts.list().size()); // vẫn dùng được chức năng quản trị trong phiên cũ
        app.ctx.auth.logout();
        assertEquals(Role.TREASURER, app.ctx.auth.login("nhan.vien", "MatKhau#Nhanvien1").role());
    }

    @Test
    @DisplayName("T46: không cho hạ vai trò của Quản trị hệ thống cuối cùng")
    void last_admin_cannot_be_demoted() {
        TestApp app = TestApp.create();
        app.loginAdmin();
        long adminId = app.ctx.accounts.list().get(0).id();
        ValidationException e = assertThrows(ValidationException.class,
                () -> app.ctx.accounts.assignRole(adminId, Role.TREASURER));
        assertTrue(e.fieldErrors().containsKey("role"));
    }

    @Test
    @DisplayName("T46: tạo tài khoản kiểm tra tên, họ tên, vai trò, mật khẩu và chặn trùng")
    void account_creation_validates_input() {
        TestApp app = TestApp.create();
        app.loginAdmin();
        ValidationException e = assertThrows(ValidationException.class,
                () -> app.ctx.accounts.create("Ab", "", null, "ngan"));
        assertTrue(e.fieldErrors().keySet().containsAll(List.of("username", "fullName", "role", "password")));
        app.ctx.accounts.create("nhan.vien", "Nhân Viên", Role.TREASURER, "MatKhau#Nhanvien1");
        ValidationException dup = assertThrows(ValidationException.class,
                () -> app.ctx.accounts.create("NHAN.VIEN", "Nhân Viên Khác", Role.TREASURER, "MatKhau#Nhanvien2"));
        assertTrue(dup.fieldErrors().get("username").contains("đã tồn tại"));
    }
    // <<< [S1-T46][S1-T49] kết thúc
}
