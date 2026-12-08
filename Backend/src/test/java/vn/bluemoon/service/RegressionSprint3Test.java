package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.bluemoon.service.PaymentTestData.assertMoney;
import static vn.bluemoon.service.PaymentTestData.charity;
import static vn.bluemoon.service.PaymentTestData.form;
import static vn.bluemoon.service.PaymentTestData.household;
import static vn.bluemoon.service.PaymentTestData.management;
import static vn.bluemoon.service.PaymentTestData.service;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vn.bluemoon.TestApp;
import vn.bluemoon.model.AccountStatus;
import vn.bluemoon.model.AccountSummary;
import vn.bluemoon.model.CollectionStatus;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeCalcBasis;
import vn.bluemoon.model.FeeType;
import vn.bluemoon.model.Gender;
import vn.bluemoon.model.MovementType;
import vn.bluemoon.model.Payment;
import vn.bluemoon.model.PaymentMethod;
import vn.bluemoon.model.PeriodType;
import vn.bluemoon.model.Resident;
import vn.bluemoon.model.ResidentStatus;
import vn.bluemoon.model.Role;

/**
 * [S3-T37] Hồi quy Sprint 3 (và kiểm tra chéo với Sprint 1, 2): chạy lại các nhóm AC-US27, 28, 29, 31, 32, 33, 35, 38, 39, 40 ở mức luồng chính và biên quan
 * trọng. Trọng tâm là chỗ các chức năng Sprint 3 gặp nhau và gặp dữ liệu cũ: sao lưu / khôi phục với MỌI bảng, đổi tên chủ hộ / số căn hộ với mọi màn hình
 * đọc, che số giấy tờ với sao lưu, thống kê với sửa / hủy thanh toán, chữ tiếng Việt và định dạng tiền, ngày ở các thông báo. Mỗi test dựng một
 * {@code TestApp} sạch riêng (dữ liệu trình diễn 90_ + 91_, 5 hộ). Kết quả chạy thật ghi ở docs/Ket_Qua_Hoi_Quy_S3.md.
 */
class RegressionSprint3Test {

    // >>> [S3-T37] bắt đầu: hồi quy Sprint 3 theo từng nhóm AC, mỗi nhóm một ứng dụng sạch
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);
    private static final String FULL_ID = "079090123456";

    @TempDir
    Path dir;

    private static TestApp demoAsAdmin() {
        TestApp app = PaymentTestData.demoWithManagementReceivables();
        app.loginAdmin();
        return app;
    }

    private static void treasurerLogin(TestApp app) {
        app.ctx.auth.login(PaymentTestData.TREASURER, PaymentTestData.TREASURER_PASSWORD);
    }

    /** Bản chụp các con số mà người dùng nhìn thấy: số bản ghi từng bảng, tìm hộ, tìm nhân khẩu, thống kê, hộ chưa đóng, báo cáo đóng góp. */
    private static String snapshot(TestApp app) {
        StringBuilder text = new StringBuilder();
        for (String table : BackupService.TABLES) {
            text.append(table).append('=').append(app.countRows(table)).append('\n');
        }
        for (HouseholdSearchRow row : app.ctx.householdSearch.listAll()) {
            text.append("hộ ").append(row.apartmentNumber()).append('|').append(row.ownerName()).append('|').append(row.household().areaM2())
                    .append('|').append(row.totalOutstanding()).append('\n');
            for (HouseholdFeeLine line : app.ctx.householdFees.overview(row.id()).lines()) {
                text.append("  ").append(line.balance().feeName()).append('|').append(line.balance().period()).append('|')
                        .append(line.balance().amountDue()).append('|').append(line.balance().paid()).append('|').append(line.balance().status()).append('\n');
            }
        }
        for (ResidentSearchRow row : app.ctx.residentSearch.search("")) {
            text.append("nk ").append(row.fullName()).append('|').append(row.apartmentNumber()).append('|').append(row.status()).append('|')
                    .append(row.idNumberText()).append('\n');
        }
        for (FeeCollectionStat stat : app.ctx.feeStatistics.byFee()) {
            text.append("tk ").append(stat.fee().name()).append('|').append(stat.fee().period()).append('|').append(stat.figures()).append('\n');
        }
        text.append("tổng ").append(app.ctx.feeStatistics.total()).append('\n');
        for (Fee fee : app.ctx.fees.list(FeeType.MANDATORY, null)) {
            text.append("chưa đóng ").append(fee.name()).append(' ').append(fee.period()).append('|')
                    .append(app.ctx.unpaidHouseholds.list(fee.id()).totalRemaining()).append('\n');
        }
        for (ContributionSummary summary : app.ctx.contributions.periods()) {
            text.append("góp ").append(summary.fee().name()).append('|').append(summary.total()).append('|').append(summary.contributorCount()).append('\n');
        }
        return text.toString();
    }

    /** Dữ liệu trình diễn + thanh toán đã sửa và đã hủy + đổi đơn giá (phiên bản đơn giá) + tài khoản bị vô hiệu hóa; Quản trị đang đăng nhập. */
    private static TestApp richSource() {
        TestApp app = demoAsAdmin();
        long a101 = household(app, "A-101");
        Fee management = management(app);
        long edited = app.ctx.payments.record(form(a101, management.id(), "100.000")).payment().id();
        app.ctx.payments.edit(edited, new PaymentEditForm("120.000", "03/11/2026", PaymentMethod.BANK_TRANSFER, "Nhập nhầm số tiền"));
        long cancelled = app.ctx.payments.record(form(a101, management.id(), "50.000")).payment().id();
        app.ctx.payments.cancel(cancelled, "Nhập nhầm hộ");
        app.ctx.fees.update(management.id(), new FeeUpdateForm("8.000", "30/11/2026"));
        AccountSummary extra = app.ctx.accounts.create("nhan.vien", "Nhân viên", Role.TREASURER, "MatKhau#Nhanvien1");
        app.ctx.accounts.deactivate(extra.id());
        return app;
    }

    // ---------- US-38: sao lưu và khôi phục với mọi bảng ----------

    @Test
    @DisplayName("Hồi quy AC-US38-01/02: khôi phục vào ứng dụng TRỐNG đúng từng bảng, rồi thêm dữ liệu bằng service vào MỌI bảng được (bộ đếm tự tăng không đụng id cũ)")
    void us38_restore_then_insert_into_every_table() {
        TestApp source = richSource();
        String before = snapshot(source);
        BackupResult backup = source.ctx.backups.backup(dir);
        for (String table : BackupService.TABLES) {
            assertEquals(source.countRows(table), backup.summary().rowCount(table), "bảng " + table);
        }

        TestApp target = TestApp.create();
        target.loginAdmin();
        BackupSummary restored = target.ctx.backups.restore(backup.file(), true);
        assertEquals(backup.summary().totalRows(), restored.totalRows());
        assertTrue(target.ctx.session.current().isEmpty(), "khôi phục phải kết thúc phiên");
        // Tài khoản Quản trị có trong bản sao lưu nên đăng nhập lại được; tài khoản đã vô hiệu hóa vẫn bị vô hiệu hóa.
        target.loginAdmin();
        assertEquals(before, snapshot(target));
        target.ctx.auth.logout();
        assertThrows(LoginFailedException.class, () -> target.ctx.auth.login("nhan.vien", "MatKhau#Nhanvien1"));
        target.loginAdmin();
        assertEquals(AccountStatus.DISABLED, target.ctx.accounts.listDetailed().stream()
                .filter(a -> a.username().equals("nhan.vien")).findFirst().orElseThrow().status());

        // Thêm vào từng bảng bằng service thật sau khi khôi phục.
        java.util.Map<String, Long> counts = new java.util.LinkedHashMap<>();
        BackupService.TABLES.forEach(t -> counts.put(t, target.countRows(t)));
        long newHousehold = target.household("E-501").id();
        Resident newResident = target.resident(newHousehold, "Võ Văn Hồi Quy");
        target.ctx.movements.record(newResident.id(), new MovementForm(MovementType.DEPART, "02/11/2026", "Chuyển đi"));
        Resident arrived = target.ctx.movements.recordArrival(newHousehold, TestApp.residentForm("Võ Thị Đến Sau"),
                new MovementForm(MovementType.ARRIVE, "01/11/2026", null));
        target.ctx.periods.record(arrived.id(), new TemporaryPeriodForm(PeriodType.TEMP_ABSENCE, "01/11/2026", "05/11/2026", "Đi công tác"));
        Fee fee = target.ctx.fees.create(new FeeForm("Phí hồi quy", FeeType.MANDATORY, "12/2026", FeeCalcBasis.PER_M2, "1.000", "31/12/2026"));
        target.ctx.fees.update(fee.id(), new FeeUpdateForm("2.000", "31/12/2026"));
        assertEquals(6, target.ctx.receivables.generate(fee.id()).created().size());
        long payment = target.ctx.payments.record(form(newHousehold, fee.id(), "10.000")).payment().id();
        target.ctx.payments.edit(payment, new PaymentEditForm("12.000", "03/11/2026", PaymentMethod.CASH, "Sửa số tiền"));
        AccountSummary created = target.ctx.accounts.create("moi.sau.khoi.phuc", "Người mới", Role.TREASURER, "MatKhau#Moisau1");
        target.ctx.accounts.deactivate(created.id());
        target.ctx.accounts.reactivate(created.id());

        for (String table : BackupService.TABLES) {
            long now = target.countRows(table);
            assertTrue(now >= counts.get(table), "bảng " + table + " không được giảm");
            if (!table.equals("account_status")) {
                assertTrue(now > counts.get(table), "bảng " + table + " phải tăng sau khi thêm bằng service (" + counts.get(table) + " -> " + now + ")");
            }
        }
        // Sao lưu mới sau khi thêm vẫn khôi phục được lại y nguyên.
        BackupResult second = target.ctx.backups.backup(dir);
        String afterInsert = snapshot(target);
        TestApp again = TestApp.create();
        again.loginAdmin();
        again.ctx.backups.restore(second.file(), true);
        again.loginAdmin();
        assertEquals(afterInsert, snapshot(again));
    }

    @Test
    @DisplayName("Hồi quy AC-US38-02/03: khôi phục vào chính ứng dụng đã thay đổi thì mọi màn hình trở về đúng như lúc sao lưu; không xác nhận thì không đổi gì và phiên giữ nguyên")
    void us38_restore_in_place_reverts_everything() {
        TestApp app = richSource();
        String before = snapshot(app);
        BackupResult backup = app.ctx.backups.backup(dir);

        // Thay đổi nhiều thứ sau khi sao lưu.
        app.household("E-501");
        long b201 = household(app, "B-201");
        app.ctx.payments.record(form(b201, management(app).id(), "30.000"));
        app.ctx.payments.cancel(app.ctx.payments.history(b201, service(app).id()).get(0).id(), "Hủy thử");
        app.ctx.households.update(household(app, "A-102"), new HouseholdForm("A-102", "Đỗ Văn Đổi Tên", "70", "0900000009"));
        long treasurerId = app.ctx.accounts.listDetailed().stream().filter(a -> a.username().equals(PaymentTestData.TREASURER)).findFirst().orElseThrow().id();
        app.ctx.accounts.deactivate(treasurerId);
        assertNotEquals(before, snapshot(app));

        assertThrows(ValidationException.class, () -> app.ctx.backups.restore(backup.file(), false));
        assertTrue(app.ctx.session.current().isPresent(), "không xác nhận thì phiên giữ nguyên");
        assertNotEquals(before, snapshot(app));

        app.ctx.backups.restore(backup.file(), true);
        assertTrue(app.ctx.session.current().isEmpty());
        // Thủ quỹ bị vô hiệu hóa SAU khi sao lưu thì được khôi phục là đang hoạt động.
        treasurerLogin(app);
        assertEquals(before, snapshot(app));
        app.ctx.auth.logout();
        app.loginAdmin();
    }

    @Test
    @DisplayName("Hồi quy AC-US38-03/04 x AC-US35: tệp hỏng, tệp không phải sao lưu, Thủ quỹ và chưa đăng nhập đều bị chặn, dữ liệu và thông báo không lộ chi tiết kỹ thuật")
    void us38_bad_files_and_roles() throws IOException {
        TestApp app = demoAsAdmin();
        String before = snapshot(app);
        Path junk = dir.resolve("hong.bmbak");
        Files.writeString(junk, "đây không phải tệp sao lưu\n", StandardCharsets.UTF_8);
        ValidationException bad = assertThrows(ValidationException.class, () -> app.ctx.backups.restore(junk, true));
        assertFalse(bad.getMessage().toLowerCase().contains("exception"));
        assertFalse(bad.getMessage().toLowerCase().contains("sql"));
        assertThrows(ValidationException.class, () -> app.ctx.backups.preview(dir.resolve("khong-ton-tai.bmbak")));
        assertEquals(before, snapshot(app));

        BackupResult good = app.ctx.backups.backup(dir);
        app.ctx.auth.logout();
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.backups.restore(good.file(), true));
        treasurerLogin(app);
        assertThrows(AccessDeniedException.class, () -> app.ctx.backups.backup(dir));
        assertThrows(AccessDeniedException.class, () -> app.ctx.backups.preview(good.file()));
        assertThrows(AccessDeniedException.class, () -> app.ctx.backups.restore(good.file(), true));
        assertEquals(before, snapshot(app));
    }

    // ---------- US-35: che số giấy tờ ----------

    @Test
    @DisplayName("Hồi quy AC-US35-01/03 x AC-US38: Quản trị khôi phục từ sao lưu thì số giấy tờ đầy đủ còn nguyên và vẫn được che với Thủ quỹ ở mọi đường đọc")
    void us35_masking_survives_restore() {
        TestApp source = demoAsAdmin();
        long a101 = household(source, "A-101");
        Resident added = source.ctx.residents.add(a101, new ResidentForm("Hà Văn Thử", "15/05/1990", Gender.MALE, "Con", FULL_ID));
        BackupResult backup = source.ctx.backups.backup(dir);

        TestApp target = TestApp.create();
        target.loginAdmin();
        target.ctx.backups.restore(backup.file(), true);
        target.loginAdmin();
        assertEquals(FULL_ID, target.ctx.residents.get(added.id()).idNumber());
        target.ctx.auth.logout();
        treasurerLogin(target);
        String masked = IdNumberMask.mask(FULL_ID);
        assertEquals(masked, target.ctx.residents.get(added.id()).idNumber());
        assertEquals(masked, target.ctx.residentSearch.search("Hà Văn Thử").get(0).idNumberText());
        assertTrue(target.ctx.households.getDetail(a101).residents().stream()
                .map(v -> v.resident().idNumber()).noneMatch(FULL_ID::equals));
        assertTrue(target.ctx.residents.listAll("").stream().map(r -> r.view().resident().idNumber()).noneMatch(FULL_ID::equals));
        assertThrows(AccessDeniedException.class, () -> target.ctx.residents.update(added.id(), TestApp.residentForm("Đổi tên")));
    }

    @Test
    @DisplayName("Hồi quy AC-US35-02: lỗi nhập số giấy tờ không lặp lại số đã nhập; số giấy tờ không bị tìm theo và không nằm trong báo cáo, thanh toán, biên lai")
    void us35_id_number_never_leaks_outside_resident_screens() {
        TestApp app = demoAsAdmin();
        long a101 = household(app, "A-101");
        app.ctx.residents.add(a101, new ResidentForm("Hà Văn Thử", "15/05/1990", Gender.MALE, "Con", FULL_ID));
        ValidationException e = assertThrows(ValidationException.class,
                () -> app.ctx.residents.add(a101, new ResidentForm("Hà Thị Lỗi", "15/05/1990", Gender.FEMALE, "Con", "123456789ABC")));
        assertFalse(e.getMessage().contains("123456789ABC"));
        assertFalse(e.fieldErrors().values().stream().anyMatch(v -> v.contains("123456789ABC")));
        assertTrue(app.ctx.residentSearch.search(FULL_ID).isEmpty(), "không tìm theo số giấy tờ");
        long paymentId = app.ctx.payments.record(form(a101, management(app).id(), "10.000")).payment().id();
        assertFalse(app.ctx.payments.receipt(paymentId).text().contains(FULL_ID));
        assertFalse(snapshot(app).contains(FULL_ID));
    }

    // ---------- US-27, US-28: tìm hộ và tìm nhân khẩu ----------

    @Test
    @DisplayName("Hồi quy AC-US27-01/02 x AC-US28-01: đổi tên chủ hộ và số căn hộ thì tìm hộ, tìm nhân khẩu, hộ chưa đóng, lịch sử thanh toán, biên lai và báo cáo đóng góp đều hiện tên mới; số liệu không đổi")
    void us27_rename_is_reflected_on_every_screen() {
        TestApp app = demoAsAdmin();
        long a101 = household(app, "A-101");
        long paymentId = app.ctx.payments.history(a101, charity(app).id()).get(0).id();
        BigDecimal debtBefore = app.ctx.householdSearch.search("A-101").get(0).totalOutstanding();
        app.ctx.households.update(a101, new HouseholdForm("A-101B", "Đặng Văn Sơn", "72,5", "0900000001"));

        assertEquals(1, app.ctx.householdSearch.search("đặng văn sơn").size());
        assertEquals(1, app.ctx.householdSearch.search("DANG VAN SON").size());
        assertTrue(app.ctx.householdSearch.search("Nguyễn Văn Mẫu").stream().noneMatch(r -> r.id() == a101), "tên cũ không còn");
        assertEquals(0, debtBefore.compareTo(app.ctx.householdSearch.search("a101b").get(0).totalOutstanding()));
        assertTrue(app.ctx.residentSearch.search("Mẫu").stream().filter(r -> r.householdId() == a101)
                .allMatch(r -> r.apartmentNumber().equals("A-101B") && r.ownerName().equals("Đặng Văn Sơn")));
        assertTrue(app.ctx.payments.history(a101, null).stream().allMatch(p -> p.apartmentNumber().equals("A-101B") && p.ownerName().equals("Đặng Văn Sơn")));
        assertTrue(app.ctx.payments.receipt(paymentId).text().contains("A-101B"));
        assertTrue(app.ctx.contributions.forFee(charity(app).id()).contributors().stream()
                .anyMatch(r -> r.apartmentNumber().equals("A-101B") && r.ownerName().equals("Đặng Văn Sơn")));
        assertTrue(app.ctx.unpaidHouseholds.list(management(app).id()).rows().stream()
                .anyMatch(r -> r.balance().apartmentNumber().equals("A-101B")));
        assertEquals("A-101B", app.ctx.householdFees.overview(a101).household().apartmentNumber());
        assertTrue(app.ctx.householdSearch.search("A-101").stream().anyMatch(r -> r.id() == a101), "khớp một phần số căn hộ mới");
    }

    @Test
    @DisplayName("Hồi quy AC-US27-04 / AC-US28-01: hộ mới chưa có khoản phải thu có nợ 0 và không vào danh sách chưa đóng; sinh khoản phải thu thì vào ngay; nhân khẩu mới của hộ mới tìm thấy")
    void us27_new_household_joins_lists_when_receivable_generated() {
        TestApp app = demoAsAdmin();
        long newId = app.household("E-501").id();
        Resident resident = app.resident(newId, "Lý Văn Mới");
        assertEquals(6, app.ctx.householdSearch.listAll().size());
        assertMoney("0", app.ctx.householdSearch.search("e501").get(0).totalOutstanding());
        assertTrue(app.ctx.unpaidHouseholds.list(management(app).id()).rows().stream().noneMatch(r -> r.balance().householdId() == newId));
        assertEquals(1, app.ctx.residentSearch.search("ly van moi").size());
        assertEquals(ResidentStatus.RESIDING, app.ctx.residentSearch.search("ly van moi").get(0).status());

        app.ctx.receivables.generate(management(app).id());
        assertEquals(75.5 * 7000, app.ctx.householdSearch.search("e501").get(0).totalOutstanding().doubleValue(), 0.001);
        assertTrue(app.ctx.unpaidHouseholds.list(management(app).id()).rows().stream().anyMatch(r -> r.balance().householdId() == newId));
        assertEquals(resident.id(), app.ctx.residentSearch.search("ly van moi").get(0).residentId());
    }

    // ---------- US-29: tổng quan khoản thu của hộ ----------

    @Test
    @DisplayName("Hồi quy AC-US29-01/02/03: hủy và sửa thanh toán hiện đúng ở dòng khoản thu và lịch sử của hộ; tổng quan bằng tổng nợ ở tìm hộ")
    void us29_overview_and_history_follow_cancel_and_edit() {
        TestApp app = demoAsAdmin();
        long b201 = household(app, "B-201");
        Fee service = service(app);
        Payment target = app.ctx.payments.history(b201, service.id()).stream()
                .filter(p -> p.amount().compareTo(new BigDecimal("100000")) == 0).findFirst().orElseThrow();
        app.ctx.payments.cancel(target.id(), "Nhập nhầm hộ");

        HouseholdFeeOverview overview = app.ctx.householdFees.overview(b201);
        HouseholdFeeLine line = overview.lines().stream().filter(l -> l.balance().feeId() == service.id()).findFirst().orElseThrow();
        assertEquals(CollectionStatus.PARTIAL, line.balance().status());
        assertEquals(1, line.cancelledCount());
        assertMoney("100000", line.cancelledAmount());
        assertMoney("200000", line.balance().paid());
        assertEquals(0, overview.totalRemaining().compareTo(app.ctx.householdSearch.search("B-201").get(0).totalOutstanding()));

        List<HouseholdPaymentRow> rows = app.ctx.householdFees.paymentHistory(b201);
        assertTrue(rows.stream().anyMatch(r -> r.cancellation() != null && r.payment().id() == target.id()));
        assertTrue(rows.stream().allMatch(r -> r.payment().householdId() == b201));
    }

    // ---------- US-31, US-32, US-33: chưa đóng, thống kê, đóng góp ----------

    @Test
    @DisplayName("Hồi quy AC-US31-01/02/03 x AC-US32-01: hộ chưa đóng, thống kê theo khoản thu và theo tháng cùng một số liệu sau khi nộp đủ, hủy và sửa; khoản tự nguyện không có hộ chưa đóng")
    void us31_us32_unpaid_and_statistics_agree_after_changes() {
        TestApp app = demoAsAdmin();
        Fee management = management(app);
        Fee service = service(app);
        long c301 = household(app, "C-301");
        app.ctx.payments.record(form(c301, management.id(), "770.000"));
        app.ctx.payments.record(form(c301, service.id(), "100.000"));
        Payment toCancel = app.ctx.payments.history(c301, service.id()).get(0);
        app.ctx.payments.cancel(toCancel.id(), "Nộp nhầm");
        Payment toEdit = app.ctx.payments.history(household(app, "A-102"), service.id()).get(0);
        app.ctx.payments.edit(toEdit.id(), new PaymentEditForm("90.000", "03/11/2026", PaymentMethod.CASH, "Sửa số tiền"));

        assertTrue(app.ctx.unpaidHouseholds.list(management.id()).rows().stream().noneMatch(r -> r.balance().householdId() == c301));
        assertTrue(app.ctx.unpaidHouseholds.list(service.id()).rows().stream().anyMatch(r -> r.balance().householdId() == c301));
        assertTrue(app.ctx.unpaidHouseholds.list(charity(app).id()).rows().isEmpty());

        // Cộng theo tháng bằng cộng theo khoản thu bằng tổng.
        CollectionFigures total = app.ctx.feeStatistics.total();
        BigDecimal dueByFee = ZERO;
        BigDecimal collectedByFee = ZERO;
        for (FeeCollectionStat stat : app.ctx.feeStatistics.byFee()) {
            dueByFee = dueByFee.add(stat.figures().totalDue());
            collectedByFee = collectedByFee.add(stat.figures().mandatoryCollected()).add(stat.figures().voluntaryCollected());
        }
        BigDecimal dueByMonth = ZERO;
        BigDecimal collectedByMonth = ZERO;
        for (MonthCollectionStat month : app.ctx.feeStatistics.byMonth()) {
            dueByMonth = dueByMonth.add(month.figures().totalDue());
            collectedByMonth = collectedByMonth.add(month.figures().mandatoryCollected()).add(month.figures().voluntaryCollected());
        }
        assertEquals(0, total.totalDue().compareTo(dueByFee));
        assertEquals(0, total.totalDue().compareTo(dueByMonth));
        assertEquals(0, collectedByFee.compareTo(collectedByMonth));
        BigDecimal activeSum = app.ctx.payments.history(null, null).stream().filter(Payment::isActive)
                .map(Payment::amount).reduce(ZERO, BigDecimal::add);
        assertEquals(0, activeSum.compareTo(collectedByFee), "đã thu của thống kê phải bằng tổng thanh toán còn hiệu lực");
        assertEquals(0, app.ctx.feeStatistics.forMonth(YearMonth.of(2026, 11)).figures().totalDue()
                .compareTo(app.ctx.feeStatistics.byMonth().stream().filter(m -> m.month().equals(YearMonth.of(2026, 11)))
                        .findFirst().orElseThrow().figures().totalDue()));
    }

    @Test
    @DisplayName("Hồi quy AC-US33-01/02: hộ đóng góp nhiều lần chỉ một dòng; hủy và sửa đóng góp đổi tổng của báo cáo và thống kê cùng lúc; đợt chưa ai góp có thông báo")
    void us33_contribution_report_follows_payments() {
        TestApp app = demoAsAdmin();
        Fee charity = charity(app);
        long a101 = household(app, "A-101");
        long b201 = household(app, "B-201");
        app.ctx.payments.record(form(a101, charity.id(), "50.000"));
        app.ctx.payments.record(form(b201, charity.id(), "20.000"));
        ContributionReport report = app.ctx.contributions.forFee(charity.id());
        assertMoney("320000", report.total());
        assertEquals(3, report.contributors().size());
        assertEquals(2, report.contributors().stream().filter(r -> r.apartmentNumber().equals("A-101")).mapToInt(ContributionRow::paymentCount).sum());

        Payment latest = app.ctx.payments.history(b201, charity.id()).get(0);
        app.ctx.payments.cancel(latest.id(), "Rút lại");
        assertMoney("300000", app.ctx.contributions.forFee(charity.id()).total());
        assertMoney("300000", app.ctx.feeStatistics.forFee(charity.id()).figures().voluntaryCollected());
        assertTrue(app.ctx.contributions.forFee(charity.id()).contributors().stream().noneMatch(r -> r.apartmentNumber().equals("B-201")));

        Fee empty = app.ctx.fees.create(new FeeForm("Quỹ mới", FeeType.VOLUNTARY, "Đợt 2027", null, null, "31/01/2027"));
        ContributionReport none = app.ctx.contributions.forFee(empty.id());
        assertTrue(none.contributors().isEmpty());
        assertMoney("0", none.total());
        assertFalse(none.emptyMessage() == null || none.emptyMessage().isBlank());
        assertThrows(ValidationException.class, () -> app.ctx.contributions.forFee(management(app).id()));
    }

    // ---------- US-39: hiệu năng ở quy mô vừa ----------

    @Test
    @DisplayName("Hồi quy AC-US39-01/02 (khói, KHÔNG thay bài đo 500 hộ): 80 hộ với nhân khẩu và thanh toán thì các màn hình tìm, thống kê trả kết quả đúng số lượng trong vài giây")
    void us39_medium_size_smoke() {
        TestApp app = demoAsAdmin();
        for (int i = 0; i < 80; i++) {
            long id = app.ctx.households.create(new HouseholdForm("Z-" + (100 + i), "Chủ Hộ Số " + i, "60", "090000" + (1000 + i))).id();
            app.ctx.movements.recordArrival(id, TestApp.residentForm("Cư Dân " + i), new MovementForm(MovementType.ARRIVE, "01/11/2026", null));
        }
        app.ctx.receivables.generate(management(app).id());
        long started = System.nanoTime();
        assertEquals(85, app.ctx.householdSearch.listAll().size());
        assertEquals(80, app.ctx.householdSearch.search("Z-").size());
        assertTrue(app.ctx.residentSearch.search("cu dan").size() >= 80);
        assertEquals(85, app.ctx.unpaidHouseholds.list(management(app).id()).rows().size());
        assertTrue(app.ctx.feeStatistics.byFee().size() >= 5);
        assertTrue((System.nanoTime() - started) / 1_000_000 < 10_000, "các thao tác tìm và thống kê phải xong trong vài giây");
    }

    // ---------- US-40: chữ tiếng Việt, tiền và ngày ----------

    @Test
    @DisplayName("Hồi quy AC-US40: thông báo lỗi các màn hình mới bằng tiếng Việt, không lộ mã kỹ thuật hay SQL; tiền theo Money.format, ngày dd/MM/yyyy; nhãn các kiểu liệt kê không là mã")
    void us40_vietnamese_messages_money_and_dates() {
        TestApp app = demoAsAdmin();
        long a102 = household(app, "A-102");
        long paymentId = app.ctx.payments.record(form(a102, service(app).id(), "25.000")).payment().id();

        List<Supplier<Object>> failing = new ArrayList<>();
        failing.add(() -> app.ctx.payments.record(form(a102, service(app).id(), "999.999.999")));
        failing.add(() -> app.ctx.payments.cancel(paymentId, " "));
        failing.add(() -> app.ctx.payments.edit(paymentId, new PaymentEditForm("abc", "31/02/2026", null, "")));
        failing.add(() -> app.ctx.households.create(TestApp.householdForm("a-102")));
        failing.add(() -> app.ctx.accounts.create("admin", "Trùng", Role.ADMIN, "MatKhau#Trung123"));
        failing.add(() -> app.ctx.fees.create(new FeeForm("Phí quản lý", FeeType.MANDATORY, "11/2026", FeeCalcBasis.PER_M2, "7.000", "30/11/2026")));
        failing.add(() -> app.ctx.contributions.forFee(management(app).id()));
        failing.add(() -> app.ctx.householdFees.overview(987654321L));
        failing.add(() -> app.ctx.backups.preview(dir.resolve("khong-co.bmbak")));
        failing.add(() -> app.ctx.backups.restore(dir.resolve("khong-co.bmbak"), false));
        for (Supplier<Object> call : failing) {
            RuntimeException e = assertThrows(RuntimeException.class, call::get);
            String message = e.getMessage();
            if (e instanceof ValidationException v) {
                message = String.join(" ", v.fieldErrors().values());
            }
            assertNotNullOrBlank(message);
            for (String technical : List.of("Exception", "SQL", "VND_HALF_UP", "null", "java.", "ORA-", "constraint")) {
                assertFalse(message.contains(technical), "thông báo lộ \"" + technical + "\": " + message);
            }
            assertTrue(message.chars().anyMatch(ch -> ch > 127), "thông báo phải bằng tiếng Việt có dấu: " + message);
        }

        assertEquals("1.234.567 đ", Money.format(new BigDecimal("1234567")));
        assertEquals("0 đ", Money.format(BigDecimal.ZERO));
        String receipt = app.ctx.payments.receipt(paymentId).text();
        assertTrue(receipt.contains("25.000 đ"), receipt);
        assertTrue(receipt.contains("03/11/2026"), receipt);
        assertFalse(receipt.contains("2026-11-03"), "ngày trên biên lai không được ở dạng ISO");
        assertFalse(app.ctx.receivables.explain(app.ctx.receivables.find(a102, management(app).id()).orElseThrow().id()).text().contains("VND_HALF_UP"));

        for (Object[] labels : new Object[][] {Role.values(), FeeType.values(), FeeCalcBasis.values(), PaymentMethod.values(), CollectionStatus.values(),
                ResidentStatus.values(), MovementType.values(), PeriodType.values(), AccountStatus.values(), vn.bluemoon.model.PaymentRecordStatus.values(),
                vn.bluemoon.model.FeeStatus.values(), vn.bluemoon.model.PeriodStatus.values(), Gender.values()}) {
            for (Object value : labels) {
                assertFalse(value.toString().contains("_"), "nhãn còn là mã: " + value);
                assertNotEquals(((Enum<?>) value).name(), value.toString(), "nhãn trùng mã: " + value);
            }
        }
    }

    private static void assertNotNullOrBlank(String message) {
        assertTrue(message != null && !message.isBlank(), "thông báo không được rỗng");
    }
    // <<< [S3-T37] kết thúc
}
