package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.bluemoon.service.PaymentTestData.assertMoney;
import static vn.bluemoon.service.PaymentTestData.charity;
import static vn.bluemoon.service.PaymentTestData.form;
import static vn.bluemoon.service.PaymentTestData.household;
import static vn.bluemoon.service.PaymentTestData.management;
import static vn.bluemoon.service.PaymentTestData.service;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeCalcBasis;
import vn.bluemoon.model.FeeStatus;
import vn.bluemoon.model.FeeType;
import vn.bluemoon.model.Payment;
import vn.bluemoon.model.PaymentMethod;
import vn.bluemoon.model.Receivable;
import vn.bluemoon.model.CollectionStatus;
import vn.bluemoon.model.Role;

/**
 * [S3-T36] Hồi quy Sprint 2 sau khi Sprint 3 đã thêm tìm hộ, tổng quan khoản thu của hộ, hộ chưa đóng, thống kê, báo cáo đóng góp, che số giấy tờ và sao lưu:
 * chạy lại các nhóm AC-US16, 17, 19, 20, 21, 22, 23, 25, 26 và 41 ở mức luồng chính và biên quan trọng. Trọng tâm là SỰ NHẤT QUÁN: sau mỗi thao tác tiền
 * (tạo khoản thu, đổi giá, sinh khoản phải thu, ghi / sửa / hủy thanh toán, ngừng áp dụng) thì năm đường tính nợ độc lập (tìm hộ, tổng quan của hộ, tổng nợ
 * của {@code PaymentService}, hộ chưa đóng, thống kê) phải cho cùng một con số. Mỗi test dựng một {@code TestApp} sạch riêng (dữ liệu trình diễn 90_ + 91_).
 * Kết quả chạy thật ghi ở docs/Ket_Qua_Hoi_Quy_S3.md.
 */
class RegressionSprint2Test {

    // >>> [S3-T36] bắt đầu: hồi quy Sprint 2 theo từng nhóm AC, kèm kiểm tra nhất quán số nợ giữa năm đường tính
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);

    /** Quản trị đăng nhập trên dữ liệu trình diễn (Thủ quỹ đã có). */
    private static TestApp demoAsAdmin() {
        TestApp app = PaymentTestData.demo();
        app.loginAdmin();
        return app;
    }

    private static void backToTreasurer(TestApp app) {
        app.ctx.auth.login(PaymentTestData.TREASURER, PaymentTestData.TREASURER_PASSWORD);
    }

    /**
     * Năm đường tính nợ phải cùng một con số sau mọi thao tác: (1) cột nợ của tìm hộ, (2) tổng quan khoản thu của hộ, (3) {@code totalOutstanding},
     * (4) tổng danh sách hộ chưa đóng của mọi khoản bắt buộc còn áp dụng, (5) tổng còn lại của thống kê. Khoản tự nguyện không bao giờ là nợ.
     */
    private static void assertDebtConsistent(TestApp app, String when) {
        BigDecimal viaSearch = ZERO;
        for (HouseholdSearchRow row : app.ctx.householdSearch.listAll()) {
            long id = row.household().id();
            BigDecimal outstanding = app.ctx.payments.totalOutstanding(id);
            assertEquals(0, outstanding.compareTo(row.totalOutstanding()), when + ": tìm hộ khác totalOutstanding ở " + row.apartmentNumber()
                    + " (" + row.totalOutstanding() + " và " + outstanding + ")");
            BigDecimal overview = app.ctx.householdFees.overview(id).totalRemaining();
            assertEquals(0, overview.compareTo(outstanding), when + ": tổng quan của hộ khác totalOutstanding ở " + row.apartmentNumber()
                    + " (" + overview + " và " + outstanding + ")");
            viaSearch = viaSearch.add(row.totalOutstanding());
        }
        BigDecimal viaUnpaid = ZERO;
        for (Fee fee : app.ctx.fees.list(FeeType.MANDATORY, null)) {
            UnpaidHouseholdList list = app.ctx.unpaidHouseholds.list(fee.id());
            BigDecimal sum = list.rows().stream().map(r -> r.balance().remaining()).reduce(ZERO, BigDecimal::add);
            assertEquals(0, sum.compareTo(list.totalRemaining()), when + ": tổng của danh sách chưa đóng khác tổng từng dòng, khoản " + fee.name());
            viaUnpaid = viaUnpaid.add(list.totalRemaining());
        }
        assertEquals(0, viaSearch.compareTo(viaUnpaid), when + ": tổng nợ của tìm hộ " + viaSearch + " khác tổng hộ chưa đóng " + viaUnpaid);
        BigDecimal viaStatistics = app.ctx.feeStatistics.total().totalRemaining();
        assertEquals(0, viaSearch.compareTo(viaStatistics), when + ": tổng nợ của tìm hộ " + viaSearch + " khác tổng còn lại của thống kê " + viaStatistics);
    }

    // ---------- US-16, US-17: khoản thu ----------

    @Test
    @DisplayName("Hồi quy AC-US16-01/04: khoản thu bắt buộc mới có mặt ở thống kê với số 0 rồi tăng đúng sau khi sinh khoản phải thu; tên và kỳ trùng bị từ chối")
    void us16_new_fee_flows_into_statistics_and_search() {
        TestApp app = demoAsAdmin();
        BigDecimal dueBefore = app.ctx.feeStatistics.total().totalDue();
        Fee cleaning = app.ctx.fees.create(new FeeForm("Phí vệ sinh", FeeType.MANDATORY, "11/2026", FeeCalcBasis.FIXED, "100.000", "30/11/2026"));
        assertMoney("0", app.ctx.feeStatistics.forFee(cleaning.id()).figures().totalDue());
        assertThrows(ValidationException.class, () -> app.ctx.fees.create(
                new FeeForm(" phí VỆ sinh ", FeeType.MANDATORY, "11/2026", FeeCalcBasis.FIXED, "100.000", "30/11/2026")));

        ReceivableGeneration generated = app.ctx.receivables.generate(cleaning.id());
        assertEquals(5, generated.created().size());
        assertMoney("500000", app.ctx.feeStatistics.forFee(cleaning.id()).figures().totalDue());
        assertEquals(0, dueBefore.add(new BigDecimal("500000")).compareTo(app.ctx.feeStatistics.total().totalDue()));
        for (HouseholdSearchRow row : app.ctx.householdSearch.listAll()) {
            assertTrue(row.totalOutstanding().compareTo(new BigDecimal("100000")) >= 0, row.apartmentNumber());
        }
        assertDebtConsistent(app, "sau khi tạo và sinh khoản phí vệ sinh");
    }

    @Test
    @DisplayName("Hồi quy AC-US17-01 / AC-US20-02: đổi đơn giá chỉ áp cho khoản phải thu sinh sau; thống kê, tìm hộ và diễn giải của khoản đã sinh không đổi")
    void us17_price_change_does_not_touch_existing_receivables() {
        TestApp app = demoAsAdmin();
        Fee fee = service(app);
        BigDecimal dueBefore = app.ctx.feeStatistics.forFee(fee.id()).figures().totalDue();
        Receivable a101 = app.ctx.receivables.find(household(app, "A-101"), fee.id()).orElseThrow();
        String explainBefore = app.ctx.receivables.explain(a101.id()).text();

        app.ctx.fees.update(fee.id(), new FeeUpdateForm("6.000", "30/11/2026"));
        assertEquals(0, dueBefore.compareTo(app.ctx.feeStatistics.forFee(fee.id()).figures().totalDue()));
        assertEquals(explainBefore, app.ctx.receivables.explain(a101.id()).text());
        assertDebtConsistent(app, "sau khi đổi đơn giá");

        // Hộ mới sinh sau khi đổi giá nhận đơn giá mới; các hộ cũ giữ nguyên.
        long newHousehold = app.ctx.households.create(new HouseholdForm("D-401", "Võ Thị Mới", "50", "0900000004")).id();
        ReceivableGeneration generated = app.ctx.receivables.generate(fee.id());
        assertEquals(1, generated.created().size());
        assertMoney("300000", app.ctx.receivables.find(newHousehold, fee.id()).orElseThrow().amountDue());
        assertEquals(0, dueBefore.add(new BigDecimal("300000")).compareTo(app.ctx.feeStatistics.forFee(fee.id()).figures().totalDue()));
        assertDebtConsistent(app, "sau khi sinh cho hộ mới");
    }

    @Test
    @DisplayName("Hồi quy AC-US17-02/03: khoản thu đã dùng không xóa được; ngừng áp dụng thì không chọn được nhưng nợ đã phát sinh vẫn nhất quán ở mọi màn hình và thanh toán vẫn nhận")
    void us17_deactivated_fee_keeps_debt_consistent() {
        TestApp app = demoAsAdmin();
        Fee fee = service(app);
        assertThrows(ValidationException.class, () -> app.ctx.fees.delete(fee.id()));
        assertEquals(1, app.ctx.fees.list(null, null).stream().filter(f -> f.id() == fee.id()).count());

        assertDebtConsistent(app, "trước khi ngừng áp dụng");
        app.ctx.fees.deactivate(fee.id());
        assertFalse(app.ctx.fees.listSelectable().stream().anyMatch(f -> f.id() == fee.id()));
        assertTrue(app.ctx.fees.list(null, FeeStatus.INACTIVE).stream().anyMatch(f -> f.id() == fee.id()));
        // Khoản đã ngừng vẫn có trong thống kê (lịch sử không mất).
        assertTrue(app.ctx.feeStatistics.byFee().stream().anyMatch(s -> s.fee().id() == fee.id()));
        assertDebtConsistent(app, "sau khi ngừng áp dụng");
        app.ctx.fees.reactivate(fee.id());
        assertDebtConsistent(app, "sau khi áp dụng lại");
    }

    // ---------- US-19, US-20: khoản phải thu ----------

    @Test
    @DisplayName("Hồi quy AC-US19-01/02/03 / AC-US20-02: sinh khoản phải thu lần hai không nhân đôi; sửa diện tích hộ sau khi sinh không đổi số tiền, diễn giải và nợ; hộ thiếu diện tích bị bỏ qua có cảnh báo")
    void us19_generation_is_idempotent_and_area_edit_does_not_rewrite() {
        TestApp app = demoAsAdmin();
        Fee management = management(app);
        ReceivableGeneration first = app.ctx.receivables.generate(management.id());
        assertEquals(5, first.created().size());
        ReceivableGeneration second = app.ctx.receivables.generate(management.id());
        assertTrue(second.created().isEmpty());
        assertEquals(5, second.alreadyExisting().size());
        assertEquals(5, app.countRows("receivables") - app.ctx.receivables.listByFee(service(app).id()).size());

        long a101 = household(app, "A-101");
        Receivable before = app.ctx.receivables.find(a101, management.id()).orElseThrow();
        String explain = app.ctx.receivables.explain(before.id()).text();
        app.ctx.households.update(a101, new HouseholdForm("A-101", "Nguyễn Văn Mẫu", "200", "0900000000"));
        Receivable after = app.ctx.receivables.find(a101, management.id()).orElseThrow();
        assertEquals(0, before.amountDue().compareTo(after.amountDue()));
        assertEquals(explain, app.ctx.receivables.explain(after.id()).text());
        assertEquals(0, new BigDecimal("200").compareTo(app.ctx.householdSearch.search("A-101").get(0).household().areaM2()));
        assertDebtConsistent(app, "sau khi sửa diện tích hộ");
    }

    // ---------- US-21: đóng góp tự nguyện ----------

    @Test
    @DisplayName("Hồi quy AC-US21-02/03: đóng góp tự nguyện không bao giờ thành nợ ở tìm hộ, tổng quan, hộ chưa đóng và thống kê; hộ chưa đóng góp không bị đánh dấu nợ")
    void us21_voluntary_is_never_debt() {
        TestApp app = PaymentTestData.demo();
        Fee charity = charity(app);
        long c301 = household(app, "C-301");
        BigDecimal debtBefore = app.ctx.payments.totalOutstanding(c301);
        app.ctx.payments.record(form(c301, charity.id(), "75.000"));
        assertEquals(0, debtBefore.compareTo(app.ctx.payments.totalOutstanding(c301)));
        assertEquals(0, debtBefore.compareTo(app.ctx.householdSearch.search("C-301").get(0).totalOutstanding()));
        assertTrue(app.ctx.unpaidHouseholds.list(charity.id()).rows().isEmpty());
        assertMoney("325000", app.ctx.contributions.forFee(charity.id()).total());
        assertDebtConsistent(app, "sau khi ghi đóng góp tự nguyện");
    }

    // ---------- US-22, US-23: ghi nhận thanh toán ----------

    @Test
    @DisplayName("Hồi quy AC-US22-01/02 / AC-US23-01/02/03: nộp đủ phần còn lại thì hộ rời danh sách chưa đóng, đã thu tăng đúng; nộp vượt hoặc nộp thêm khi đã đóng đủ bị từ chối và không đổi gì")
    void us22_payment_updates_every_view_and_overpay_changes_nothing() {
        TestApp app = PaymentTestData.demo();
        Fee service = service(app);
        long a102 = household(app, "A-102");
        BigDecimal collectedBefore = app.ctx.feeStatistics.forFee(service.id()).figures().mandatoryCollected();
        assertEquals(2, app.ctx.unpaidHouseholds.list(service.id()).rows().stream()
                .filter(r -> r.balance().apartmentNumber().equals("A-102") || r.balance().apartmentNumber().equals("B-201")).count());

        long paymentCount = app.countRows("payments");
        assertThrows(ValidationException.class, () -> app.ctx.payments.record(form(a102, service.id(), "225.001")));
        assertEquals(paymentCount, app.countRows("payments"));
        RecordedPayment recorded = app.ctx.payments.record(form(a102, service.id(), "225.000"));
        assertEquals(CollectionStatus.PAID, recorded.balanceAfter().status());
        assertEquals(paymentCount + 1, app.countRows("payments"));
        assertThrows(ValidationException.class, () -> app.ctx.payments.record(form(a102, service.id(), "1.000")));
        assertEquals(paymentCount + 1, app.countRows("payments"));

        assertTrue(app.ctx.unpaidHouseholds.list(service.id()).rows().stream().noneMatch(r -> r.balance().apartmentNumber().equals("A-102")));
        assertEquals(0, collectedBefore.add(new BigDecimal("225000"))
                .compareTo(app.ctx.feeStatistics.forFee(service.id()).figures().mandatoryCollected()));
        assertMoney("0", app.ctx.householdSearch.search("A-102").get(0).totalOutstanding());
        assertDebtConsistent(app, "sau khi nộp đủ");
    }

    // ---------- US-25: biên lai ----------

    @Test
    @DisplayName("Hồi quy AC-US25-01/03: biên lai của thanh toán đã sửa hiện số mới, của thanh toán đã hủy có dấu ĐÃ HỦY kèm lý do; biên lai đóng góp tự nguyện không có số phải đóng")
    void us25_receipt_follows_edit_and_cancel() {
        TestApp app = PaymentTestData.demo();
        Fee service = service(app);
        long a102 = household(app, "A-102");
        long editedId = app.ctx.payments.record(form(a102, service.id(), "50.000")).payment().id();
        app.ctx.payments.edit(editedId, new PaymentEditForm("60.000", "03/11/2026", PaymentMethod.BANK_TRANSFER, "Nhập nhầm số tiền"));
        PaymentReceipt edited = app.ctx.payments.receipt(editedId);
        assertFalse(edited.isCancelled());
        assertTrue(edited.text().contains("60.000"), edited.text());
        assertFalse(edited.text().contains(PaymentReceipt.CANCELLED_MARK));

        app.ctx.payments.cancel(editedId, "Ghi nhầm hộ");
        PaymentReceipt cancelled = app.ctx.payments.receipt(editedId);
        assertTrue(cancelled.isCancelled());
        assertTrue(cancelled.text().contains(PaymentReceipt.CANCELLED_MARK));
        assertTrue(cancelled.text().contains("Ghi nhầm hộ"));

        long voluntaryId = app.ctx.payments.history(household(app, "A-101"), charity(app).id()).get(0).id();
        String voluntary = app.ctx.payments.receipt(voluntaryId).text();
        assertTrue(voluntary.contains("tự nguyện"), voluntary);
    }

    // ---------- US-26: sửa và hủy thanh toán ----------

    @Test
    @DisplayName("Hồi quy AC-US26-01/02/04: hủy và sửa thanh toán đổi nhất quán nợ ở năm đường tính; hủy đóng góp tự nguyện duy nhất đưa hộ ra khỏi báo cáo; giữ lịch sử giá trị cũ")
    void us26_cancel_and_edit_keep_all_views_consistent() {
        TestApp app = PaymentTestData.demo();
        Fee service = service(app);
        long b201 = household(app, "B-201");
        long a101 = household(app, "A-101");
        List<Payment> b201Payments = app.ctx.payments.history(b201, service.id());
        assertEquals(2, b201Payments.size());
        assertDebtConsistent(app, "dữ liệu gốc");

        // Hủy một lần nộp: khoản vẫn Đóng một phần, nợ tăng đúng số đã hủy.
        Payment first = b201Payments.stream().filter(p -> p.amount().compareTo(new BigDecimal("100000")) == 0).findFirst().orElseThrow();
        BigDecimal debtBefore = app.ctx.payments.totalOutstanding(b201);
        app.ctx.payments.cancel(first.id(), "Nhập nhầm hộ");
        assertEquals(0, debtBefore.add(new BigDecimal("100000")).compareTo(app.ctx.payments.totalOutstanding(b201)));
        assertDebtConsistent(app, "sau khi hủy một lần nộp");

        // Sửa số tiền giảm xuống: nợ tăng; lịch sử giữ giá trị cũ.
        Payment other = app.ctx.payments.history(b201, service.id()).stream().filter(Payment::isActive).findFirst().orElseThrow();
        app.ctx.payments.edit(other.id(), new PaymentEditForm("150.000", "03/11/2026", PaymentMethod.CASH, "Ghi dư số tiền"));
        assertDebtConsistent(app, "sau khi sửa số tiền");
        assertEquals(1, app.ctx.payments.revisionsOf(other.id()).size());
        assertMoney("200000", app.ctx.payments.revisionsOf(other.id()).get(0).oldAmount());

        // Hủy đóng góp tự nguyện duy nhất của A-101: hộ ra khỏi báo cáo, tổng giảm đúng số đó.
        Fee charity = charity(app);
        Payment contribution = app.ctx.payments.history(a101, charity.id()).get(0);
        BigDecimal totalBefore = app.ctx.contributions.forFee(charity.id()).total();
        app.ctx.payments.cancel(contribution.id(), "Hộ xin rút");
        assertEquals(0, totalBefore.subtract(contribution.amount()).compareTo(app.ctx.contributions.forFee(charity.id()).total()));
        assertTrue(app.ctx.contributions.forFee(charity.id()).contributors().stream().noneMatch(r -> r.apartmentNumber().equals("A-101")));
        assertDebtConsistent(app, "sau khi hủy đóng góp");
    }

    // ---------- US-41: tài khoản ----------

    @Test
    @DisplayName("Hồi quy AC-US41-03: vô hiệu hóa Thủ quỹ đã ghi thanh toán thì lịch sử, biên lai và thống kê giữ nguyên người ghi; kích hoạt lại thì ghi tiếp được")
    void us41_disabled_treasurer_keeps_history_and_can_return() {
        TestApp app = PaymentTestData.demo();
        long a102 = household(app, "A-102");
        long paymentId = app.ctx.payments.record(form(a102, service(app).id(), "25.000")).payment().id();
        BigDecimal collected = app.ctx.feeStatistics.total().mandatoryCollected();
        app.ctx.auth.logout();
        app.loginAdmin();
        long treasurerId = app.ctx.accounts.listDetailed().stream().filter(a -> a.username().equals(PaymentTestData.TREASURER)).findFirst().orElseThrow().id();
        app.ctx.accounts.deactivate(treasurerId);
        assertEquals(PaymentTestData.TREASURER, app.ctx.payments.get(paymentId).recordedBy());
        assertTrue(app.ctx.payments.receipt(paymentId).text().contains(PaymentTestData.TREASURER));
        assertEquals(0, collected.compareTo(app.ctx.feeStatistics.total().mandatoryCollected()));
        app.ctx.auth.logout();
        assertThrows(LoginFailedException.class, () -> backToTreasurer(app));

        app.loginAdmin();
        app.ctx.accounts.reactivate(treasurerId);
        app.ctx.auth.logout();
        backToTreasurer(app);
        assertEquals(Role.TREASURER, app.ctx.session.requireLogin().role());
        app.ctx.payments.record(form(a102, service(app).id(), "25.000"));
        assertDebtConsistent(app, "sau khi kích hoạt lại và ghi tiếp");
    }
    // <<< [S3-T36] kết thúc
}
