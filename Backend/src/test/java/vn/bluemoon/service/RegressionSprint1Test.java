package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.bluemoon.service.PaymentTestData.assertMoney;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.model.AccountDetail;
import vn.bluemoon.model.AccountStatus;
import vn.bluemoon.model.Gender;
import vn.bluemoon.model.Household;
import vn.bluemoon.model.MovementType;
import vn.bluemoon.model.PeriodStatus;
import vn.bluemoon.model.PeriodType;
import vn.bluemoon.model.Resident;
import vn.bluemoon.model.ResidentStatus;
import vn.bluemoon.model.Role;

/**
 * [S3-T35] Hồi quy Sprint 1 sau khi Sprint 2 và Sprint 3 đã thêm chức năng: chạy lại các nhóm tiêu chí chấp nhận AC-US01, 02, 03, 05, 06, 07, 08, 10, 11, 12,
 * 14 ở mức luồng chính và biên quan trọng, tập trung vào chỗ Sprint 1 gặp chức năng mới (che số giấy tờ US-35, tìm hộ US-27, tìm nhân khẩu US-28, tổng quan khoản
 * thu của hộ US-29, vô hiệu hóa / đặt lại mật khẩu US-41, sao lưu và khôi phục US-38). Mỗi test dựng một {@code TestApp} sạch riêng.
 * Kết quả chạy thật ghi ở docs/Ket_Qua_Hoi_Quy_S3.md.
 */
class RegressionSprint1Test {

    // >>> [S3-T35] bắt đầu: hồi quy Sprint 1 theo từng nhóm AC, mỗi nhóm một ứng dụng sạch
    private static final String TREASURER = "thu.quy";
    private static final String TREASURER_PASSWORD = "MatKhau#Thuquy1";
    private static final String FULL_ID = "079090123456";

    private static TestApp admin() {
        TestApp app = TestApp.create();
        app.loginAdmin();
        return app;
    }

    private static void loginTreasurer(TestApp app) {
        app.ctx.auth.login(TREASURER, TREASURER_PASSWORD);
    }

    /** Ứng dụng có Thủ quỹ; Quản trị đang đăng nhập. */
    private static TestApp adminWithTreasurer() {
        TestApp app = TestApp.create();
        app.addAccount(TREASURER, Role.TREASURER, TREASURER_PASSWORD);
        app.loginAdmin();
        return app;
    }

    private static ResidentForm residentWithId(String name, String id) {
        return new ResidentForm(name, "15/05/1990", Gender.MALE, "Chủ hộ", id);
    }

    private static long accountId(TestApp app, String username) {
        return app.ctx.accounts.listDetailed().stream().filter(a -> a.username().equals(username)).findFirst().orElseThrow().id();
    }

    // ---------- US-01, US-02, US-03: đăng nhập, khóa, đổi mật khẩu ----------

    @Test
    @DisplayName("Hồi quy AC-US01-01/03: đăng nhập mở phiên; mọi hàm của Sprint 2 và Sprint 3 cũng bị chặn khi chưa đăng nhập và sau khi đăng xuất")
    void us01_new_sprint_functions_need_login() {
        TestApp app = TestApp.create();
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.householdSearch.listAll());
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.residentSearch.search(""));
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.householdFees.overview(1));
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.feeStatistics.byFee());
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.contributions.periods());
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.payments.history(null, null));
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.fees.list(null, null));
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.backups.preview(java.nio.file.Path.of("khong-co.bmbak")));

        assertEquals(Role.ADMIN, app.loginAdmin().role());
        assertTrue(app.ctx.householdSearch.listAll().isEmpty());
        app.ctx.auth.logout();
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.householdSearch.listAll());
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.accounts.listDetailed());
    }

    @Test
    @DisplayName("Hồi quy AC-US01-02: tài khoản bị vô hiệu hóa (US-41) nhận đúng thông báo chung của đăng nhập sai, không lộ lý do")
    void us01_disabled_account_gets_generic_message() {
        TestApp app = adminWithTreasurer();
        app.ctx.accounts.deactivate(accountId(app, TREASURER));
        app.ctx.auth.logout();
        LoginFailedException disabled = assertThrows(LoginFailedException.class, () -> app.ctx.auth.login(TREASURER, TREASURER_PASSWORD));
        LoginFailedException wrong = assertThrows(LoginFailedException.class, () -> app.ctx.auth.login("khong.ton.tai", "x"));
        assertEquals(wrong.getMessage(), disabled.getMessage());
        assertFalse(disabled.isLocked());
        assertTrue(app.ctx.session.current().isEmpty());
    }

    @Test
    @DisplayName("Hồi quy AC-US02-02/03: sai liên tiếp 5 lần thì khóa; Quản trị đặt lại mật khẩu (US-41) gỡ khóa ngay; đăng nhập đúng đặt lại bộ đếm")
    void us02_lock_and_admin_reset_interact() {
        TestApp app = adminWithTreasurer();
        app.ctx.auth.logout();
        for (int i = 0; i < 5; i++) {
            assertThrows(LoginFailedException.class, () -> app.ctx.auth.login(TREASURER, "sai"));
        }
        assertTrue(assertThrows(LoginFailedException.class, () -> app.ctx.auth.login(TREASURER, TREASURER_PASSWORD)).isLocked());
        app.loginAdmin();
        app.ctx.accounts.resetPassword(accountId(app, TREASURER), "MatKhau#Moi12345", "MatKhau#Moi12345");
        app.ctx.auth.logout();
        assertEquals(Role.TREASURER, app.ctx.auth.login(TREASURER, "MatKhau#Moi12345").role());
        // Tài khoản khác không bị khóa lây.
        app.ctx.auth.logout();
        assertEquals(Role.ADMIN, app.loginAdmin().role());
    }

    @Test
    @DisplayName("Hồi quy AC-US03-01/02: đổi mật khẩu thành công thì mật khẩu cũ hết hiệu lực; đổi sai mật khẩu hiện tại thì không đổi; phiên vẫn giữ nguyên")
    void us03_change_password_keeps_session_and_invalidates_old() {
        TestApp app = adminWithTreasurer();
        app.ctx.auth.logout();
        loginTreasurer(app);
        assertThrows(ValidationException.class, () -> app.ctx.auth.changePassword("sai-mat-khau", "MatKhau#Moi12345", "MatKhau#Moi12345"));
        app.ctx.auth.changePassword(TREASURER_PASSWORD, "MatKhau#Moi12345", "MatKhau#Moi12345");
        assertTrue(app.ctx.session.current().isPresent());
        // Thủ quỹ vẫn dùng được chức năng xem của Sprint 3 ngay sau khi đổi.
        assertTrue(app.ctx.householdSearch.listAll().isEmpty());
        app.ctx.auth.logout();
        assertThrows(LoginFailedException.class, () -> app.ctx.auth.login(TREASURER, TREASURER_PASSWORD));
        assertEquals(Role.TREASURER, app.ctx.auth.login(TREASURER, "MatKhau#Moi12345").role());
    }

    // ---------- US-05: phân quyền theo vai trò ----------

    @Test
    @DisplayName("Hồi quy AC-US05: Thủ quỹ xem và tìm hộ, nhân khẩu được; không thêm, sửa hộ và nhân khẩu, không ghi biến động, không quản lý tài khoản, không sao lưu")
    void us05_treasurer_view_only_for_s1_data() {
        TestApp app = adminWithTreasurer();
        Household h = app.household("A-101");
        Resident r = app.resident(h.id(), "Nguyễn Văn Mẫu");
        app.ctx.auth.logout();
        loginTreasurer(app);

        assertEquals(1, app.ctx.households.search("A-101").size());
        assertEquals(1, app.ctx.householdSearch.search("a101").size());
        assertEquals(1, app.ctx.residentSearch.search("nguyen").size());
        assertEquals(1, app.ctx.households.getDetail(h.id()).residents().size());
        assertThrows(AccessDeniedException.class, () -> app.ctx.households.create(TestApp.householdForm("A-102")));
        assertThrows(AccessDeniedException.class, () -> app.ctx.households.update(h.id(), TestApp.householdForm("A-101")));
        assertThrows(AccessDeniedException.class, () -> app.ctx.residents.add(h.id(), TestApp.residentForm("Người mới")));
        assertThrows(AccessDeniedException.class, () -> app.ctx.residents.update(r.id(), TestApp.residentForm("Đổi tên")));
        assertThrows(AccessDeniedException.class, () -> app.ctx.movements.record(r.id(),
                new MovementForm(MovementType.DEPART, "03/11/2026", null)));
        assertThrows(AccessDeniedException.class, () -> app.ctx.periods.record(r.id(),
                new TemporaryPeriodForm(PeriodType.TEMP_ABSENCE, "01/11/2026", "05/11/2026", "Đi xa")));
        assertThrows(AccessDeniedException.class, () -> app.ctx.accounts.list());
        assertThrows(AccessDeniedException.class, () -> app.ctx.backups.backup(java.nio.file.Path.of(".")));
        assertEquals(1, app.countRows("households"));
        assertEquals(1, app.countRows("residents"));
    }

    // ---------- US-06, US-07, US-08: hộ gia đình ----------

    @Test
    @DisplayName("Hồi quy AC-US06-01/02/03: hộ mới thêm xuất hiện ở tìm hộ (US-27) với nợ 0 và ở tổng quan khoản thu (US-29) không có dòng; trùng số căn hộ khác hoa thường bị từ chối")
    void us06_new_household_shows_up_in_search_and_overview() {
        TestApp app = admin();
        Household h = app.household("a-101");
        assertEquals("A-101", h.apartmentNumber());
        List<HouseholdSearchRow> found = app.ctx.householdSearch.search("A101");
        assertEquals(1, found.size());
        assertMoney("0", found.get(0).totalOutstanding());
        HouseholdFeeOverview overview = app.ctx.householdFees.overview(h.id());
        assertTrue(overview.lines().isEmpty());
        assertMoney("0", overview.totalRemaining());

        ValidationException duplicate = assertThrows(ValidationException.class, () -> app.household("A-101"));
        assertTrue(duplicate.getMessage().contains("A-101"));
        assertEquals(1, app.countRows("households"));
        ValidationException many = assertThrows(ValidationException.class,
                () -> app.ctx.households.create(new HouseholdForm("", "", "abc", "")));
        assertTrue(many.fieldErrors().size() >= 3, "nhiều trường sai phải được báo cùng lúc: " + many.fieldErrors());
        assertEquals(1, app.countRows("households"));
    }

    @Test
    @DisplayName("Hồi quy AC-US07-01/02: chi tiết hộ chưa có nhân khẩu là danh sách rỗng; sau khi thêm người bằng chuyển đến thì hiện đúng người và trạng thái; Thủ quỹ thấy bản che")
    void us07_detail_follows_new_residents_and_masks_for_treasurer() {
        TestApp app = adminWithTreasurer();
        Household h = app.household("A-101");
        assertTrue(app.ctx.households.getDetail(h.id()).residents().isEmpty());
        Resident added = app.ctx.movements.recordArrival(h.id(), residentWithId("Nguyễn Văn Mẫu", FULL_ID),
                new MovementForm(MovementType.ARRIVE, "01/11/2026", "Chuyển đến"));
        HouseholdDetail adminView = app.ctx.households.getDetail(h.id());
        assertEquals(1, adminView.residents().size());
        assertEquals(ResidentStatus.RESIDING, adminView.residents().get(0).status());
        assertEquals(added.id(), adminView.residents().get(0).resident().id());

        app.ctx.auth.logout();
        loginTreasurer(app);
        Resident seen = app.ctx.households.getDetail(h.id()).residents().get(0).resident();
        assertNotEquals(FULL_ID, seen.idNumber());
        assertEquals(IdNumberMask.mask(FULL_ID), seen.idNumber());
        assertTrue(seen.idNumber().endsWith("3456"));
    }

    @Test
    @DisplayName("Hồi quy AC-US08-01/02: sửa hộ hợp lệ thì tìm theo tên chủ hộ mới thấy, tên cũ không còn; sửa sai hoặc trùng số căn hộ giữ nguyên bản gốc")
    void us08_edit_household_is_reflected_in_search_and_failures_keep_original() {
        TestApp app = admin();
        Household a = app.household("A-101");
        app.household("A-102");
        app.ctx.households.update(a.id(), new HouseholdForm("A-101", "Đặng Văn Mới", "80,5", "0911111111"));
        assertEquals(1, app.ctx.householdSearch.search("dang van moi").size());
        assertTrue(app.ctx.householdSearch.search("Nguyễn Văn Test").stream().noneMatch(r -> r.household().id() == a.id()));

        assertThrows(ValidationException.class, () -> app.ctx.households.update(a.id(), new HouseholdForm("A-101", "", "-1", "")));
        assertThrows(ValidationException.class, () -> app.ctx.households.update(a.id(), new HouseholdForm("a-102", "Đặng Văn Mới", "80,5", "")));
        Household kept = app.ctx.households.get(a.id());
        assertEquals("A-101", kept.apartmentNumber());
        assertEquals("Đặng Văn Mới", kept.ownerName());
        assertMoney("80.5", kept.areaM2());
    }

    // ---------- US-10, US-11: nhân khẩu và che số giấy tờ ----------

    @Test
    @DisplayName("Hồi quy AC-US10-01/02: thêm nhân khẩu có và không có số giấy tờ; Quản trị thấy số đầy đủ, Thủ quỹ thấy bản che ở mọi đường đọc (get, theo hộ, danh sách, tìm kiếm)")
    void us10_id_number_masked_on_every_read_path_for_treasurer() {
        TestApp app = adminWithTreasurer();
        Household h = app.household("A-101");
        Resident withId = app.ctx.residents.add(h.id(), residentWithId("Nguyễn Văn Mẫu", FULL_ID));
        Resident withoutId = app.ctx.residents.add(h.id(), residentWithId("Lê Thị Mẫu", null));
        assertThrows(ValidationException.class, () -> app.ctx.residents.add(h.id(), new ResidentForm("", "", null, "", null)));
        assertEquals(2, app.countRows("residents"));

        assertEquals(FULL_ID, app.ctx.residents.get(withId.id()).idNumber());
        // Tìm nhân khẩu luôn chỉ hiện bản che (chữ hiển thị), kể cả với Quản trị.
        assertEquals(IdNumberMask.mask(FULL_ID), app.ctx.residentSearch.search("Nguyễn Văn Mẫu").get(0).idNumberText());

        app.ctx.auth.logout();
        loginTreasurer(app);
        String masked = IdNumberMask.mask(FULL_ID);
        assertEquals(masked, app.ctx.residents.get(withId.id()).idNumber());
        assertEquals(masked, app.ctx.residents.listByHousehold(h.id()).stream()
                .filter(v -> v.resident().id() == withId.id()).findFirst().orElseThrow().resident().idNumber());
        assertEquals(masked, app.ctx.residents.listAll("").stream()
                .filter(v -> v.view().resident().id() == withId.id()).findFirst().orElseThrow().view().resident().idNumber());
        assertEquals(masked, app.ctx.residentSearch.search("Nguyễn Văn Mẫu").get(0).idNumberText());
        String none = app.ctx.residents.get(withoutId.id()).idNumber();
        assertTrue(none == null || none.isEmpty(), "người không có số giấy tờ thì không hiện gì");
    }

    @Test
    @DisplayName("Hồi quy AC-US11-01/02: Quản trị sửa nhân khẩu không đụng đến số giấy tờ thì số đầy đủ vẫn còn trong DB; gửi lại đúng bản che cũng không ghi đè số thật")
    void us11_edit_keeps_stored_id_number() {
        TestApp app = adminWithTreasurer();
        Household h = app.household("A-101");
        Resident r = app.ctx.residents.add(h.id(), residentWithId("Nguyễn Văn Mẫu", FULL_ID));
        String masked = IdNumberMask.mask(FULL_ID);

        app.ctx.residents.update(r.id(), new ResidentForm("Nguyễn Văn Mẫu Mới", "15/05/1990", Gender.MALE, "Chủ hộ", FULL_ID));
        assertEquals(FULL_ID, app.ctx.residents.get(r.id()).idNumber());
        app.ctx.residents.update(r.id(), new ResidentForm("Nguyễn Văn Mẫu Hai", "15/05/1990", Gender.MALE, "Chủ hộ", masked));
        Resident after = app.ctx.residents.get(r.id());
        assertEquals("Nguyễn Văn Mẫu Hai", after.fullName());
        assertEquals(FULL_ID, after.idNumber(), "gửi lại bản che không được ghi đè số thật");
        assertEquals(h.id(), after.householdId());

        // Sai dữ liệu thì giữ nguyên bản gốc.
        assertThrows(ValidationException.class, () -> app.ctx.residents.update(r.id(), new ResidentForm("", "31/02/1990", null, "", "abc")));
        assertEquals("Nguyễn Văn Mẫu Hai", app.ctx.residents.get(r.id()).fullName());
    }

    @Test
    @DisplayName("Hồi quy AC-US11-01/03: đổi tên nhân khẩu thì tìm nhân khẩu (US-28) thấy tên mới, không còn tên cũ; lịch sử biến động giữ nguyên; không có hàm xóa nhân khẩu")
    void us11_rename_is_visible_in_resident_search_and_history_stays() {
        TestApp app = admin();
        Household h = app.household("A-101");
        Resident r = app.ctx.movements.recordArrival(h.id(), TestApp.residentForm("Đặng Văn Cũ"),
                new MovementForm(MovementType.ARRIVE, "01/11/2026", "Về ở"));
        app.ctx.residents.update(r.id(), TestApp.residentForm("Đặng Văn Mới"));
        assertEquals(1, app.ctx.residentSearch.search("DANG VAN MOI").size());
        assertTrue(app.ctx.residentSearch.search("dang van cu").isEmpty());
        assertEquals(1, app.ctx.movements.history(r.id()).size());
        assertTrue(java.util.Arrays.stream(ResidentService.class.getMethods()).noneMatch(m -> m.getName().toLowerCase().contains("delete")
                || m.getName().toLowerCase().contains("remove")));
    }

    // ---------- US-12: biến động ----------

    @Test
    @DisplayName("Hồi quy AC-US12-01/02: chuyển đi làm nhân khẩu thành Đã rời đi nhưng vẫn ở chi tiết hộ, tìm nhân khẩu và danh sách chung; chuyển đến lại thì Đang cư trú")
    void us12_departure_status_consistent_across_screens() {
        TestApp app = admin();
        Household h = app.household("A-101");
        Resident r = app.ctx.movements.recordArrival(h.id(), TestApp.residentForm("Nguyễn Văn Mẫu"),
                new MovementForm(MovementType.ARRIVE, "01/10/2026", null));
        app.ctx.movements.record(r.id(), new MovementForm(MovementType.DEPART, "02/11/2026", "Chuyển đi nơi khác"));

        assertEquals(ResidentStatus.LEFT, app.ctx.households.getDetail(h.id()).residents().get(0).status());
        assertEquals(ResidentStatus.LEFT, app.ctx.residentSearch.search("nguyen").get(0).status());
        assertEquals(ResidentStatus.LEFT, app.ctx.residents.listAll("").get(0).view().status());
        assertEquals(ResidentStatus.LEFT, app.ctx.residents.listByHousehold(h.id()).get(0).status());

        app.ctx.movements.record(r.id(), new MovementForm(MovementType.ARRIVE, "03/11/2026", "Về lại"));
        assertEquals(ResidentStatus.RESIDING, app.ctx.residentSearch.search("nguyen").get(0).status());
        assertEquals(3, app.ctx.movements.history(r.id()).size());
    }

    @Test
    @DisplayName("Hồi quy AC-US12-03: thiếu ngày hoặc loại, sai thứ tự biến động, ngày trước ngày sinh bị từ chối và không ghi gì; ngày tương lai chưa đổi trạng thái hôm nay")
    void us12_invalid_movements_are_rejected_and_future_date_not_applied_yet() {
        TestApp app = admin();
        Household h = app.household("A-101");
        Resident r = app.ctx.movements.recordArrival(h.id(), TestApp.residentForm("Nguyễn Văn Mẫu"),
                new MovementForm(MovementType.ARRIVE, "01/10/2026", null));
        long before = app.countRows("movements");
        assertThrows(ValidationException.class, () -> app.ctx.movements.record(r.id(), new MovementForm(MovementType.DEPART, "", null)));
        assertThrows(ValidationException.class, () -> app.ctx.movements.record(r.id(), new MovementForm(null, "03/11/2026", null)));
        assertThrows(ValidationException.class, () -> app.ctx.movements.record(r.id(), new MovementForm(MovementType.ARRIVE, "03/11/2026", null)));
        assertThrows(ValidationException.class, () -> app.ctx.movements.record(r.id(), new MovementForm(MovementType.DEPART, "01/01/1980", null)));
        assertEquals(before, app.countRows("movements"));

        app.ctx.movements.record(r.id(), new MovementForm(MovementType.DEPART, "20/12/2026", "Dự kiến chuyển đi"));
        assertEquals(ResidentStatus.RESIDING, app.ctx.residentSearch.search("nguyen").get(0).status());
        app.clock.advanceDays(60);
        assertEquals(ResidentStatus.LEFT, app.ctx.residentSearch.search("nguyen").get(0).status());
    }

    // ---------- US-14: tạm trú, tạm vắng ----------

    @Test
    @DisplayName("Hồi quy AC-US14-01/02/03: ghi tạm vắng hợp lệ hiện trong chi tiết hộ; ngày kết thúc trước ngày bắt đầu bị từ chối; đợt hết hạn đổi nhãn khi thời gian trôi qua")
    void us14_periods_show_in_household_detail_and_expire_with_clock() {
        TestApp app = admin();
        Household h = app.household("A-101");
        Resident r = app.resident(h.id(), "Nguyễn Văn Mẫu");
        app.ctx.periods.record(r.id(), new TemporaryPeriodForm(PeriodType.TEMP_ABSENCE, "01/11/2026", "10/11/2026", "Đi công tác"));
        assertThrows(ValidationException.class, () -> app.ctx.periods.record(r.id(),
                new TemporaryPeriodForm(PeriodType.TEMP_ABSENCE, "10/11/2026", "01/11/2026", "Sai ngày")));
        assertEquals(1, app.countRows("temporary_periods"));

        ResidentView today = app.ctx.households.getDetail(h.id()).residents().get(0);
        assertEquals(1, today.periods().size());
        assertFalse(today.hasExpiredPeriod());
        assertEquals(PeriodStatus.ACTIVE, today.periods().get(0).status());

        app.clock.advanceDays(30);
        ResidentView later = app.ctx.households.getDetail(h.id()).residents().get(0);
        assertTrue(later.hasExpiredPeriod());
        assertEquals(LocalDate.of(2026, 11, 10), later.periods().get(0).period().endDate());
    }

    // ---------- Liên kết giữa các màn hình mới và dữ liệu Sprint 1 ----------

    @Test
    @DisplayName("Hồi quy US-05 x US-41: vô hiệu hóa Thủ quỹ khi đang đăng nhập không làm hỏng dữ liệu Sprint 1; kích hoạt lại thì đăng nhập được và vẫn xem hộ như cũ")
    void us05_disable_and_reactivate_treasurer_keeps_s1_data() {
        TestApp app = adminWithTreasurer();
        Household h = app.household("A-101");
        app.resident(h.id(), "Nguyễn Văn Mẫu");
        long id = accountId(app, TREASURER);
        app.ctx.accounts.deactivate(id);
        AccountDetail disabled = app.ctx.accounts.listDetailed().stream().filter(a -> a.id() == id).findFirst().orElseThrow();
        assertEquals(AccountStatus.DISABLED, disabled.status());
        assertEquals(1, app.countRows("households"));
        app.ctx.accounts.reactivate(id);
        app.ctx.auth.logout();
        loginTreasurer(app);
        assertEquals(1, app.ctx.households.search("").size());
        assertEquals(1, app.ctx.residents.listAll("").size());
    }

    // ---------- Lỗi thật đã phát hiện khi hồi quy (xem docs/Ket_Qua_Hoi_Quy_S3.md) ----------

    // Rà soát S3-T39: lỗi L-01 đã sửa ở ResidentService.update (vùng [S3-T39]), đã gỡ @Disabled; test hành vi mong muốn chạy bình thường.
    @Test
    @DisplayName("Hồi quy AC-US11-02 x AC-US12-03 x AC-US14-02 (L-01): sửa ngày sinh nhân khẩu thành ngày SAU ngày hiệu lực của biến động hoặc ngày bắt đầu tạm trú / tạm vắng phải bị từ chối, giữ nguyên bản gốc")
    void l01_birth_date_edit_must_not_pass_existing_movements_and_periods() {
        TestApp app = admin();
        Household h = app.household("A-101");
        Resident moved = app.ctx.movements.recordArrival(h.id(), TestApp.residentForm("Nguyễn Văn Mẫu"),
                new MovementForm(MovementType.ARRIVE, "01/10/2026", null));
        Resident absent = app.resident(h.id(), "Lê Thị Mẫu");
        app.ctx.periods.record(absent.id(), new TemporaryPeriodForm(PeriodType.TEMP_ABSENCE, "01/10/2026", "05/10/2026", "Đi xa"));

        ValidationException movedError = assertThrows(ValidationException.class, () -> app.ctx.residents.update(moved.id(),
                new ResidentForm("Nguyễn Văn Mẫu", "15/10/2026", Gender.MALE, "Chủ hộ", null)));
        assertTrue(movedError.fieldErrors().get("dateOfBirth").contains("01/10/2026"), "Phải nêu ngày hiệu lực đang cản");
        ValidationException absentError = assertThrows(ValidationException.class, () -> app.ctx.residents.update(absent.id(),
                new ResidentForm("Lê Thị Mẫu", "15/10/2026", Gender.FEMALE, "Vợ", null)));
        assertTrue(absentError.fieldErrors().get("dateOfBirth").contains("01/10/2026"), "Phải nêu ngày bắt đầu đang cản");
        assertEquals(LocalDate.of(1990, 5, 15), app.ctx.residents.get(moved.id()).dateOfBirth());
        assertEquals(LocalDate.of(1990, 5, 15), app.ctx.residents.get(absent.id()).dateOfBirth());
    }
    // <<< [S3-T35] kết thúc
}
