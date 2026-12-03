package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.bluemoon.service.PaymentTestData.assertMoney;
import static vn.bluemoon.service.PaymentTestData.form;
import static vn.bluemoon.service.PaymentTestData.household;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.model.AccountStatus;
import vn.bluemoon.model.CollectionStatus;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeBalance;
import vn.bluemoon.model.FeeStatus;
import vn.bluemoon.model.Payment;
import vn.bluemoon.model.PaymentMethod;
import vn.bluemoon.model.PaymentRecordStatus;
import vn.bluemoon.model.PaymentRevisionType;
import vn.bluemoon.model.Receivable;
import vn.bluemoon.model.Role;

// >>> [S2-T41] bắt đầu: kịch bản kiểm tra từ đầu đến cuối Sprint 2 chạy TỰ ĐỘNG bằng các service thật trên bộ dữ liệu trình diễn (H2); KHÔNG thay thế buổi chạy thử của người
/**
 * [S2-T41] Kịch bản từ đầu đến cuối của Sprint 2 trên bộ dữ liệu trình diễn (90_ + 91_), chỉ gọi service thật (không đi tắt qua DAO):
 * tạo khoản thu -> sinh khoản phải thu -> thanh toán một phần rồi thanh toán đủ -> hủy một thanh toán và kiểm tra trạng thái tính lại ->
 * sửa thanh toán -> dựng biên lai -> cộng khoản tự nguyện -> tài khoản (tạo, đặt lại mật khẩu, vô hiệu hóa, lịch sử còn nguyên).
 *
 * <p><b>ĐÂY LÀ KIỂM THỬ TỰ ĐỘNG TRÊN H2, KHÔNG PHẢI buổi chạy kiểm tra của người trên giao diện Swing và MySQL thật</b> (S2-T41 là việc của con người,
 * phiếu của người ghi ở {@code Ket_Qua_Kiem_Thu_S2.md} vẫn CHƯA THỰC HIỆN). Bài test này không mở màn hình nào.
 *
 * <p>Khoản thu "Phí vệ sinh 12/2026" (7.000 đ/m2) cho 5 hộ trình diễn: A-101 72,50 m2 = 507.500; A-102 65,00 = 455.000; B-201 90,00 = 630.000;
 * B-202 58,75 = 411.250; C-301 110,00 = 770.000; tổng 2.773.750.
 */
class EndToEndSprint2Test {

    private static final String PERIOD = "12/2026";
    private static final String FEE_NAME = "Phí vệ sinh";

    private TestApp app;

    private FeeBalance balance(long householdId, long feeId) {
        return app.ctx.payments.balanceOf(householdId, feeId).orElseThrow();
    }

    private void loginAdmin() {
        app.loginAdmin();
    }

    private void loginTreasurer() {
        app.ctx.auth.login(PaymentTestData.TREASURER, PaymentTestData.TREASURER_PASSWORD);
    }

    @Test
    @DisplayName("T41 (tự động): khoản thu -> khoản phải thu -> thanh toán một phần rồi đủ -> hủy một thanh toán, tính lại trạng thái -> biên lai -> tự nguyện -> tài khoản")
    void sprint2_end_to_end_on_demo_data() {
        // ---- Bước 0: dữ liệu trình diễn + thủ quỹ (PaymentTestData.demo đăng nhập thủ quỹ) ----
        app = PaymentTestData.demo();
        long a101 = household(app, "A-101");
        long a102 = household(app, "A-102");
        long b201 = household(app, "B-201");

        // ---- Bước 1: Ban quản trị tạo khoản thu bắt buộc (US-16) ----
        loginAdmin();
        Fee fee = app.ctx.fees.create(FeeTestData.mandatory(FEE_NAME, PERIOD));
        assertEquals(FeeStatus.ACTIVE, fee.status());
        assertMoney("7000", fee.unitPrice());
        assertTrue(app.ctx.fees.listSelectable().stream().anyMatch(f -> f.id() == fee.id()), "Khoản mới phải chọn được để sinh / thu");
        ValidationException duplicateFee = assertThrows(ValidationException.class,
                () -> app.ctx.fees.create(FeeTestData.mandatory(" phí  VỆ sinh ", PERIOD)));
        assertTrue(duplicateFee.fieldErrors().size() > 0, "Cùng tên + cùng kỳ (không phân biệt hoa thường) phải bị chặn");
        assertEquals(1, app.ctx.fees.list(null, null).stream().filter(f -> f.name().equals(FEE_NAME)).count());

        // ---- Bước 2: sinh khoản phải thu (US-19, US-20) ----
        ReceivableGeneration generated = app.ctx.receivables.generate(fee.id());
        assertEquals(5, generated.created().size());
        assertTrue(generated.skipped().isEmpty());
        List<Receivable> receivables = app.ctx.receivables.listByFee(fee.id());
        assertEquals(5, receivables.size());
        BigDecimal total = receivables.stream().map(Receivable::amountDue).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertMoney("2773750", total);
        Receivable r101 = app.ctx.receivables.find(a101, fee.id()).orElseThrow();
        assertMoney("507500", r101.amountDue());
        assertMoney("72.50", r101.areaM2());
        assertMoney("7000", r101.unitPrice());
        String explanation = app.ctx.receivables.explain(r101.id()).formula();
        assertTrue(explanation.contains(Money.format(r101.amountDue())), explanation);
        // sinh lại không tạo trùng
        ReceivableGeneration again = app.ctx.receivables.generate(fee.id());
        assertEquals(0, again.created().size());
        assertEquals(5, again.alreadyExisting().size());
        assertEquals(5, app.ctx.receivables.listByFee(fee.id()).size());
        // đổi đơn giá sau khi sinh không làm đổi khoản phải thu đã có (AC-US17-01)
        app.ctx.fees.update(fee.id(), new FeeUpdateForm("9.000", "31/12/2026"));
        assertMoney("507500", app.ctx.receivables.get(r101.id()).amountDue());
        assertMoney("9000", app.ctx.fees.get(fee.id()).unitPrice());
        // hộ mới thêm sau khi đổi giá: sinh lại chỉ tạo phần còn thiếu, theo đơn giá HIỆN HÀNH (9.000 x 75,5 = 679.500), hộ cũ giữ nguyên
        long newHousehold = app.household("Z-999").id();
        ReceivableGeneration partial = app.ctx.receivables.generate(fee.id());
        assertEquals(1, partial.created().size());
        assertEquals(5, partial.alreadyExisting().size());
        assertMoney("679500", app.ctx.receivables.find(newHousehold, fee.id()).orElseThrow().amountDue());
        assertMoney("507500", app.ctx.receivables.find(a101, fee.id()).orElseThrow().amountDue());
        // khoản thu đã được sử dụng thì không xóa được (AC-US17-02), bằng ValidationException chứ không phải lỗi CSDL
        assertThrows(ValidationException.class, () -> app.ctx.fees.delete(fee.id()));
        assertNotNull(app.ctx.fees.get(fee.id()));
        app.ctx.auth.logout();

        // ---- Bước 3: thủ quỹ ghi nhận thanh toán MỘT PHẦN rồi ĐỦ (US-22, US-23) ----
        loginTreasurer();
        assertMoney("507500", balance(a101, fee.id()).remaining());
        assertEquals(CollectionStatus.UNPAID, balance(a101, fee.id()).status());
        long first = app.ctx.payments.record(form(a101, fee.id(), "300.000")).payment().id();
        FeeBalance afterPartial = balance(a101, fee.id());
        assertEquals(CollectionStatus.PARTIAL, afterPartial.status());
        assertMoney("300000", afterPartial.paid());
        assertMoney("207500", afterPartial.remaining());
        assertTrue(app.ctx.payments.outstandingDues(fee.id()).stream().anyMatch(b -> b.householdId() == a101),
                "Đóng một phần vẫn còn trong danh sách nợ");
        // nộp thừa bị từ chối (OQ-05, đề xuất)
        assertThrows(ValidationException.class, () -> app.ctx.payments.record(form(a101, fee.id(), "207.501")));
        long second = app.ctx.payments.record(form(a101, fee.id(), "207.500")).payment().id();
        FeeBalance afterFull = balance(a101, fee.id());
        assertEquals(CollectionStatus.PAID, afterFull.status());
        assertMoney("507500", afterFull.paid());
        assertMoney("0", afterFull.remaining());
        assertFalse(app.ctx.payments.outstandingDues(fee.id()).stream().anyMatch(b -> b.householdId() == a101),
                "Đã đóng đủ thì rời danh sách nợ");
        assertEquals(2, afterFull.paymentCount());
        // đã đóng đủ thì không nhận thêm
        assertThrows(ValidationException.class, () -> app.ctx.payments.record(form(a101, fee.id(), "1.000")));

        // ---- Bước 4: hủy MỘT thanh toán và kiểm tra trạng thái được tính lại (US-26) ----
        PaymentCorrection cancelled = app.ctx.payments.cancel(first, "Ghi nhầm số tiền");
        assertEquals(CollectionStatus.PAID, cancelled.balanceBefore().status());
        assertEquals(CollectionStatus.PARTIAL, cancelled.balanceAfter().status());
        assertMoney("207500", balance(a101, fee.id()).paid());
        assertMoney("300000", balance(a101, fee.id()).remaining());
        assertTrue(app.ctx.payments.outstandingDues(fee.id()).stream().anyMatch(b -> b.householdId() == a101),
                "Sau khi hủy, khoản lại là nợ");
        Payment cancelledPayment = app.ctx.payments.get(first);
        assertEquals(PaymentRecordStatus.CANCELLED, cancelledPayment.status());
        assertMoney("300000", cancelledPayment.amount());
        assertEquals(PaymentRevisionType.CANCEL, cancelled.revision().type());
        assertEquals("Ghi nhầm số tiền", cancelled.revision().reason());
        // hủy rồi nộp bù đủ
        app.ctx.payments.record(form(a101, fee.id(), "300.000"));
        assertEquals(CollectionStatus.PAID, balance(a101, fee.id()).status());
        // thanh toán đã hủy không sửa / hủy lại được
        assertThrows(ValidationException.class, () -> app.ctx.payments.cancel(first, "Hủy lần hai"));
        assertThrows(ValidationException.class,
                () -> app.ctx.payments.edit(first, new PaymentEditForm("100.000", "03/11/2026", PaymentMethod.CASH, "Sửa dòng đã hủy")));

        // ---- Bước 5: sửa số tiền một thanh toán, trạng thái đi theo ----
        PaymentCorrection edited = app.ctx.payments.edit(second,
                new PaymentEditForm("100.000", "03/11/2026", PaymentMethod.BANK_TRANSFER, "Khách chuyển khoản thiếu"));
        assertEquals(CollectionStatus.PAID, edited.balanceBefore().status());
        assertEquals(CollectionStatus.PARTIAL, edited.balanceAfter().status());
        assertMoney("400000", balance(a101, fee.id()).paid());
        assertMoney("107500", balance(a101, fee.id()).remaining());
        assertEquals(List.of(PaymentRevisionType.CANCEL, PaymentRevisionType.EDIT),
                app.ctx.payments.revisions(a101, fee.id()).stream().map(r -> r.type()).toList(),
                "Lịch sử của A-101: một lần hủy rồi một lần sửa, không dòng nào bị mất");

        // ---- Bước 6: biên lai (US-25) ----
        PaymentReceipt cancelledReceipt = app.ctx.payments.receipt(first);
        assertTrue(cancelledReceipt.isCancelled());
        assertTrue(cancelledReceipt.text().contains(PaymentReceipt.CANCELLED_MARK), "Biên lai thanh toán đã hủy phải có dấu ĐÃ HỦY");
        assertTrue(cancelledReceipt.text().contains("Ghi nhầm số tiền"), "Và lý do hủy");
        PaymentReceipt liveReceipt = app.ctx.payments.receipt(second);
        assertFalse(liveReceipt.isCancelled());
        assertFalse(liveReceipt.text().contains(PaymentReceipt.CANCELLED_MARK));
        assertTrue(liveReceipt.text().contains(Money.format(new BigDecimal("100000"))), "Số tiền hiện hành sau khi sửa, định dạng VND: " + liveReceipt.text());
        assertTrue(liveReceipt.text().contains("A-101") && liveReceipt.text().contains(FEE_NAME) && liveReceipt.text().contains(PERIOD));
        assertTrue(liveReceipt.text().contains(PaymentTestData.TREASURER));

        // ---- Bước 7: hộ khác chỉ đóng một phần, tổng nợ khớp ----
        app.ctx.payments.record(form(b201, fee.id(), "200.000"));
        BigDecimal outstanding = app.ctx.payments.outstandingDues(fee.id()).stream().map(FeeBalance::remaining)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        // phải đóng 2.773.750 + 679.500 (hộ Z-999 thêm sau) - đã nộp còn hiệu lực (400.000 của A-101 + 200.000 của B-201)
        assertMoney("2853250", outstanding);

        // ---- Bước 8: khoản tự nguyện được CỘNG vào tổng đóng góp nhưng KHÔNG là nợ (US-21) ----
        Fee charity = PaymentTestData.charity(app);
        BigDecimal debtBefore = app.ctx.payments.totalOutstanding(a102);
        app.ctx.payments.record(form(a102, charity.id(), "75.000"));
        FeeBalance contribution = balance(a102, charity.id());
        assertTrue(contribution.voluntary());
        assertMoney("75000", contribution.paid());
        assertNull(contribution.status(), "Khoản tự nguyện không có trạng thái đóng phí");
        assertMoney(debtBefore.toPlainString(), app.ctx.payments.totalOutstanding(a102));
        assertFalse(app.ctx.payments.outstandingDues(charity.id()).stream().anyMatch(b -> b.householdId() == a102));
        assertFalse(app.ctx.payments.outstandingDues(null).stream().anyMatch(b -> b.feeId() == charity.id()));
        app.ctx.auth.logout();

        // ---- Bước 9: tài khoản (US-41): tạo, đặt lại mật khẩu, vô hiệu hóa; lịch sử còn nguyên ----
        loginAdmin();
        app.ctx.accounts.create("thu.quy.moi", "Thủ quỹ mới", Role.TREASURER, "MatKhau#Moi1234");
        long newId = app.ctx.accounts.listDetailed().stream().filter(a -> a.username().equals("thu.quy.moi")).findFirst().orElseThrow().id();
        app.ctx.accounts.resetPassword(newId, "MatKhau#Dat lai9", "MatKhau#Dat lai9");
        app.ctx.auth.logout();
        assertThrows(LoginFailedException.class, () -> app.ctx.auth.login("thu.quy.moi", "MatKhau#Moi1234"));
        app.ctx.auth.login("thu.quy.moi", "MatKhau#Dat lai9");
        long byNew = app.ctx.payments.record(form(b201, fee.id(), "50.000")).payment().id();
        app.ctx.auth.logout();
        loginAdmin();
        long paymentsBefore = app.countRows("payments");
        app.ctx.accounts.deactivate(newId);
        app.ctx.auth.logout();
        assertThrows(LoginFailedException.class, () -> app.ctx.auth.login("thu.quy.moi", "MatKhau#Dat lai9"));
        loginAdmin();
        assertEquals(AccountStatus.DISABLED, app.ctx.accounts.listDetailed().stream()
                .filter(a -> a.username().equals("thu.quy.moi")).findFirst().orElseThrow().status());
        assertEquals(paymentsBefore, app.countRows("payments"));
        assertEquals("thu.quy.moi", app.ctx.payments.get(byNew).recordedBy(), "Lịch sử của tài khoản bị vô hiệu hóa vẫn còn");
        assertTrue(app.ctx.payments.receipt(byNew).text().contains("thu.quy.moi"));
        // Thủ quỹ cũ không bị ảnh hưởng
        app.ctx.auth.logout();
        loginTreasurer();
        assertEquals(PaymentTestData.TREASURER, app.ctx.session.requireLogin().username());
        assertThrows(AccessDeniedException.class, () -> app.ctx.accounts.listDetailed());
    }
}
// <<< [S2-T41] kết thúc
