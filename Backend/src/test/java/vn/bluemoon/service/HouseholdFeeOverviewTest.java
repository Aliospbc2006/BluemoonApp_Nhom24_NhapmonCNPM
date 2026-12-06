package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.bluemoon.service.PaymentTestData.assertMoney;
import static vn.bluemoon.service.PaymentTestData.charity;
import static vn.bluemoon.service.PaymentTestData.form;
import static vn.bluemoon.service.PaymentTestData.household;
import static vn.bluemoon.service.PaymentTestData.management;
import static vn.bluemoon.service.PaymentTestData.service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.model.CollectionStatus;
import vn.bluemoon.model.PaymentMethod;

/**
 * [S3-T08] Test AC-US29-01..03: xem khoản thu và lịch sử thanh toán của một hộ (logic ở [S3-T05], hiển thị ở [S3-T06] và [S3-T07]).
 * Chạy ở tầng service trên bộ dữ liệu trình diễn (xem {@link PaymentTestData}); giao diện Swing không được test tự động.
 */
class HouseholdFeeOverviewTest {

    // >>> [S3-T08] bắt đầu: test AC-US29-01..03 (tổng quan khoản thu, lịch sử thanh toán, thanh toán đã hủy) trên bộ dữ liệu trình diễn, thủ quỹ đã đăng nhập
    private static HouseholdFeeLine lineOf(HouseholdFeeOverview overview, String feeName) {
        List<HouseholdFeeLine> found = overview.lines().stream().filter(l -> l.feeName().equals(feeName)).toList();
        assertEquals(1, found.size(), "Mong đợi đúng một dòng \"" + feeName + "\" nhưng là " + found.size());
        return found.get(0);
    }

    private static HouseholdFeeOverview overview(TestApp app, String apartment) {
        return app.ctx.householdFees.overview(household(app, apartment));
    }

    private static void cancelFirst(TestApp app, String apartment, long feeId, String reason) {
        long paymentId = app.ctx.payments.history(household(app, apartment), feeId).get(0).id();
        app.ctx.payments.cancel(paymentId, reason);
    }

    @Test
    @DisplayName("AC-US29-01: mỗi khoản thu hiển thị phải đóng, đã nộp, còn lại và trạng thái (Đã đóng / Đóng một phần / Chưa đóng)")
    void ac_us29_01_each_fee_shows_due_paid_remaining_and_status() {
        TestApp app = PaymentTestData.demo();

        HouseholdFeeLine paid = lineOf(overview(app, "A-101"), "Phí dịch vụ");  // 362.500, đã nộp đủ
        assertMoney("362500", paid.amountDue());
        assertMoney("362500", paid.paid());
        assertMoney("0", paid.remaining());
        assertEquals(CollectionStatus.PAID, paid.balance().status());
        assertEquals("Đã đóng", paid.statusLabel());
        assertEquals("11/2026", paid.period());

        HouseholdFeeLine partial = lineOf(overview(app, "A-102"), "Phí dịch vụ");  // 325.000, đã nộp 100.000
        assertMoney("325000", partial.amountDue());
        assertMoney("100000", partial.paid());
        assertMoney("225000", partial.remaining());
        assertEquals("Đóng một phần", partial.statusLabel());
        assertEquals("225.000 đ", Money.format(partial.remaining()));

        HouseholdFeeLine twoPayments = lineOf(overview(app, "B-201"), "Phí dịch vụ");  // 450.000, đã nộp 200.000 + 100.000
        assertMoney("450000", twoPayments.amountDue());
        assertMoney("300000", twoPayments.paid());
        assertMoney("150000", twoPayments.remaining());
        assertEquals("Đóng một phần", twoPayments.statusLabel());
        assertEquals(2, twoPayments.balance().paymentCount());

        HouseholdFeeLine unpaid = lineOf(overview(app, "B-202"), "Phí dịch vụ");  // 293.750, chưa nộp
        assertMoney("293750", unpaid.amountDue());
        assertMoney("0", unpaid.paid());
        assertMoney("293750", unpaid.remaining());
        assertEquals("Chưa đóng", unpaid.statusLabel());

        assertEquals("Chưa đóng", lineOf(overview(app, "C-301"), "Phí dịch vụ").statusLabel());
    }

    @Test
    @DisplayName("AC-US29-01: mỗi khoản thu và kỳ là một dòng riêng, có tổng các khoản bắt buộc; khoản tự nguyện chỉ có số đã đóng góp")
    void ac_us29_01_each_fee_period_is_a_line_with_totals_and_voluntary_line() {
        TestApp app = PaymentTestData.demoWithManagementReceivables();
        long b201 = household(app, "B-201");
        app.ctx.payments.record(form(b201, management(app).id(), "100000"));  // phí quản lý B-201: 630.000, nộp một phần

        HouseholdFeeOverview overview = overview(app, "B-201");
        assertEquals("B-201", overview.household().apartmentNumber());
        assertEquals(List.of("Phí dịch vụ", "Phí quản lý", "Quỹ từ thiện"), overview.lines().stream().map(HouseholdFeeLine::feeName).toList());
        HouseholdFeeLine managementLine = lineOf(overview, "Phí quản lý");
        assertMoney("630000", managementLine.amountDue());
        assertMoney("100000", managementLine.paid());
        assertMoney("530000", managementLine.remaining());
        assertEquals("Đóng một phần", managementLine.statusLabel());

        // tổng chỉ gồm khoản bắt buộc: phải đóng 450.000 + 630.000, đã nộp 300.000 + 100.000, còn lại 150.000 + 530.000
        assertMoney("1080000", overview.totalDue());
        assertMoney("400000", overview.totalPaid());
        assertMoney("680000", overview.totalRemaining());
        assertMoney("0", overview.totalVoluntary());

        HouseholdFeeLine charityLine = lineOf(overview, "Quỹ từ thiện");  // B-201 chưa đóng góp
        assertTrue(charityLine.voluntary());
        assertNull(charityLine.amountDue());
        assertNull(charityLine.remaining());
        assertMoney("0", charityLine.paid());
        assertEquals(HouseholdFeeLine.VOLUNTARY_LABEL, charityLine.statusLabel());

        HouseholdFeeOverview contributor = overview(app, "A-101");  // A-101 đã đóng góp 200.000, không phải nợ
        assertMoney("200000", lineOf(contributor, "Quỹ từ thiện").paid());
        assertMoney("200000", contributor.totalVoluntary());
        assertMoney("507500", contributor.totalRemaining());  // chỉ còn phí quản lý chưa đóng; đóng góp tự nguyện không trừ vào nợ
    }

    @Test
    @DisplayName("AC-US29-01: tổng còn lại của tổng quan trùng với PaymentService.totalOutstanding và cột nợ của màn hình Tìm kiếm cho từng hộ")
    void ac_us29_01_overview_matches_outstanding_of_payment_service_and_search() {
        TestApp app = PaymentTestData.demoWithManagementReceivables();
        List<HouseholdSearchRow> rows = app.ctx.householdSearch.listAll();
        assertEquals(5, rows.size());
        for (HouseholdSearchRow row : rows) {
            HouseholdFeeOverview overview = app.ctx.householdFees.overview(row.id());
            assertEquals(0, app.ctx.payments.totalOutstanding(row.id()).compareTo(overview.totalRemaining()),
                    "Hộ " + row.apartmentNumber() + ": tổng quan " + overview.totalRemaining() + " khác PaymentService");
            assertEquals(0, row.totalOutstanding().compareTo(overview.totalRemaining()),
                    "Hộ " + row.apartmentNumber() + ": tổng quan " + overview.totalRemaining() + " khác màn hình Tìm kiếm " + row.totalOutstanding());
            assertEquals(0, overview.totalDue().subtract(overview.totalPaid()).compareTo(overview.totalRemaining()),
                    "Hộ " + row.apartmentNumber() + ": phải đóng trừ đã nộp phải bằng còn lại (không có nộp vượt)");
        }
    }

    @Test
    @DisplayName("AC-US29-01: hộ chưa có khoản phải thu nào thì không có dòng bắt buộc, tổng bằng 0; hệ thống chưa có khoản thu thì danh sách rỗng và có thông báo")
    void ac_us29_01_household_without_receivables_and_without_fees() {
        TestApp app = PaymentTestData.demo();
        app.loginAdmin();
        long created = app.ctx.households.create(new HouseholdForm("D-401", "Chủ Mới", "70", "0900000009")).id();
        app.ctx.auth.login(PaymentTestData.TREASURER, PaymentTestData.TREASURER_PASSWORD);
        HouseholdFeeOverview fresh = app.ctx.householdFees.overview(created);
        assertEquals(1, fresh.lines().size(), "Chỉ có dòng của khoản tự nguyện đang áp dụng");
        assertTrue(fresh.lines().get(0).voluntary());
        assertMoney("0", fresh.totalDue());
        assertMoney("0", fresh.totalRemaining());
        assertFalse(fresh.isEmpty());

        TestApp empty = TestApp.create();
        empty.loginAdmin();
        long id = empty.ctx.households.create(new HouseholdForm("A-1", "Chủ Hộ", "50", "0900000001")).id();
        HouseholdFeeOverview none = empty.ctx.householdFees.overview(id);
        assertTrue(none.isEmpty());
        assertMoney("0", none.totalDue());
        assertMoney("0", none.totalPaid());
        assertMoney("0", none.totalRemaining());
        assertEquals("Hộ A-1 chưa có khoản thu nào.", HouseholdFeeOverviewService.noFeeMessage("A-1"));
    }

    @Test
    @DisplayName("AC-US29-02: lịch sử thanh toán của hộ hiển thị ngày, số tiền và người thu, mới nhất trước")
    void ac_us29_02_history_shows_date_amount_and_collector_newest_first() {
        TestApp app = PaymentTestData.demo();
        long b201 = household(app, "B-201");

        List<HouseholdPaymentRow> demoRows = app.ctx.householdFees.paymentHistory(b201);
        assertEquals(2, demoRows.size());
        assertEquals("02/11/2026", InputParsers.format(demoRows.get(0).payment().paidOn()));  // mới nhất trước
        assertMoney("100000", demoRows.get(0).payment().amount());
        assertEquals("01/11/2026", InputParsers.format(demoRows.get(1).payment().paidOn()));
        assertMoney("200000", demoRows.get(1).payment().amount());
        assertEquals("demo", demoRows.get(0).payment().recordedBy());

        // thủ quỹ ghi nhận thêm một thanh toán: dòng mới có người thu là tài khoản đang đăng nhập
        app.ctx.payments.record(new PaymentForm(b201, service(app).id(), "50000", "03/11/2026", PaymentMethod.BANK_TRANSFER));
        List<HouseholdPaymentRow> rows = app.ctx.householdFees.paymentHistory(b201);
        assertEquals(3, rows.size());
        var newest = rows.get(0).payment();
        assertEquals("03/11/2026", InputParsers.format(newest.paidOn()));
        assertEquals("50.000 đ", Money.format(newest.amount()));
        assertEquals(PaymentTestData.TREASURER, newest.recordedBy());
        assertEquals("Phí dịch vụ", newest.feeName());
        assertEquals("11/2026", newest.period());
        assertEquals(PaymentMethod.BANK_TRANSFER, newest.method());
        assertFalse(rows.get(0).cancelled());
        assertEquals("Còn hiệu lực", rows.get(0).statusLabel());
        assertEquals("", rows.get(0).note());
    }

    @Test
    @DisplayName("AC-US29-02: lịch sử chỉ gồm thanh toán của chính hộ đó (gồm cả đóng góp tự nguyện); hộ chưa có thanh toán thì danh sách rỗng và có thông báo")
    void ac_us29_02_history_is_only_of_that_household_and_empty_when_none() {
        TestApp app = PaymentTestData.demo();
        List<HouseholdPaymentRow> a101 = app.ctx.householdFees.paymentHistory(household(app, "A-101"));
        assertEquals(2, a101.size());  // phí dịch vụ 362.500 và đóng góp tự nguyện 200.000
        for (HouseholdPaymentRow row : a101) {
            assertEquals("A-101", row.payment().apartmentNumber());
        }
        assertEquals(Set.of("Phí dịch vụ", "Quỹ từ thiện"), a101.stream().map(r -> r.payment().feeName()).collect(Collectors.toSet()));

        assertTrue(app.ctx.householdFees.paymentHistory(household(app, "C-301")).isEmpty());
        assertEquals("Hộ này chưa có thanh toán nào.", HouseholdFeeOverviewService.noPaymentMessage());
    }

    @Test
    @DisplayName("AC-US29-03: thanh toán đã hủy không được tính là đã đóng: khoản đã đóng đủ quay về Chưa đóng, kèm ghi chú đã hủy")
    void ac_us29_03_cancelled_payment_is_not_counted_as_paid_in_overview() {
        TestApp app = PaymentTestData.demo();
        long serviceFee = service(app).id();
        assertEquals("Đã đóng", lineOf(overview(app, "A-101"), "Phí dịch vụ").statusLabel());

        cancelFirst(app, "A-101", serviceFee, "Nhập nhầm hộ");

        HouseholdFeeOverview overview = overview(app, "A-101");
        HouseholdFeeLine line = lineOf(overview, "Phí dịch vụ");
        assertMoney("0", line.paid());
        assertMoney("362500", line.remaining());
        assertEquals("Chưa đóng", line.statusLabel());
        assertEquals(1, line.cancelledCount());
        assertMoney("362500", line.cancelledAmount());
        assertEquals("1 thanh toán đã hủy (362.500 đ), không tính là đã đóng", line.cancelledNote());
        assertMoney("362500", overview.totalRemaining());
        assertMoney("0", overview.totalPaid());
        assertEquals("", lineOf(overview(app, "A-102"), "Phí dịch vụ").cancelledNote());  // hộ khác không bị ảnh hưởng
    }

    @Test
    @DisplayName("AC-US29-03: hủy một trong hai thanh toán thì khoản vẫn Đóng một phần với số đã nộp giảm; thanh toán đã hủy vẫn nằm trong lịch sử và được đánh dấu")
    void ac_us29_03_cancelled_payment_is_marked_in_history_and_excluded_from_paid() {
        TestApp app = PaymentTestData.demo();
        long b201 = household(app, "B-201");
        // thanh toán mới nhất của B-201 là 100.000 (02/11/2026): hủy nó, còn lại 200.000
        cancelFirst(app, "B-201", service(app).id(), "Chuyển khoản bị trả lại");

        HouseholdFeeLine line = lineOf(overview(app, "B-201"), "Phí dịch vụ");
        assertMoney("200000", line.paid());
        assertMoney("250000", line.remaining());
        assertEquals("Đóng một phần", line.statusLabel());
        assertEquals(1, line.cancelledCount());
        assertEquals(1, line.balance().paymentCount(), "Chỉ đếm thanh toán còn hiệu lực");

        List<HouseholdPaymentRow> rows = app.ctx.householdFees.paymentHistory(b201);
        assertEquals(2, rows.size(), "Thanh toán đã hủy vẫn có trong lịch sử");
        HouseholdPaymentRow cancelled = rows.stream().filter(HouseholdPaymentRow::cancelled).findFirst().orElseThrow();
        assertMoney("100000", cancelled.payment().amount());
        assertEquals("Đã hủy", cancelled.statusLabel());
        assertNotNull(cancelled.cancellation());
        assertTrue(cancelled.note().startsWith("Hủy: Chuyển khoản bị trả lại ("), cancelled.note());
        assertTrue(cancelled.note().contains(PaymentTestData.TREASURER), cancelled.note());
        HouseholdPaymentRow active = rows.stream().filter(r -> !r.cancelled()).findFirst().orElseThrow();
        assertMoney("200000", active.payment().amount());
        assertEquals("Còn hiệu lực", active.statusLabel());
    }

    @Test
    @DisplayName("AC-US29-03: đóng góp tự nguyện đã hủy không tính vào số đã đóng góp, vẫn thấy dòng và ghi chú kể cả khi đợt đã ngừng áp dụng")
    void ac_us29_03_cancelled_voluntary_contribution_is_not_counted() {
        TestApp app = PaymentTestData.demo();
        long charityId = charity(app).id();
        cancelFirst(app, "A-101", charityId, "Ghi nhầm số tiền");

        HouseholdFeeOverview overview = overview(app, "A-101");
        HouseholdFeeLine line = lineOf(overview, "Quỹ từ thiện");
        assertMoney("0", line.paid());
        assertEquals(1, line.cancelledCount());
        assertEquals("1 thanh toán đã hủy (200.000 đ), không tính là đã đóng", line.cancelledNote());
        assertMoney("0", overview.totalVoluntary());

        // đợt ngừng áp dụng và không còn đóng góp nào hiệu lực: dòng vẫn còn để thấy thanh toán đã hủy
        app.loginAdmin();
        app.ctx.fees.deactivate(charityId);
        app.ctx.auth.login(PaymentTestData.TREASURER, PaymentTestData.TREASURER_PASSWORD);
        HouseholdFeeLine afterStop = lineOf(overview(app, "A-101"), "Quỹ từ thiện");
        assertMoney("0", afterStop.paid());
        assertEquals(1, afterStop.cancelledCount());
        assertTrue(afterStop.voluntary());
    }

    @Test
    @DisplayName("AC-US29-02: thanh toán đã sửa ghi \"Đã sửa n lần\"; số đã nộp theo số tiền sau khi sửa")
    void ac_us29_02_edited_payment_shows_edit_count() {
        TestApp app = PaymentTestData.demo();
        long a102 = household(app, "A-102");
        long paymentId = app.ctx.payments.history(a102, service(app).id()).get(0).id();
        app.ctx.payments.edit(paymentId, new PaymentEditForm("120000", "02/11/2026", PaymentMethod.BANK_TRANSFER, "Sửa số tiền theo biên lai"));

        List<HouseholdPaymentRow> rows = app.ctx.householdFees.paymentHistory(a102);
        assertEquals(1, rows.size());
        assertEquals("Đã sửa 1 lần", rows.get(0).note());
        assertMoney("120000", rows.get(0).payment().amount());
        assertMoney("120000", lineOf(overview(app, "A-102"), "Phí dịch vụ").paid());
    }

    @Test
    @DisplayName("Quyền và lỗi: chưa đăng nhập bị từ chối; hộ không tồn tại báo không tìm thấy; Quản trị cũng xem được")
    void access_requires_login_and_existing_household() {
        TestApp anonymous = TestApp.create();
        assertThrows(AuthenticationRequiredException.class, () -> anonymous.ctx.householdFees.overview(1));
        assertThrows(AuthenticationRequiredException.class, () -> anonymous.ctx.householdFees.paymentHistory(1));

        TestApp app = PaymentTestData.demo();
        NotFoundException missing = assertThrows(NotFoundException.class, () -> app.ctx.householdFees.overview(999_999));
        assertEquals("Không tìm thấy hộ gia đình.", missing.getMessage());
        assertThrows(NotFoundException.class, () -> app.ctx.householdFees.paymentHistory(999_999));

        long a102 = household(app, "A-102");
        app.loginAdmin();
        assertEquals(2, app.ctx.householdFees.overview(a102).lines().size());
        assertEquals(1, app.ctx.householdFees.paymentHistory(a102).size());
    }
    // <<< [S3-T08] kết thúc
}
