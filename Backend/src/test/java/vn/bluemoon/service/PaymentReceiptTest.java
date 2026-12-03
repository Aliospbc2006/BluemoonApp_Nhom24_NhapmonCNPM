package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.bluemoon.service.PaymentTestData.charity;
import static vn.bluemoon.service.PaymentTestData.household;
import static vn.bluemoon.service.PaymentTestData.management;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.PaymentMethod;

/**
 * [S2-T36] Test AC-US25-01 và AC-US25-03 biên lai của một thanh toán trên BỘ DỮ LIỆU TRÌNH DIỄN (xem {@link PaymentTestData}), thủ quỹ đã
 * đăng nhập. AC-US25-02 (thanh toán gộp nhiều khoản) KHÔNG được kiểm thử: chưa có thanh toán gộp trong Sprint 2 (US-24 không nằm trong
 * danh sách task), xem Ket_Qua_Kiem_Thu_S2.md. Mẫu biên lai là ĐỀ XUẤT chờ PO (OQ-06): test kiểm tra NỘI DUNG (các trường), không kiểm tra bố cục.
 */
class PaymentReceiptTest {

    // >>> [S2-T36] bắt đầu: dựng bộ dữ liệu trình diễn với thủ quỹ đã đăng nhập
    private TestApp app;
    private Fee management;
    private long a101;

    @BeforeEach
    void setUp() {
        app = PaymentTestData.demoWithManagementReceivables();
        management = management(app);
        a101 = household(app, "A-101");
    }

    private long pay(String amount) {
        return app.ctx.payments.record(new PaymentForm(a101, management.id(), amount, "02/11/2026", PaymentMethod.BANK_TRANSFER))
                .payment().id();
    }
    // <<< [S2-T36] kết thúc

    // >>> [S2-T36] bắt đầu: test AC-US25-01 biên lai hiển thị số căn hộ, khoản thu, kỳ, số tiền, ngày nộp, người thu và cơ sở tính
    @Test
    @DisplayName("AC-US25-01: biên lai hiển thị số căn hộ, khoản thu, kỳ, số tiền, ngày nộp, người thu và cơ sở tính; không có dấu Đã hủy")
    void ac_US25_01_receipt_shows_apartment_fee_period_amount_date_collector_and_basis() {
        long id = pay("100.000");

        PaymentReceipt receipt = app.ctx.payments.receipt(id);
        String text = receipt.text();

        assertTrue(text.contains("A-101"), text);
        assertTrue(text.contains("Phí quản lý"), text);
        assertTrue(text.contains("11/2026"), text);
        assertTrue(text.contains("100.000 đ"), text);
        assertTrue(text.contains("02/11/2026"), text);
        assertTrue(text.contains("Chuyển khoản"), text);
        assertTrue(text.contains(PaymentTestData.TREASURER), "Người thu: " + text);
        assertTrue(text.contains("72,5 m² × 7.000 đ/m² = 507.500 đ"), "Cơ sở tính: " + text);
        assertTrue(text.contains(receipt.number()), text);
        assertEquals("BL-" + String.format("%06d", id), receipt.number());
        assertFalse(receipt.isCancelled());
        assertFalse(text.contains(PaymentReceipt.CANCELLED_MARK), "Thanh toán còn hiệu lực không được mang dấu Đã hủy: " + text);
    }

    @Test
    @DisplayName("AC-US25-01: biên lai của đóng góp tự nguyện ghi rõ là tự nguyện, không có số phải đóng")
    void ac_US25_01_voluntary_receipt_states_voluntary_basis() {
        Fee charity = charity(app);
        long id = app.ctx.payments.record(new PaymentForm(household(app, "C-301"), charity.id(), "50.000", "03/11/2026",
                PaymentMethod.CASH)).payment().id();

        String text = app.ctx.payments.receipt(id).text();

        assertTrue(text.contains("C-301"), text);
        assertTrue(text.contains("Quỹ từ thiện"), text);
        assertTrue(text.contains("50.000 đ"), text);
        assertTrue(text.contains("Đóng góp tự nguyện"), text);
    }

    @Test
    @DisplayName("AC-US25-01: biên lai của thanh toán đã sửa hiện giá trị mới và ghi chú đã sửa")
    void ac_US25_01_receipt_of_edited_payment_shows_new_values_and_edit_note() {
        long id = pay("100.000");
        app.ctx.payments.edit(id, new PaymentEditForm("120.000", "02/11/2026", PaymentMethod.BANK_TRANSFER, "Nhập thiếu"));

        String text = app.ctx.payments.receipt(id).text();

        assertTrue(text.contains("120.000 đ"), text);
        assertFalse(text.contains("Số tiền     : 100.000 đ"), "Biên lai không còn hiện số tiền cũ: " + text);
        assertTrue(text.contains("đã được sửa 1 lần"), text);
        assertFalse(text.contains(PaymentReceipt.CANCELLED_MARK));
    }
    // <<< [S2-T36] kết thúc

    // >>> [S2-T36] bắt đầu: test AC-US25-03 biên lai của thanh toán đã hủy được đánh dấu rõ
    @Test
    @DisplayName("AC-US25-03: biên lai của thanh toán đã hủy được đánh dấu rõ ĐÃ HỦY, kèm lý do, người hủy và vẫn có đủ các trường")
    void ac_US25_03_cancelled_receipt_is_clearly_marked() {
        long id = pay("100.000");
        app.ctx.payments.cancel(id, "Ghi nhầm hộ");

        PaymentReceipt receipt = app.ctx.payments.receipt(id);
        String text = receipt.text();

        assertTrue(receipt.isCancelled());
        assertTrue(text.contains(PaymentReceipt.CANCELLED_MARK), text);
        assertEquals("ĐÃ HỦY", PaymentReceipt.CANCELLED_MARK);
        assertTrue(receipt.lines().get(3).contains("ĐÃ HỦY"), "Dấu nằm ngay dưới tiêu đề: " + text);
        assertTrue(text.contains("KHÔNG CÒN GIÁ TRỊ"), text);
        assertTrue(text.contains("Lý do hủy   : Ghi nhầm hộ"), text);
        assertTrue(text.contains("Hủy bởi     : " + PaymentTestData.TREASURER), text);
        assertTrue(text.contains("A-101") && text.contains("100.000 đ") && text.contains("Phí quản lý"), "Vẫn có đủ trường gốc: " + text);
        assertTrue(text.stripTrailing().endsWith("*** ĐÃ HỦY ***"), "Dấu lặp lại ở cuối: " + text);
    }
    // <<< [S2-T36] kết thúc

    // >>> [S2-T36] bắt đầu: test biên lai cần đăng nhập và đúng quyền, mã không tồn tại
    @Test
    @DisplayName("Quyền: chưa đăng nhập không dựng được biên lai; mã thanh toán không tồn tại báo không tìm thấy")
    void receipt_requires_login_and_existing_payment() {
        long id = pay("100.000");
        assertThrows(NotFoundException.class, () -> app.ctx.payments.receipt(999_999));

        app.ctx.auth.logout();

        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.payments.receipt(id));
        assertTrue(PermissionMatrix.allows(vn.bluemoon.model.Role.TREASURER, Permission.PAYMENT_RECORD));
    }
    // <<< [S2-T36] kết thúc
}
