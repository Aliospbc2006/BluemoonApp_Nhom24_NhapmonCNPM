package vn.bluemoon.service;

import static vn.bluemoon.service.PaymentTestData.d;
import static vn.bluemoon.service.PaymentTestData.household;
import static vn.bluemoon.service.PaymentTestData.management;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeBalance;

/**
 * [S2-T25] Test AC-US23-01..03 thanh toán một phần trên BỘ DỮ LIỆU TRÌNH DIỄN (xem {@link PaymentTestData}), cùng trạng thái "Đóng một phần" ở
 * truy vấn dùng cho màn hình (T24), nhiều thanh toán cho một khoản phải thu (T23), khóa chống ghi chồng (T19) và điểm nối tính lại cho khối D (T20).
 * "Phí quản lý 11/2026": A-101 phải đóng 507.500, chưa có thanh toán. "Phí dịch vụ 11/2026" có thanh toán giả trong dữ liệu trình diễn.
 */
class PartialPaymentTest {

    // >>> [S2-T25] bắt đầu: dựng bộ dữ liệu trình diễn với thủ quỹ đã đăng nhập
    private TestApp app;
    private Fee management;
    private long a101;
    private ExecutorService executor;

    @BeforeEach
    void setUp() {
        app = PaymentTestData.demoWithManagementReceivables();
        management = management(app);
        a101 = household(app, "A-101");
    }

    @AfterEach
    void tearDown() {
        if (executor != null) {
            executor.shutdownNow();
        }
    }

    private Map<String, FeeBalance> byApartment(List<FeeBalance> balances) {
        return balances.stream().collect(Collectors.toMap(FeeBalance::apartmentNumber, b -> b));
    }
    // <<< [S2-T25] kết thúc






}
