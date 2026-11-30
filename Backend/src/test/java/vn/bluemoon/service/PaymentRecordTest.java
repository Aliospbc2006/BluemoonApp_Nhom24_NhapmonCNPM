package vn.bluemoon.service;

import static vn.bluemoon.service.PaymentTestData.household;
import static vn.bluemoon.service.PaymentTestData.management;


import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.model.Fee;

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





}
