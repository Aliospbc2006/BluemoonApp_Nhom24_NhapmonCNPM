package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.dao.AccountDao;
import vn.bluemoon.dao.AccountStatusDao;
import vn.bluemoon.model.AccountDetail;
import vn.bluemoon.model.AccountStatus;
import vn.bluemoon.model.AccountSummary;
import vn.bluemoon.model.Role;

// >>> [S2-T40] bắt đầu: test AC-US41-01..04 quản lý tài khoản (tạo, trùng tên, vô hiệu hóa thay vì xóa, đặt lại mật khẩu) và quyền chỉ Quản trị
/**
 * [S2-T40] Test AC-US41-01..04. Sprint 1 đã có phần tạo tài khoản (AccountService.create, T46) nên các test AC-US41-01/02 chứng minh phần đó đủ AC;
 * phần vô hiệu hóa (AC-US41-03) và đặt lại mật khẩu (AC-US41-04) là mã mới của Sprint 2 (S2-T38, S2-T39). Khác các khối trước, ở đây TEST ĐƯỢC
 * quyền bị từ chối (AccessDeniedException) vì Thủ quỹ không có ACCOUNT_MANAGE.
 */
class AccountManageTest {

    private static final String NEW_PASSWORD = "MatKhau#Moi123";

    private TestApp app;

    @BeforeEach
    void setUp() {
        app = TestApp.create();
        app.loginAdmin();
    }

    private AccountSummary create(String username, Role role, String password) {
        return app.ctx.accounts.create(username, "Người dùng " + username, role, password);
    }

    private long idOf(String username) {
        return app.ctx.accounts.list().stream().filter(a -> a.username().equals(username)).findFirst().orElseThrow().id();
    }

    private AccountDetail detailOf(String username) {
        return app.ctx.accounts.listDetailed().stream().filter(a -> a.username().equals(username)).findFirst().orElseThrow();
    }

    private void assertLoginRejected(String username, String password) {
        app.ctx.auth.logout();
        LoginFailedException e = assertThrows(LoginFailedException.class, () -> app.ctx.auth.login(username, password));
        assertEquals(LoginFailedException.GENERIC_MESSAGE, e.getMessage());
        assertFalse(e.isLocked());
        assertTrue(app.ctx.session.current().isEmpty(), "Không được mở phiên");
    }

    private void assertLoginWorks(String username, String password) {
        app.ctx.auth.logout();
        assertEquals(username, app.ctx.auth.login(username, password).username());
        app.ctx.auth.logout();
        app.loginAdmin();
    }

    // ---------- AC-US41-01: tạo tài khoản ----------

    @Test
    @DisplayName("AC-US41-01: tạo tài khoản với tên không trùng, tên hiển thị, mật khẩu đạt quy tắc và vai trò thì đăng nhập được bằng mật khẩu ban đầu")
    void ac_US41_01_created_account_can_login_with_initial_password() {
        AccountSummary created = create("thu.quy2", Role.TREASURER, "MatKhau#Ban dau1");
        assertEquals(Role.TREASURER, created.role());
        assertEquals(AccountStatus.ACTIVE, detailOf("thu.quy2").status());
        app.ctx.auth.logout();
        Session session = app.ctx.auth.login("thu.quy2", "MatKhau#Ban dau1");
        assertEquals(Role.TREASURER, session.role());
        assertEquals("Người dùng thu.quy2", session.fullName());
    }

    @Test
    @DisplayName("AC-US41-01: dữ liệu không hợp lệ (mật khẩu yếu, thiếu vai trò, thiếu tên hiển thị, tên đăng nhập sai quy tắc) thì không tạo tài khoản")
    void ac_US41_01_invalid_input_creates_nothing() {
        long before = app.countRows("accounts");
        ValidationException weak = assertThrows(ValidationException.class,
                () -> app.ctx.accounts.create("nguoi.moi", "Người mới", Role.TREASURER, "ngan"));
        assertTrue(weak.fieldErrors().containsKey("password"));
        assertTrue(assertThrows(ValidationException.class,
                () -> app.ctx.accounts.create("nguoi.moi", "Người mới", null, "MatKhau#Hople1")).fieldErrors().containsKey("role"));
        assertTrue(assertThrows(ValidationException.class,
                () -> app.ctx.accounts.create("nguoi.moi", "  ", Role.TREASURER, "MatKhau#Hople1")).fieldErrors().containsKey("fullName"));
        assertTrue(assertThrows(ValidationException.class,
                () -> app.ctx.accounts.create("Người Mới!", "Người mới", Role.TREASURER, "MatKhau#Hople1")).fieldErrors().containsKey("username"));
        assertEquals(before, app.countRows("accounts"));
    }

    @Test
    @DisplayName("AC-US41-01 (T37): danh sách tài khoản có tên đăng nhập, họ tên, vai trò và trạng thái; tài khoản mới là Đang hoạt động")
    void ac_US41_01_list_shows_status_for_every_account() {
        create("thu.quy2", Role.TREASURER, "MatKhau#Ban dau1");
        List<AccountDetail> list = app.ctx.accounts.listDetailed();
        assertEquals(List.of("admin", "thu.quy2"), list.stream().map(AccountDetail::username).toList());
        assertTrue(list.stream().allMatch(a -> a.status() == AccountStatus.ACTIVE));
        assertEquals(Role.ADMIN, list.get(0).role());
        assertEquals(2, app.ctx.accounts.list().size(), "list() của Sprint 1 vẫn trả về cùng các tài khoản");
    }

    // ---------- AC-US41-02: trùng tên đăng nhập ----------

    @Test
    @DisplayName("AC-US41-02: tên đăng nhập đã tồn tại (kể cả khác hoa thường) thì không tạo tài khoản và thông báo chỉ ra tên bị trùng")
    void ac_US41_02_duplicate_username_is_rejected_with_message() {
        create("thu.quy2", Role.TREASURER, "MatKhau#Ban dau1");
        long before = app.countRows("accounts");
        for (String duplicate : List.of("thu.quy2", "THU.QUY2", " Thu.Quy2 ", "admin")) {
            ValidationException e = assertThrows(ValidationException.class,
                    () -> app.ctx.accounts.create(duplicate, "Người khác", Role.ADMIN, "MatKhau#Khac123"));
            String message = e.fieldErrors().get("username");
            assertTrue(message != null && message.contains(duplicate.trim().toLowerCase()) && message.contains("đã tồn tại"), message);
        }
        assertEquals(before, app.countRows("accounts"));
        assertEquals(Role.TREASURER, detailOf("thu.quy2").role(), "Tài khoản cũ không bị ghi đè");
    }

    @Test
    @DisplayName("AC-US41-02: tên của tài khoản đã bị vô hiệu hóa vẫn là tên đã tồn tại, không tạo trùng")
    void ac_US41_02_disabled_account_still_reserves_username() {
        create("thu.quy2", Role.TREASURER, "MatKhau#Ban dau1");
        app.ctx.accounts.deactivate(idOf("thu.quy2"));
        long before = app.countRows("accounts");
        ValidationException e = assertThrows(ValidationException.class,
                () -> app.ctx.accounts.create("thu.quy2", "Người khác", Role.TREASURER, "MatKhau#Khac123"));
        assertTrue(e.fieldErrors().get("username").contains("thu.quy2"));
        assertEquals(before, app.countRows("accounts"));
    }

    // ---------- AC-US41-03: vô hiệu hóa thay vì xóa ----------

    @Test
    @DisplayName("AC-US41-03: tài khoản bị vô hiệu hóa không đăng nhập được (đúng mật khẩu vẫn bị từ chối, cùng thông báo chung, không mở phiên)")
    void ac_US41_03_disabled_account_cannot_login() {
        create("thu.quy2", Role.TREASURER, "MatKhau#Ban dau1");
        app.ctx.accounts.deactivate(idOf("thu.quy2"));
        assertEquals(AccountStatus.DISABLED, detailOf("thu.quy2").status());
        assertLoginRejected("thu.quy2", "MatKhau#Ban dau1");
        assertLoginRejected("thu.quy2", "sai-mat-khau");
        assertTrue(app.ctx.session.current().isEmpty());
    }

    @Test
    @DisplayName("AC-US41-03: vô hiệu hóa không xóa dòng nào; tài khoản và lịch sử (người ghi thanh toán, biên lai) được giữ lại")
    void ac_US41_03_account_and_history_are_kept() {
        TestApp demo = PaymentTestData.demoWithManagementReceivables();
        long household = PaymentTestData.household(demo, "A-101");
        long feeId = PaymentTestData.management(demo).id();
        long paymentId = demo.ctx.payments.record(PaymentTestData.form(household, feeId, "100.000")).payment().id();
        demo.loginAdmin();
        long accountsBefore = demo.countRows("accounts");
        long paymentsBefore = demo.countRows("payments");

        demo.ctx.accounts.deactivate(demo.ctx.accounts.list().stream()
                .filter(a -> a.username().equals(PaymentTestData.TREASURER)).findFirst().orElseThrow().id());

        assertEquals(accountsBefore, demo.countRows("accounts"), "Không xóa cứng tài khoản");
        assertEquals(paymentsBefore, demo.countRows("payments"));
        assertEquals(PaymentTestData.TREASURER, demo.ctx.payments.get(paymentId).recordedBy());
        assertTrue(demo.ctx.payments.receipt(paymentId).text().contains(PaymentTestData.TREASURER));
        assertEquals(1, demo.countRows("account_status"));
        // Mật khẩu băm và vai trò vẫn còn nguyên: kích hoạt lại thì dùng được ngay với mật khẩu cũ (xem test kích hoạt lại).
    }

    @Test
    @DisplayName("AC-US41-03: không có thao tác xóa tài khoản nào ở tầng service và DAO")
    void ac_US41_03_no_delete_operation_exists() {
        for (Class<?> type : List.of(AccountService.class, AccountDao.class, AccountStatusDao.class)) {
            for (Method method : type.getDeclaredMethods()) {
                String name = method.getName().toLowerCase();
                assertFalse(name.contains("delete") || name.contains("remove") || name.contains("drop"),
                        type.getSimpleName() + "." + method.getName() + " trông như thao tác xóa");
            }
        }
    }

    @Test
    @DisplayName("AC-US41-03: kích hoạt lại thì đăng nhập được lại bằng mật khẩu cũ; vô hiệu hóa / kích hoạt hai lần bị từ chối")
    void ac_US41_03_reactivate_restores_login() {
        create("thu.quy2", Role.TREASURER, "MatKhau#Ban dau1");
        long id = idOf("thu.quy2");
        app.ctx.accounts.deactivate(id);
        ValidationException twice = assertThrows(ValidationException.class, () -> app.ctx.accounts.deactivate(id));
        assertTrue(twice.fieldErrors().containsKey("account"));
        app.ctx.accounts.reactivate(id);
        assertEquals(AccountStatus.ACTIVE, detailOf("thu.quy2").status());
        assertTrue(assertThrows(ValidationException.class, () -> app.ctx.accounts.reactivate(id)).fieldErrors().containsKey("account"));
        assertLoginWorks("thu.quy2", "MatKhau#Ban dau1");
    }

    @Test
    @DisplayName("AC-US41-03: không vô hiệu hóa Quản trị hệ thống đang hoạt động cuối cùng (kể cả tự vô hiệu hóa); tài khoản không tồn tại báo không tìm thấy")
    void ac_US41_03_last_active_admin_cannot_be_disabled() {
        long adminId = idOf("admin");
        ValidationException self = assertThrows(ValidationException.class, () -> app.ctx.accounts.deactivate(adminId));
        assertTrue(self.fieldErrors().get("account").contains("cuối cùng"));
        assertEquals(AccountStatus.ACTIVE, detailOf("admin").status());

        create("quan.tri2", Role.ADMIN, "MatKhau#Quantri2");
        app.ctx.accounts.deactivate(idOf("quan.tri2"));
        assertThrows(ValidationException.class, () -> app.ctx.accounts.deactivate(adminId), "quan.tri2 đã bị vô hiệu hóa nên admin là người cuối cùng");
        assertThrows(NotFoundException.class, () -> app.ctx.accounts.deactivate(987654));
        assertThrows(NotFoundException.class, () -> app.ctx.accounts.reactivate(987654));
        assertLoginWorks("admin", TestApp.ADMIN_PASSWORD);
    }

    @Test
    @DisplayName("AC-US41-03: có hai quản trị đang hoạt động thì vô hiệu hóa được một người; quản trị bị vô hiệu hóa không được tính vào 'còn ít nhất một quản trị'")
    void ac_US41_03_disabled_admin_does_not_count_as_remaining_admin() {
        create("quan.tri2", Role.ADMIN, "MatKhau#Quantri2");
        app.ctx.accounts.deactivate(idOf("quan.tri2"));
        // Lỗi cũ của Sprint 1: assignRole đếm cả quản trị đã bị vô hiệu hóa nên cho phép hạ vai trò admin duy nhất còn hoạt động.
        ValidationException e = assertThrows(ValidationException.class, () -> app.ctx.accounts.assignRole(idOf("admin"), Role.TREASURER));
        assertTrue(e.fieldErrors().containsKey("role"));
        assertEquals(Role.ADMIN, detailOf("admin").role());
        // Hạ vai trò của chính tài khoản quản trị đã vô hiệu hóa thì không ảnh hưởng, vì admin vẫn còn.
        app.ctx.accounts.assignRole(idOf("quan.tri2"), Role.TREASURER);
        assertEquals(Role.TREASURER, detailOf("quan.tri2").role());
    }

    @Test
    @DisplayName("AC-US41-03: hạ vai trò quản trị khi còn quản trị khác đang hoạt động vẫn được (hành vi Sprint 1 giữ nguyên)")
    void ac_US41_03_demoting_admin_still_works_when_another_active_admin_exists() {
        create("quan.tri2", Role.ADMIN, "MatKhau#Quantri2");
        app.ctx.accounts.assignRole(idOf("quan.tri2"), Role.TREASURER);
        assertEquals(Role.TREASURER, detailOf("quan.tri2").role());
        assertTrue(assertThrows(ValidationException.class, () -> app.ctx.accounts.assignRole(idOf("admin"), Role.TREASURER))
                .fieldErrors().containsKey("role"));
    }

    // ---------- AC-US41-04: đặt lại mật khẩu ----------

    @Test
    @DisplayName("AC-US41-04: quản trị đặt mật khẩu tạm thời mới thì đăng nhập được bằng mật khẩu đó và mật khẩu cũ hết dùng được")
    void ac_US41_04_reset_password_new_works_old_does_not() {
        create("thu.quy2", Role.TREASURER, "MatKhau#Ban dau1");
        app.ctx.accounts.resetPassword(idOf("thu.quy2"), NEW_PASSWORD, NEW_PASSWORD);
        assertLoginRejected("thu.quy2", "MatKhau#Ban dau1");
        app.loginAdmin();
        assertLoginWorks("thu.quy2", NEW_PASSWORD);
    }

    @Test
    @DisplayName("AC-US41-04: đặt lại mật khẩu gỡ trạng thái khóa do đăng nhập sai (đăng nhập được ngay, không cần chờ hết giờ khóa)")
    void ac_US41_04_reset_clears_lock_from_failed_attempts() {
        create("thu.quy2", Role.TREASURER, "MatKhau#Ban dau1");
        app.ctx.auth.logout();
        for (int i = 0; i < 5; i++) {
            assertThrows(LoginFailedException.class, () -> app.ctx.auth.login("thu.quy2", "sai"));
        }
        assertTrue(assertThrows(LoginFailedException.class, () -> app.ctx.auth.login("thu.quy2", "MatKhau#Ban dau1")).isLocked());
        app.loginAdmin();
        app.ctx.accounts.resetPassword(idOf("thu.quy2"), NEW_PASSWORD, NEW_PASSWORD);
        int failed = app.db.read(c -> new AccountDao().findByUsername(c, "thu.quy2").orElseThrow().failedAttempts());
        assertEquals(0, failed);
        assertLoginWorks("thu.quy2", NEW_PASSWORD);
    }

    @Test
    @DisplayName("AC-US41-04: mật khẩu mới yếu hoặc không khớp xác nhận bị từ chối theo từng trường và mật khẩu cũ vẫn dùng được")
    void ac_US41_04_weak_or_mismatched_password_is_rejected() {
        create("thu.quy2", Role.TREASURER, "MatKhau#Ban dau1");
        long id = idOf("thu.quy2");
        assertTrue(assertThrows(ValidationException.class, () -> app.ctx.accounts.resetPassword(id, "ngan", "ngan"))
                .fieldErrors().containsKey("password"));
        assertTrue(assertThrows(ValidationException.class, () -> app.ctx.accounts.resetPassword(id, "        ", "        "))
                .fieldErrors().containsKey("password"));
        assertTrue(assertThrows(ValidationException.class, () -> app.ctx.accounts.resetPassword(id, null, null))
                .fieldErrors().containsKey("password"));
        assertTrue(assertThrows(ValidationException.class, () -> app.ctx.accounts.resetPassword(id, NEW_PASSWORD, "khac-xac-nhan"))
                .fieldErrors().containsKey("confirmPassword"));
        assertLoginWorks("thu.quy2", "MatKhau#Ban dau1");
    }

    @Test
    @DisplayName("AC-US41-04: đặt lại mật khẩu không đổi trạng thái (tài khoản đã vô hiệu hóa vẫn bị vô hiệu hóa); mật khẩu không nằm ở dạng đọc được trong DB; tài khoản không có thì báo không tìm thấy")
    void ac_US41_04_reset_keeps_state_and_stores_only_hash() {
        create("thu.quy2", Role.TREASURER, "MatKhau#Ban dau1");
        long id = idOf("thu.quy2");
        String hashBefore = app.db.read(c -> new AccountDao().findById(c, id).orElseThrow().password().hash());
        app.ctx.accounts.deactivate(id);
        app.ctx.accounts.resetPassword(id, NEW_PASSWORD, NEW_PASSWORD);
        assertEquals(AccountStatus.DISABLED, detailOf("thu.quy2").status());
        assertLoginRejected("thu.quy2", NEW_PASSWORD);
        app.loginAdmin();
        String hashAfter = app.db.read(c -> new AccountDao().findById(c, id).orElseThrow().password().hash());
        assertNotEquals(hashBefore, hashAfter);
        assertFalse(hashAfter.contains(NEW_PASSWORD));
        assertThrows(NotFoundException.class, () -> app.ctx.accounts.resetPassword(987654, NEW_PASSWORD, NEW_PASSWORD));
        app.ctx.accounts.reactivate(id);
        assertLoginWorks("thu.quy2", NEW_PASSWORD);
    }

    @Test
    @DisplayName("AC-US41-04: hàm đặt lại mật khẩu không trả về dữ liệu nào (không lộ mật khẩu cũ, bản băm hay mật khẩu mới)")
    void ac_US41_04_reset_returns_nothing() throws NoSuchMethodException {
        Method method = AccountService.class.getMethod("resetPassword", long.class, String.class, String.class);
        assertEquals(void.class, method.getReturnType());
        assertTrue(Arrays.stream(AccountDetail.class.getRecordComponents()).noneMatch(c -> c.getName().toLowerCase().contains("password")),
                "Danh sách tài khoản không chứa trường mật khẩu");
    }

    // ---------- Quyền: chỉ Quản trị ----------

    @Test
    @DisplayName("AC-US41 (quyền): Thủ quỹ bị từ chối mọi thao tác quản lý tài khoản mới và không có thay đổi nào xảy ra")
    void ac_US41_only_admin_can_manage_accounts() {
        create("thu.quy2", Role.TREASURER, "MatKhau#Ban dau1");
        create("nan.nhan", Role.TREASURER, "MatKhau#Nan nhan1");
        long victim = idOf("nan.nhan");
        long statusRowsBefore = app.countRows("account_status");
        app.ctx.auth.logout();
        app.ctx.auth.login("thu.quy2", "MatKhau#Ban dau1");

        assertThrows(AccessDeniedException.class, () -> app.ctx.accounts.listDetailed());
        assertThrows(AccessDeniedException.class, () -> app.ctx.accounts.deactivate(victim));
        assertThrows(AccessDeniedException.class, () -> app.ctx.accounts.reactivate(victim));
        assertThrows(AccessDeniedException.class, () -> app.ctx.accounts.resetPassword(victim, NEW_PASSWORD, NEW_PASSWORD));
        assertThrows(AccessDeniedException.class, () -> app.ctx.accounts.create("ke.xau", "Kẻ xấu", Role.ADMIN, "MatKhau#Kexau123"));

        app.ctx.auth.logout();
        assertEquals(statusRowsBefore, app.countRows("account_status"));
        assertEquals("nan.nhan", app.ctx.auth.login("nan.nhan", "MatKhau#Nan nhan1").username(), "Mật khẩu và trạng thái của nạn nhân không đổi");
    }

    @Test
    @DisplayName("AC-US41 (quyền): chưa đăng nhập thì mọi thao tác quản lý tài khoản mới bị chặn")
    void ac_US41_requires_login() {
        create("thu.quy2", Role.TREASURER, "MatKhau#Ban dau1");
        long id = idOf("thu.quy2");
        app.ctx.auth.logout();
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.accounts.listDetailed());
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.accounts.deactivate(id));
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.accounts.reactivate(id));
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.accounts.resetPassword(id, NEW_PASSWORD, NEW_PASSWORD));
    }
}
// <<< [S2-T40] kết thúc
