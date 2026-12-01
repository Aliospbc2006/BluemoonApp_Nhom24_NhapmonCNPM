package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.bluemoon.service.PaymentTestData.assertMoney;
import static vn.bluemoon.service.PaymentTestData.form;
import static vn.bluemoon.service.PaymentTestData.household;
import static vn.bluemoon.service.PaymentTestData.management;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.model.CollectionStatus;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeBalance;
import vn.bluemoon.model.Payment;
import vn.bluemoon.model.PaymentMethod;
import vn.bluemoon.model.PaymentRecordStatus;

/**
 * [S2-T22] Test AC-US22-01..04 ghi nhận thanh toán trên BỘ DỮ LIỆU TRÌNH DIỄN (xem {@link PaymentTestData}), thủ quỹ đã đăng nhập.
 * Dùng "Phí quản lý 11/2026" (7.000 đ/m2, đã sinh khoản phải thu, chưa có thanh toán): A-101 phải đóng 507.500, B-202 phải đóng 411.250.
 *
 * <p>AC-US22-04 (không quá 5 bước chính) là phép ĐO với người thật nên KHÔNG tự động hóa được; test của nó chỉ chứng minh người dùng
 * chỉ cần chọn hộ và khoản thu rồi xác nhận khi dùng gợi ý điền sẵn. Số bước thật chưa ai đo (S2-T21, xem Luu_Y_Cho_PO_S2.md mục C).
 */
class PaymentRecordTest {

    // >>> [S2-T22] bắt đầu: dựng bộ dữ liệu trình diễn với thủ quỹ đã đăng nhập
    private TestApp app;
    private Fee management;
    private long a101;
    private long b202;

    @BeforeEach
    void setUp() {
        app = PaymentTestData.demoWithManagementReceivables();
        management = management(app);
        a101 = household(app, "A-101");
        b202 = household(app, "B-202");
    }
    // <<< [S2-T22] kết thúc

    // >>> [S2-T22] bắt đầu: test AC-US22-01 lưu thanh toán đủ trường và cập nhật trạng thái
    @Test
    @DisplayName("AC-US22-01: ghi nhận thành công lưu đủ hộ, khoản thu, kỳ, số tiền, ngày, hình thức, người thu và cập nhật trạng thái")
    void ac_US22_01_payment_is_stored_with_all_fields_and_status_updates() {
        long before = app.countRows("payments");

        RecordedPayment result = app.ctx.payments.record(new PaymentForm(a101, management.id(), "100.000", "02/11/2026",
                PaymentMethod.BANK_TRANSFER));

        assertEquals(before + 1, app.countRows("payments"));
        Payment saved = app.ctx.payments.get(result.payment().id());
        assertEquals(a101, saved.householdId());
        assertEquals("A-101", saved.apartmentNumber());
        assertEquals(management.id(), saved.feeId());
        assertEquals("11/2026", saved.period());
        assertMoney("100000", saved.amount());
        assertEquals(LocalDate.of(2026, 11, 2), saved.paidOn());
        assertEquals(PaymentMethod.BANK_TRANSFER, saved.method());
        assertEquals(PaymentTestData.TREASURER, saved.recordedBy());
        assertEquals(PaymentRecordStatus.ACTIVE, saved.status());
        assertNotNull(saved.receivableId());
        assertNotNull(saved.recordedAt());

        FeeBalance now = app.ctx.payments.balanceOf(a101, management.id()).orElseThrow();
        assertEquals(CollectionStatus.PARTIAL, now.status(), "Trạng thái đóng phí được cập nhật sau khi ghi nhận");
        assertMoney("507500", now.amountDue());
        assertMoney("100000", now.paid());
        assertMoney("407500", now.remaining());
        assertEquals(now, result.balanceAfter(), "Kết quả trả về cùng số dư với tra cứu sau đó");
    }

    @Test
    @DisplayName("AC-US22-01: hộ khác nhau cho cùng khoản thu được lưu riêng và trạng thái từng hộ độc lập")
    void ac_US22_01_status_is_per_household() {
        app.ctx.payments.record(form(a101, management.id(), "100.000"));

        assertEquals(CollectionStatus.PARTIAL, app.ctx.payments.balanceOf(a101, management.id()).orElseThrow().status());
        assertEquals(CollectionStatus.UNPAID, app.ctx.payments.balanceOf(b202, management.id()).orElseThrow().status());
    }
    // <<< [S2-T22] kết thúc

    // >>> [S2-T22] bắt đầu: test AC-US22-02 nộp đủ thì trạng thái Đã đóng
    @Test
    @DisplayName("AC-US22-02: số tiền nộp bằng số còn phải đóng thì trạng thái trở thành Đã đóng")
    void ac_US22_02_paying_exact_amount_marks_paid() {
        RecordedPayment result = app.ctx.payments.record(form(b202, management.id(), "411.250"));

        assertEquals(CollectionStatus.PAID, result.balanceAfter().status());
        assertMoney("0", result.balanceAfter().remaining());
        assertEquals(CollectionStatus.PAID, app.ctx.payments.balanceOf(b202, management.id()).orElseThrow().status());
    }

    @Test
    @DisplayName("AC-US22-02: khoản đã đóng đủ không nhận thêm thanh toán")
    void ac_US22_02_paid_receivable_rejects_more() {
        app.ctx.payments.record(form(b202, management.id(), "411.250"));
        long before = app.countRows("payments");

        ValidationException e = assertThrows(ValidationException.class,
                () -> app.ctx.payments.record(form(b202, management.id(), "1.000")));

        assertTrue(e.fieldErrors().get("amount").contains("đã đóng đủ"), e.getMessage());
        assertEquals(before, app.countRows("payments"));
    }
    // <<< [S2-T22] kết thúc

    // >>> [S2-T22] bắt đầu: test AC-US22-03 thiếu / sai dữ liệu thì không lưu gì và nêu rõ vấn đề
    @Test
    @DisplayName("AC-US22-03: chưa chọn hộ hoặc khoản thu thì không lưu gì và báo đúng trường")
    void ac_US22_03_missing_household_or_fee() {
        long before = app.countRows("payments");

        ValidationException e = assertThrows(ValidationException.class, () -> app.ctx.payments.record(
                new PaymentForm(null, management.id(), "1.000", "03/11/2026", PaymentMethod.CASH)));
        assertTrue(e.fieldErrors().containsKey("household"));
        assertFalse(e.fieldErrors().containsKey("fee"));

        e = assertThrows(ValidationException.class, () -> app.ctx.payments.record(
                new PaymentForm(a101, null, "1.000", "03/11/2026", PaymentMethod.CASH)));
        assertTrue(e.fieldErrors().containsKey("fee"));

        e = assertThrows(ValidationException.class, () -> app.ctx.payments.record(
                new PaymentForm(null, null, "", "", null)));
        assertEquals(java.util.Set.of("household", "fee", "amount", "paidOn", "method"), e.fieldErrors().keySet(),
                "Mọi lỗi được báo cùng lúc");
        assertEquals(before, app.countRows("payments"));
    }

    @Test
    @DisplayName("AC-US22-03: số tiền không phải số dương (rỗng, 0, âm, chữ, có phần lẻ) bị từ chối, không lưu gì")
    void ac_US22_03_invalid_amount() {
        long before = app.countRows("payments");
        for (String bad : new String[] {"", "   ", "0", "-5.000", "abc", "1.000,5", "12.5"}) {
            ValidationException e = assertThrows(ValidationException.class,
                    () -> app.ctx.payments.record(form(a101, management.id(), bad)), "Số tiền: '" + bad + "'");
            assertTrue(e.fieldErrors().containsKey("amount"), "Số tiền: '" + bad + "' -> " + e.fieldErrors());
        }
        assertEquals(before, app.countRows("payments"));
    }

    @Test
    @DisplayName("AC-US22-03: thiếu ngày, ngày sai định dạng, ngày ở tương lai, thiếu hình thức bị từ chối, không lưu gì")
    void ac_US22_03_invalid_date_and_method() {
        long before = app.countRows("payments");
        for (String bad : new String[] {"", "31/02/2026", "2026-11-03", "04/11/2026"}) {  // hôm nay của đồng hồ kiểm thử là 03/11/2026
            ValidationException e = assertThrows(ValidationException.class, () -> app.ctx.payments.record(
                    new PaymentForm(a101, management.id(), "1.000", bad, PaymentMethod.CASH)), "Ngày: '" + bad + "'");
            assertTrue(e.fieldErrors().containsKey("paidOn"), "Ngày: '" + bad + "'");
        }
        ValidationException e = assertThrows(ValidationException.class, () -> app.ctx.payments.record(
                new PaymentForm(a101, management.id(), "1.000", "03/11/2026", null)));
        assertTrue(e.fieldErrors().containsKey("method"));
        assertEquals(before, app.countRows("payments"));
    }

    @Test
    @DisplayName("AC-US22-03: hộ không tồn tại, khoản thu không tồn tại / đã ngừng áp dụng / hộ chưa có khoản phải thu bị từ chối, không lưu gì")
    void ac_US22_03_unknown_or_unusable_targets() {
        long before = app.countRows("payments");

        ValidationException e = assertThrows(ValidationException.class,
                () -> app.ctx.payments.record(form(987_654, management.id(), "1.000")));
        assertTrue(e.fieldErrors().containsKey("household"));

        assertThrows(NotFoundException.class, () -> app.ctx.payments.record(form(a101, 987_654, "1.000")));

        Fee inactive = PaymentTestData.fee(app, "Phí quản lý", "10/2026");
        e = assertThrows(ValidationException.class, () -> app.ctx.payments.record(form(a101, inactive.id(), "1.000")));
        assertTrue(e.fieldErrors().get("fee").contains("ngừng áp dụng"), "AC-US17-03: khoản đã ngừng áp dụng không nhận thanh toán mới");

        Fee parking = PaymentTestData.fee(app, "Phí gửi xe", "11/2026");  // chưa sinh khoản phải thu
        e = assertThrows(ValidationException.class, () -> app.ctx.payments.record(form(a101, parking.id(), "1.000")));
        assertTrue(e.fieldErrors().get("fee").contains("chưa có khoản phải thu"), e.getMessage());

        assertEquals(before, app.countRows("payments"));
    }
    // <<< [S2-T22] kết thúc

    // >>> [S2-T22] bắt đầu: test AC-US22-04 chỉ chứng minh luồng ngắn nhất làm được, KHÔNG phải số bước đo thật (S2-T21 chưa thực hiện)
    @Test
    @DisplayName("AC-US22-04 (chỉ luồng thiết kế, KHÔNG đo bước thật): chọn hộ + chọn khoản thu rồi xác nhận là đủ nhờ gợi ý điền sẵn")
    void ac_US22_04_design_flow_needs_only_household_and_fee() {
        // Hành động của người dùng theo thiết kế: (1) chọn hộ (2) chọn khoản thu (3) xác nhận. Số tiền, ngày, hình thức do gợi ý điền sẵn.
        PaymentForm suggested = app.ctx.payments.suggestForm(a101, management.id());

        assertEquals("507.500", suggested.amountText(), "Gợi ý là số còn lại");
        assertEquals("03/11/2026", suggested.paidOnText(), "Gợi ý là hôm nay");
        assertEquals(PaymentMethod.CASH, suggested.method());

        RecordedPayment result = app.ctx.payments.record(suggested);  // (3) xác nhận
        assertEquals(CollectionStatus.PAID, result.balanceAfter().status());
    }

    @Test
    @DisplayName("AC-US22-04: gợi ý điền sẵn sau thanh toán một phần là số còn lại; khoản đã đóng đủ không gợi ý số tiền")
    void ac_US22_04_suggestion_tracks_remaining() {
        app.ctx.payments.record(form(a101, management.id(), "7.500"));
        assertEquals("500.000", app.ctx.payments.suggestForm(a101, management.id()).amountText());

        app.ctx.payments.record(form(a101, management.id(), "500.000"));
        assertEquals("", app.ctx.payments.suggestForm(a101, management.id()).amountText());
    }
    // <<< [S2-T22] kết thúc

    // >>> [S2-T19][S2-T22] bắt đầu: test quyền của ghi nhận thanh toán (chưa đăng nhập, thủ quỹ được phép, ghi người thu)
    @Test
    @DisplayName("Quyền: chưa đăng nhập thì không ghi nhận / xem được thanh toán; không lưu gì")
    void anonymous_cannot_record_or_view() {
        long before = app.countRows("payments");
        app.ctx.auth.logout();

        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.payments.record(form(a101, management.id(), "1.000")));
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.payments.suggestForm(a101, management.id()));
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.payments.history(null, null));
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.payments.outstandingDues(null));
        assertEquals(before, app.countRows("payments"));
    }

    @Test
    @DisplayName("Quyền: Quản trị cũng có PAYMENT_RECORD và người thu ghi đúng theo tài khoản đang đăng nhập")
    void admin_can_record_and_recorder_follows_session() {
        app.loginAdmin();
        RecordedPayment result = app.ctx.payments.record(form(a101, management.id(), "10.000"));
        assertEquals("admin", result.payment().recordedBy());
    }

    @Test
    @DisplayName("Lịch sử thanh toán: mới nhất trước, lọc theo hộ và khoản thu")
    void history_filters_and_orders() {
        app.ctx.payments.record(form(a101, management.id(), "10.000"));
        app.ctx.payments.record(form(b202, management.id(), "20.000"));
        app.ctx.payments.record(form(a101, management.id(), "30.000"));

        List<Payment> forA101 = app.ctx.payments.history(a101, management.id());
        assertEquals(2, forA101.size());
        assertMoney("30000", forA101.get(0).amount());
        assertEquals(3, app.ctx.payments.history(null, management.id()).size());
        assertNotNull(app.ctx.payments.history(b202, management.id()).get(0).receivableId(), "Khoản bắt buộc trỏ tới khoản phải thu");
    }
    // <<< [S2-T19][S2-T22] kết thúc
}
