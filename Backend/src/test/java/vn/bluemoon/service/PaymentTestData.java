package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;

import vn.bluemoon.TestApp;
import vn.bluemoon.db.SchemaLoader;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.PaymentMethod;
import vn.bluemoon.model.Role;

// >>> [S2-T22][S2-T25][S2-T28] bắt đầu: dữ liệu và hàm hỗ trợ dùng chung cho test thanh toán (bộ dữ liệu trình diễn + thủ quỹ đã đăng nhập)
/**
 * [S2-T22][S2-T25][S2-T28] Dựng sẵn bộ dữ liệu trình diễn (90_ + 91_) cho test thanh toán:
 * <ul>
 * <li>5 hộ A-101 72,50 m2; A-102 65,00; B-201 90,00; B-202 58,75; C-301 110,00.</li>
 * <li>"Phí dịch vụ 11/2026" (5.000 đ/m2) đã có khoản phải thu VÀ thanh toán giả: A-101 đã đóng đủ 362.500; A-102 đóng 100.000/325.000;
 * B-201 đóng 200.000 + 100.000 /450.000; B-202 và C-301 chưa đóng.</li>
 * <li>"Phí quản lý 11/2026" (7.000 đ/m2): {@link #demoWithManagementReceivables} đã sinh khoản phải thu, CHƯA có thanh toán nào:
 * A-101 507.500; A-102 455.000; B-201 630.000; B-202 411.250; C-301 770.000.</li>
 * <li>"Quỹ từ thiện - Đợt Tết 2027" (tự nguyện): A-101 đóng góp 200.000, B-202 đóng góp 50.000.</li>
 * </ul>
 */
final class PaymentTestData {

    static final String TREASURER = "thu.quy";
    static final String TREASURER_PASSWORD = "MatKhau#Thuquy1";

    private PaymentTestData() {
    }

    /** Dữ liệu trình diễn đã nạp, đăng nhập bằng THỦ QUỸ. Phí quản lý 11/2026 CHƯA sinh khoản phải thu. */
    static TestApp demo() {
        TestApp app = TestApp.create();
        app.loginAdmin();
        SchemaLoader.loadDemoData(app.db);
        app.addAccount(TREASURER, Role.TREASURER, TREASURER_PASSWORD);
        app.ctx.auth.login(TREASURER, TREASURER_PASSWORD);
        return app;
    }

    /** Như {@link #demo()} nhưng đã sinh khoản phải thu "Phí quản lý 11/2026" cho 5 hộ (bằng quản trị), rồi đăng nhập lại bằng thủ quỹ. */
    static TestApp demoWithManagementReceivables() {
        TestApp app = demo();
        app.loginAdmin();
        app.ctx.receivables.generate(fee(app, "Phí quản lý", "11/2026").id());
        app.ctx.auth.login(TREASURER, TREASURER_PASSWORD);
        return app;
    }

    static Fee fee(TestApp app, String name, String period) {
        return app.ctx.fees.list(null, null).stream()
                .filter(f -> f.name().equals(name) && f.period().equals(period)).findFirst().orElseThrow();
    }

    static Fee management(TestApp app) {
        return fee(app, "Phí quản lý", "11/2026");
    }

    static Fee service(TestApp app) {
        return fee(app, "Phí dịch vụ", "11/2026");
    }

    static Fee charity(TestApp app) {
        return fee(app, "Quỹ từ thiện", "Đợt Tết 2027");
    }

    static long household(TestApp app, String apartment) {
        return app.ctx.households.search(apartment).stream()
                .filter(h -> h.apartmentNumber().equals(apartment)).findFirst().orElseThrow().id();
    }

    /** Form hợp lệ: nộp ngày 03/11/2026 (hôm nay của đồng hồ kiểm thử), tiền mặt. */
    static PaymentForm form(long householdId, long feeId, String amountText) {
        return new PaymentForm(householdId, feeId, amountText, "03/11/2026", PaymentMethod.CASH);
    }

    static BigDecimal d(String value) {
        return new BigDecimal(value);
    }

    static void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, d(expected).compareTo(actual), "Mong đợi " + expected + " nhưng là " + actual);
    }
}
// <<< [S2-T22][S2-T25][S2-T28] kết thúc
