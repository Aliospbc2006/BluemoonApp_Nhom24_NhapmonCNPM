package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.bluemoon.service.PaymentTestData.assertMoney;
import static vn.bluemoon.service.PaymentTestData.charity;
import static vn.bluemoon.service.PaymentTestData.household;
import static vn.bluemoon.service.PaymentTestData.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeType;
import vn.bluemoon.model.Payment;
import vn.bluemoon.model.PaymentMethod;

/**
 * [S3-T18] Test AC-US33-01..02: thống kê đợt đóng góp tự nguyện, tổng số tiền và các hộ đã đóng góp (logic ở [S3-T16], màn hình ở [S3-T17]).
 * Chạy ở tầng service trên bộ dữ liệu trình diễn (xem {@link PaymentTestData}): "Quỹ từ thiện - Đợt Tết 2027", A-101 đóng góp 200.000 và B-202 đóng góp 50.000
 * (cùng ngày 02/11/2026), ba hộ còn lại chưa đóng góp. Thủ quỹ đã đăng nhập. Giao diện Swing không được test tự động.
 */
class ContributionStatisticsTest {

    // >>> [S3-T18] bắt đầu: test AC-US33-01..02 (tổng và danh sách hộ đóng góp, hộ chưa đóng góp không có và không bị coi là nợ) trên bộ dữ liệu trình diễn
    private static final LocalDate DEMO_DAY = LocalDate.of(2026, 11, 2);

    private static ContributionRow rowOf(ContributionReport report, String apartment) {
        List<ContributionRow> found = report.contributors().stream().filter(r -> r.apartmentNumber().equals(apartment)).toList();
        assertEquals(1, found.size(), "Mong đợi đúng một dòng cho " + apartment + " nhưng là " + found.size());
        return found.get(0);
    }

    private static List<String> apartments(ContributionReport report) {
        return report.contributors().stream().map(ContributionRow::apartmentNumber).toList();
    }

    /** Quản trị tạo một đợt tự nguyện mới rồi đăng nhập lại bằng thủ quỹ (thủ quỹ không được tạo khoản thu). */
    private static Fee createVoluntary(TestApp app, String name, String period) {
        app.loginAdmin();
        Fee fee = app.ctx.fees.create(FeeTestData.voluntary(name, period));
        app.ctx.auth.login(PaymentTestData.TREASURER, PaymentTestData.TREASURER_PASSWORD);
        return fee;
    }

    @Test
    @DisplayName("AC-US33-01: đợt có đóng góp hiện tổng số tiền và danh sách các hộ đóng góp cùng số tiền và ngày của họ")
    void ac_us33_01_shows_total_and_contributing_households() {
        TestApp app = PaymentTestData.demo();
        ContributionReport report = app.ctx.contributions.forFee(charity(app).id());

        assertEquals(charity(app).id(), report.fee().id());
        assertMoney("250000", report.total());
        assertEquals("250.000 đ", Money.format(report.total()));
        assertEquals(List.of("A-101", "B-202"), apartments(report));
        assertEquals(2, report.contributorCount());
        assertFalse(report.isEmpty());
        assertNull(report.emptyMessage());

        ContributionRow a101 = rowOf(report, "A-101");
        assertMoney("200000", a101.total());
        assertEquals(1, a101.paymentCount());
        assertFalse(a101.hasMultiplePayments());
        assertEquals(DEMO_DAY, a101.firstPaidOn());
        assertEquals(DEMO_DAY, a101.lastPaidOn());
        assertEquals(household(app, "A-101"), a101.householdId());
        assertEquals("Nguyễn Văn Mẫu", a101.ownerName());

        ContributionRow b202 = rowOf(report, "B-202");
        assertMoney("50000", b202.total());
        assertEquals("Phạm Thị Ví Dụ", b202.ownerName());
        assertEquals(DEMO_DAY, b202.lastPaidOn());
    }

    @Test
    @DisplayName("AC-US33-01: hộ đóng góp nhiều lần chỉ có một dòng với tổng các lần, số lần, ngày đầu và ngày gần nhất")
    void ac_us33_01_household_with_several_contributions_has_one_summed_row() {
        TestApp app = PaymentTestData.demo();
        long fee = charity(app).id();
        app.ctx.payments.record(new PaymentForm(household(app, "A-101"), fee, "30.000", "03/11/2026", PaymentMethod.BANK_TRANSFER));

        ContributionReport report = app.ctx.contributions.forFee(fee);
        assertEquals(List.of("A-101", "B-202"), apartments(report));  // vẫn hai hộ
        ContributionRow a101 = rowOf(report, "A-101");
        assertMoney("230000", a101.total());
        assertEquals(2, a101.paymentCount());
        assertTrue(a101.hasMultiplePayments());
        assertEquals(DEMO_DAY, a101.firstPaidOn());
        assertEquals(LocalDate.of(2026, 11, 3), a101.lastPaidOn());
        assertMoney("280000", report.total());
    }

    @Test
    @DisplayName("AC-US33-01: thanh toán đã hủy không tính; thanh toán đã sửa tính theo số tiền hiện hành; hủy hết thì hộ rời khỏi danh sách")
    void ac_us33_01_cancelled_not_counted_and_edited_uses_current_amount() {
        TestApp app = PaymentTestData.demo();
        long fee = charity(app).id();
        long a101 = household(app, "A-101");
        long b202 = household(app, "B-202");

        Payment b202Payment = app.ctx.payments.history(b202, fee).get(0);
        app.ctx.payments.cancel(b202Payment.id(), "Ghi nhầm hộ");
        ContributionReport afterCancel = app.ctx.contributions.forFee(fee);
        assertEquals(List.of("A-101"), apartments(afterCancel));
        assertMoney("200000", afterCancel.total());

        Payment a101Payment = app.ctx.payments.history(a101, fee).get(0);
        app.ctx.payments.edit(a101Payment.id(), new PaymentEditForm("220000", "02/11/2026", PaymentMethod.CASH, "Sửa số tiền theo biên lai"));
        ContributionReport afterEdit = app.ctx.contributions.forFee(fee);
        assertMoney("220000", rowOf(afterEdit, "A-101").total());
        assertMoney("220000", afterEdit.total());

        app.ctx.payments.cancel(a101Payment.id(), "Hộ xin rút đóng góp");
        ContributionReport none = app.ctx.contributions.forFee(fee);
        assertTrue(none.isEmpty());
        assertMoney("0", none.total());
        assertEquals(ContributionStatisticsService.noContributionMessage(charity(app)), none.emptyMessage());
    }

    @Test
    @DisplayName("AC-US33-01: số liệu trùng danh sách thanh toán, số dư đóng góp của PaymentService và thống kê thu phí của US-32")
    void ac_us33_01_matches_payment_list_and_fee_statistics() {
        TestApp app = PaymentTestData.demo();
        long fee = charity(app).id();
        ContributionReport report = app.ctx.contributions.forFee(fee);

        BigDecimal listed = app.ctx.payments.history(null, fee).stream().filter(Payment::isActive).map(Payment::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertMoney(listed.toPlainString(), report.total());
        for (ContributionRow row : report.contributors()) {
            assertMoney(app.ctx.payments.balanceOf(row.householdId(), fee).orElseThrow().paid().toPlainString(), row.total());
        }
        FeeCollectionStat stat = app.ctx.feeStatistics.forFee(fee);
        assertMoney(stat.figures().voluntaryCollected().toPlainString(), report.total());
        assertEquals(stat.figures().contributionCount(), report.contributorCount());
    }

    @Test
    @DisplayName("AC-US33-02: hộ chưa đóng góp không có trong danh sách và không bị đánh dấu là còn nợ")
    void ac_us33_02_household_without_contribution_is_absent_and_not_in_debt() {
        TestApp app = PaymentTestData.demo();
        Fee charity = charity(app);
        ContributionReport report = app.ctx.contributions.forFee(charity.id());

        for (String apartment : List.of("A-102", "B-201", "C-301")) {
            assertFalse(apartments(report).contains(apartment), apartment + " chưa đóng góp nên không được có trong danh sách");
            long id = household(app, apartment);
            assertTrue(app.ctx.payments.history(id, charity.id()).isEmpty());
            assertFalse(app.ctx.payments.outstandingDues(charity.id()).stream().anyMatch(b -> b.householdId() == id),
                    apartment + " không được là hộ còn nợ của đợt tự nguyện");
        }
        // Không khoản nợ nào của đợt tự nguyện: danh sách nợ và hộ chưa đóng đều rỗng
        assertTrue(app.ctx.payments.outstandingDues(charity.id()).isEmpty());
        assertTrue(app.ctx.unpaidHouseholds.list(charity.id()).isEmpty());
        // Tổng nợ của A-102 và C-301 chỉ gồm khoản bắt buộc (Phí dịch vụ còn 225.000 đ và 550.000 đ), không có thêm số nào từ đợt tự nguyện
        assertMoney("225000", app.ctx.payments.totalOutstanding(household(app, "A-102")));
        assertMoney("550000", app.ctx.payments.totalOutstanding(household(app, "C-301")));
    }

    @Test
    @DisplayName("AC-US33-02: đợt chưa có ai đóng góp có danh sách rỗng, tổng 0 đ và thông báo, không hộ nào bị coi là nợ")
    void ac_us33_02_period_without_contributions_is_empty_not_error() {
        TestApp app = PaymentTestData.demo();
        Fee fee = createVoluntary(app, "Quỹ khuyến học", "Đợt hè 2027");
        ContributionReport report = app.ctx.contributions.forFee(fee.id());

        assertTrue(report.isEmpty());
        assertEquals(0, report.contributorCount());
        assertMoney("0", report.total());
        assertEquals(ContributionStatisticsService.noContributionMessage(fee), report.emptyMessage());
        assertTrue(report.emptyMessage().contains("chưa có khoản đóng góp nào"), report.emptyMessage());
        assertTrue(app.ctx.payments.outstandingDues(fee.id()).isEmpty());
        assertTrue(app.ctx.unpaidHouseholds.list(fee.id()).isEmpty());
    }

    @Test
    @DisplayName("Danh sách đợt: chỉ đợt tự nguyện, kèm tổng và số hộ; đợt chưa có đóng góp có số 0; tổng các đợt bằng tổng đóng góp của thống kê")
    void periods_lists_only_voluntary_with_totals() {
        TestApp app = PaymentTestData.demo();
        Fee quiet = createVoluntary(app, "Quỹ khuyến học", "Đợt hè 2027");

        List<ContributionSummary> periods = app.ctx.contributions.periods();
        assertEquals(2, periods.size());
        for (ContributionSummary s : periods) {
            assertEquals(FeeType.VOLUNTARY, s.fee().type());
        }
        ContributionSummary tet = periods.stream().filter(s -> s.fee().id() == charity(app).id()).findFirst().orElseThrow();
        assertMoney("250000", tet.total());
        assertEquals(2, tet.contributorCount());
        assertEquals(2, tet.paymentCount());
        assertFalse(tet.isEmpty());
        ContributionSummary empty = periods.stream().filter(s -> s.fee().id() == quiet.id()).findFirst().orElseThrow();
        assertMoney("0", empty.total());
        assertTrue(empty.isEmpty());
        assertEquals(0, empty.paymentCount());

        BigDecimal sum = periods.stream().map(ContributionSummary::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertMoney(app.ctx.feeStatistics.total().voluntaryCollected().toPlainString(), sum);
    }

    @Test
    @DisplayName("Chưa có đợt tự nguyện nào: danh sách đợt rỗng, không lỗi")
    void periods_empty_when_no_voluntary_fee() {
        TestApp app = TestApp.create();
        app.loginAdmin();
        assertTrue(app.ctx.contributions.periods().isEmpty());
    }

    @Test
    @DisplayName("Quyền và lỗi: chưa đăng nhập bị từ chối; khoản thu không tồn tại báo không tìm thấy; khoản bắt buộc bị từ chối kèm hướng dẫn; Quản trị cũng xem được")
    void access_requires_login_and_voluntary_fee() {
        TestApp anonymous = TestApp.create();
        assertThrows(AuthenticationRequiredException.class, () -> anonymous.ctx.contributions.periods());
        assertThrows(AuthenticationRequiredException.class, () -> anonymous.ctx.contributions.forFee(1));

        TestApp app = PaymentTestData.demo();
        NotFoundException missing = assertThrows(NotFoundException.class, () -> app.ctx.contributions.forFee(999_999));
        assertEquals("Không tìm thấy khoản thu.", missing.getMessage());
        ValidationException mandatory = assertThrows(ValidationException.class, () -> app.ctx.contributions.forFee(service(app).id()));
        assertTrue(mandatory.getMessage().contains("khoản bắt buộc"), mandatory.getMessage());
        assertTrue(PermissionMatrix.allows(vn.bluemoon.model.Role.TREASURER, Permission.REPORT_VIEW));

        app.loginAdmin();
        assertMoney("250000", app.ctx.contributions.forFee(charity(app).id()).total());
        assertEquals(1, app.ctx.contributions.periods().size());
    }
    // <<< [S3-T18] kết thúc
}
