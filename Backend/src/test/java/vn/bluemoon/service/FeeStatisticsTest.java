package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.bluemoon.service.PaymentTestData.assertMoney;
import static vn.bluemoon.service.PaymentTestData.charity;
import static vn.bluemoon.service.PaymentTestData.form;
import static vn.bluemoon.service.PaymentTestData.household;
import static vn.bluemoon.service.PaymentTestData.management;
import static vn.bluemoon.service.PaymentTestData.service;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.Payment;
import vn.bluemoon.model.PaymentMethod;
import vn.bluemoon.model.Role;

/**
 * [S3-T15] Test AC-US32-01..03: thống kê thu phí theo khoản thu và theo tháng (logic ở [S3-T12], màn hình ở [S3-T13], đối chiếu với danh sách thanh toán ở [S3-T14]).
 * Chạy ở tầng service trên bộ dữ liệu trình diễn (xem {@link PaymentTestData}); giao diện Swing không được test tự động.
 */
class FeeStatisticsTest {

    // >>> [S3-T15] bắt đầu: test AC-US32-01..03 (số liệu theo khoản thu và tháng, thanh toán đã hủy / đã sửa, kỳ không có dữ liệu) và quyền REPORT_VIEW
    private static FeeCollectionStat statOf(TestApp app, Fee fee) {
        return app.ctx.feeStatistics.byFee().stream().filter(s -> s.fee().id() == fee.id()).findFirst().orElseThrow();
    }

    private static MonthCollectionStat monthOf(TestApp app, String label) {
        List<MonthCollectionStat> found = app.ctx.feeStatistics.byMonth().stream().filter(m -> m.label().equals(label)).toList();
        assertEquals(1, found.size(), "Mong đợi đúng một dòng tháng " + label + " nhưng là " + found.size());
        return found.get(0);
    }

    /** Tạo khoản thu bắt buộc "Phí dịch vụ 12/2026" (7.000 đ/m²) bằng quản trị, sinh khoản phải thu rồi đăng nhập lại bằng thủ quỹ. */
    private static Fee december(TestApp app) {
        app.loginAdmin();
        Fee fee = app.ctx.fees.create(FeeTestData.mandatory("Phí dịch vụ", "12/2026"));
        app.ctx.receivables.generate(fee.id());
        app.ctx.auth.login(PaymentTestData.TREASURER, PaymentTestData.TREASURER_PASSWORD);
        return fee;
    }

    @Test
    @DisplayName("AC-US32-01: một khoản thu và kỳ cho tổng phải thu, đã thu, còn lại và số hộ đã đóng / đóng một phần / chưa đóng")
    void ac_us32_01_fee_shows_due_collected_remaining_and_household_counts() {
        TestApp app = PaymentTestData.demo();
        CollectionFigures f = statOf(app, service(app)).figures();  // Phí dịch vụ 11/2026: 5 hộ

        assertMoney("1981250", f.totalDue());  // 362.500 + 325.000 + 450.000 + 293.750 + 550.000
        assertMoney("762500", f.totalCollected());  // 362.500 + 100.000 + 200.000 + 100.000
        assertMoney("762500", f.mandatoryCollected());
        assertMoney("0", f.voluntaryCollected());
        assertMoney("1218750", f.totalRemaining());
        assertEquals(5, f.receivableCount());
        assertEquals(1, f.paidCount());  // A-101
        assertEquals(2, f.partialCount());  // A-102, B-201
        assertEquals(2, f.unpaidCount());  // B-202, C-301
        assertEquals(4, f.owingCount());
        assertEquals("1.218.750 đ", Money.format(f.totalRemaining()));
        assertFalse(statOf(app, service(app)).voluntary());
        assertEquals(YearMonth.of(2026, 11), statOf(app, service(app)).month());

        // còn lại của thống kê = tổng danh sách hộ chưa đóng = tổng nợ dùng chung của PaymentService
        assertMoney(app.ctx.unpaidHouseholds.list(service(app).id()).totalRemaining().toPlainString(), f.totalRemaining());
        assertEquals(app.ctx.unpaidHouseholds.list(service(app).id()).rows().size(), f.owingCount());
        assertMoney(f.totalDue().subtract(f.mandatoryCollected()).toPlainString(), f.totalRemaining());
        assertEquals(f, app.ctx.feeStatistics.forFee(service(app).id()).figures(), "forFee phải cho cùng số liệu với byFee");
    }

    @Test
    @DisplayName("AC-US32-01: khoản tự nguyện chỉ có số đã thu và số lượt đóng góp; tổng cộng và theo tháng gồm cả đóng góp")
    void ac_us32_01_voluntary_fee_has_only_collected_and_totals_include_it() {
        TestApp app = PaymentTestData.demo();
        FeeCollectionStat stat = statOf(app, charity(app));
        assertTrue(stat.voluntary());
        assertNull(stat.month(), "Kỳ \"Đợt Tết 2027\" không theo tháng");
        assertMoney("250000", stat.figures().totalCollected());  // A-101 200.000 + B-202 50.000
        assertMoney("250000", stat.figures().voluntaryCollected());
        assertEquals(2, stat.figures().contributionCount());
        assertMoney("0", stat.figures().totalDue());
        assertMoney("0", stat.figures().totalRemaining());
        assertEquals(0, stat.figures().receivableCount(), "Hộ chưa đóng góp không bị tính là chưa đóng");

        CollectionFigures total = app.ctx.feeStatistics.total();
        assertMoney("1981250", total.totalDue());
        assertMoney("1012500", total.totalCollected());  // 762.500 bắt buộc + 250.000 tự nguyện
        assertMoney("250000", total.voluntaryCollected());
        assertMoney("1218750", total.totalRemaining());
    }

    @Test
    @DisplayName("AC-US32-01: thống kê theo tháng cộng các khoản thu cùng kỳ tháng, tháng mới nhất trước, kỳ không theo tháng ở cuối")
    void ac_us32_01_by_month_groups_fees_of_the_same_month() {
        TestApp app = PaymentTestData.demoWithManagementReceivables();
        Fee december = december(app);
        app.ctx.payments.record(form(household(app, "A-101"), december.id(), "507500"));  // A-101 đóng đủ kỳ 12/2026

        List<MonthCollectionStat> months = app.ctx.feeStatistics.byMonth();
        assertEquals(List.of("12/2026", "11/2026", "10/2026", MonthCollectionStat.OTHER_LABEL),
                months.stream().map(MonthCollectionStat::label).toList());

        MonthCollectionStat nov = monthOf(app, "11/2026");  // Phí quản lý + Phí dịch vụ + Phí gửi xe
        assertEquals(3, nov.feeCount());
        assertMoney("4755000", nov.figures().totalDue());  // 2.773.750 (quản lý) + 1.981.250 (dịch vụ), phí gửi xe chưa sinh
        assertMoney("762500", nov.figures().totalCollected());
        assertMoney("3992500", nov.figures().totalRemaining());
        assertEquals(10, nov.figures().receivableCount());

        MonthCollectionStat dec = monthOf(app, "12/2026");
        assertEquals(1, dec.feeCount());
        assertMoney("2773750", dec.figures().totalDue());
        assertMoney("507500", dec.figures().totalCollected());
        assertMoney("2266250", dec.figures().totalRemaining());
        assertEquals(1, dec.figures().paidCount());
        assertEquals(4, dec.figures().unpaidCount());

        MonthCollectionStat other = monthOf(app, MonthCollectionStat.OTHER_LABEL);
        assertNull(other.month());
        assertMoney("250000", other.figures().totalCollected());  // Quỹ từ thiện Đợt Tết 2027
        assertMoney("0", other.figures().totalDue());

        assertEquals(nov.figures(), app.ctx.feeStatistics.forMonth(YearMonth.of(2026, 11)).figures());
        assertEquals(YearMonth.of(2026, 12), dec.month());
    }

    @Test
    @DisplayName("AC-US32-02: tổng đã thu bằng tổng thanh toán còn hiệu lực; thanh toán đã hủy không tính, thanh toán đã sửa tính theo giá trị hiện hành")
    void ac_us32_02_collected_excludes_cancelled_and_uses_edited_amount() {
        TestApp app = PaymentTestData.demo();
        long serviceId = service(app).id();

        // hủy thanh toán đủ của A-101 (362.500): hộ quay về Chưa đóng, tổng đã thu giảm đúng số đó
        app.ctx.payments.cancel(app.ctx.payments.history(household(app, "A-101"), serviceId).get(0).id(), "Ghi nhầm hộ");
        CollectionFigures afterCancel = statOf(app, service(app)).figures();
        assertMoney("400000", afterCancel.totalCollected());  // 100.000 + 200.000 + 100.000
        assertMoney("1581250", afterCancel.totalRemaining());
        assertEquals(0, afterCancel.paidCount());
        assertEquals(3, afterCancel.unpaidCount());  // A-101, B-202, C-301
        assertEquals(2, afterCancel.partialCount());

        // sửa thanh toán mới nhất của B-201 từ 100.000 lên 120.000: dùng 120.000
        long latest = app.ctx.payments.history(household(app, "B-201"), serviceId).get(0).id();
        app.ctx.payments.edit(latest, new PaymentEditForm("120000", "02/11/2026", PaymentMethod.CASH, "Sửa số tiền theo biên lai"));
        CollectionFigures afterEdit = statOf(app, service(app)).figures();
        assertMoney("420000", afterEdit.totalCollected());
        assertMoney("1561250", afterEdit.totalRemaining());

        // hủy đóng góp tự nguyện 200.000 của A-101: số đã thu tự nguyện còn 50.000, chỉ còn một lượt đóng góp
        long donation = app.ctx.payments.history(household(app, "A-101"), charity(app).id()).get(0).id();
        app.ctx.payments.cancel(donation, "Đóng góp ghi nhầm");
        CollectionFigures charityFigures = statOf(app, charity(app)).figures();
        assertMoney("50000", charityFigures.totalCollected());
        assertEquals(1, charityFigures.contributionCount());

        // tổng cộng = tổng mọi thanh toán còn hiệu lực trong danh sách thanh toán
        BigDecimal listed = app.ctx.payments.history(null, null).stream().filter(Payment::isActive)
                .map(Payment::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertMoney(listed.toPlainString(), app.ctx.feeStatistics.total().totalCollected());
        assertMoney("470000", app.ctx.feeStatistics.total().totalCollected());  // 420.000 + 50.000
    }

    @Test
    @DisplayName("AC-US32-03: kỳ / khoản thu chưa có dữ liệu cho giá trị 0, không báo lỗi")
    void ac_us32_03_period_without_data_shows_zero_values() {
        TestApp app = PaymentTestData.demo();
        // khoản thu bắt buộc chưa sinh khoản phải thu (Phí quản lý 11/2026) và khoản thu đã ngừng áp dụng (Phí quản lý 10/2026)
        for (Fee fee : List.of(management(app), PaymentTestData.fee(app, "Phí quản lý", "10/2026"), PaymentTestData.fee(app, "Phí gửi xe", "11/2026"))) {
            CollectionFigures f = app.ctx.feeStatistics.forFee(fee.id()).figures();
            assertMoney("0", f.totalDue());
            assertMoney("0", f.totalCollected());
            assertMoney("0", f.totalRemaining());
            assertEquals(0, f.receivableCount());
            assertEquals(0, f.paidCount() + f.partialCount() + f.unpaidCount());
            assertEquals(CollectionFigures.ZERO, f, fee.name() + " " + fee.period());
        }
        // tháng chưa có khoản thu nào
        MonthCollectionStat none = app.ctx.feeStatistics.forMonth(YearMonth.of(2027, 5));
        assertEquals(0, none.feeCount());
        assertEquals(CollectionFigures.ZERO, none.figures());
        assertEquals("05/2027", none.label());
        assertEquals("0 đ", Money.format(none.figures().totalCollected()));
    }

    @Test
    @DisplayName("AC-US32-03: hệ thống chưa có khoản thu nào cho danh sách rỗng và mọi số tổng bằng 0, không báo lỗi")
    void ac_us32_03_empty_system_shows_zero() {
        TestApp app = TestApp.create();
        app.loginAdmin();
        assertTrue(app.ctx.feeStatistics.byFee().isEmpty());
        assertTrue(app.ctx.feeStatistics.byMonth().isEmpty());
        assertEquals(CollectionFigures.ZERO, app.ctx.feeStatistics.total());
        assertEquals(CollectionFigures.ZERO, app.ctx.feeStatistics.forMonth(YearMonth.of(2026, 11)).figures());
    }

    @Test
    @DisplayName("Quyền: cần đăng nhập và quyền REPORT_VIEW (Quản trị và Thủ quỹ); khoản thu không tồn tại báo không tìm thấy")
    void access_requires_login_and_report_view() {
        TestApp anonymous = TestApp.create();
        assertThrows(AuthenticationRequiredException.class, () -> anonymous.ctx.feeStatistics.byFee());
        assertThrows(AuthenticationRequiredException.class, () -> anonymous.ctx.feeStatistics.byMonth());
        assertThrows(AuthenticationRequiredException.class, () -> anonymous.ctx.feeStatistics.total());
        assertThrows(AuthenticationRequiredException.class, () -> anonymous.ctx.feeStatistics.forMonth(YearMonth.of(2026, 11)));

        assertTrue(PermissionMatrix.allows(Role.ADMIN, Permission.REPORT_VIEW));
        assertTrue(PermissionMatrix.allows(Role.TREASURER, Permission.REPORT_VIEW));
        assertEquals("Xem thống kê thu phí", Permission.REPORT_VIEW.label());

        TestApp app = PaymentTestData.demo();  // thủ quỹ
        assertEquals(5, app.ctx.feeStatistics.byFee().size());
        NotFoundException missing = assertThrows(NotFoundException.class, () -> app.ctx.feeStatistics.forFee(999_999));
        assertEquals("Không tìm thấy khoản thu.", missing.getMessage());
        app.loginAdmin();
        assertEquals(5, app.ctx.feeStatistics.byFee().size());
    }

    @Test
    @DisplayName("Kỳ của khoản thu được hiểu là tháng khi có dạng MM/yyyy (tháng 1 đến 12); kỳ khác không theo tháng")
    void month_of_period() {
        assertEquals(YearMonth.of(2026, 11), FeeStatisticsService.monthOf("11/2026"));
        assertEquals(YearMonth.of(2026, 1), FeeStatisticsService.monthOf("1/2026"));
        assertEquals(YearMonth.of(2026, 1), FeeStatisticsService.monthOf(" 01 / 2026 "));
        assertNull(FeeStatisticsService.monthOf("13/2026"));
        assertNull(FeeStatisticsService.monthOf("0/2026"));
        assertNull(FeeStatisticsService.monthOf("Quý 4/2026"));
        assertNull(FeeStatisticsService.monthOf("Đợt Tết 2027"));
        assertNull(FeeStatisticsService.monthOf(null));
    }
    // <<< [S3-T15] kết thúc
}
