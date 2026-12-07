package vn.bluemoon.service;

import vn.bluemoon.TestApp;
import vn.bluemoon.db.SchemaLoader;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.Role;

/**
 * [S3-T29] CSDL H2 mới chỉ có bộ dữ liệu giả LỚN ({@code 92_du_lieu_lon.sql}: 500 hộ, 2.000 nhân khẩu, 2.000 khoản phải thu, thanh toán đủ các trạng thái),
 * KHÔNG có bộ dữ liệu giả nhỏ (A-101...), và một tài khoản Thủ quỹ đã đăng nhập. Mỗi lần gọi nạp lại từ đầu (khoảng vài giây), nên test nên dùng
 * một lần cho cả lớp ({@code @BeforeAll}) khi chỉ đọc.
 */
final class LargeDemoTestData {

    // >>> [S3-T29] bắt đầu: dựng sẵn bộ dữ liệu giả LỚN (500 hộ) cho test dữ liệu lớn và test đo thời gian phản hồi
    /** Các con số của bộ dữ liệu, đọc từ dòng tổng cộng ở đầu file {@code Database/92_du_lieu_lon.sql} (do tools/gen_large_demo.js sinh ra). */
    static final int HOUSEHOLDS = 500;
    static final int RESIDENTS = 2000;
    static final int RECEIVABLES = 2000;
    static final int ACTIVE_PAYMENTS = 2225;
    static final int CANCELLED_PAYMENTS = 415;
    static final long TOTAL_DUE = 400_150_000L;
    static final long TOTAL_PAID_ACTIVE = 283_880_000L;

    private LargeDemoTestData() {
    }

    /** CSDL trống đã nạp dữ liệu lớn, đăng nhập Thủ quỹ. */
    static TestApp treasurer() {
        TestApp app = TestApp.create();
        SchemaLoader.loadLargeDemoData(app.db);
        app.addAccount(PaymentTestData.TREASURER, Role.TREASURER, PaymentTestData.TREASURER_PASSWORD);
        app.ctx.auth.login(PaymentTestData.TREASURER, PaymentTestData.TREASURER_PASSWORD);
        return app;
    }

    /** Khoản thu của bộ dữ liệu lớn theo tên và kỳ, ví dụ ("Phí vệ sinh", "11/2026"). */
    static Fee fee(TestApp app, String name, String period) {
        return PaymentTestData.fee(app, name, period);
    }

    /** Một số nguyên từ một câu SELECT trả về một giá trị (dùng để đếm / cộng trực tiếp trong CSDL). */
    static long scalar(TestApp app, String sql) {
        return app.db.read(c -> {
            try (var st = c.createStatement(); var rs = st.executeQuery(sql)) {
                rs.next();
                return rs.getLong(1);
            }
        });
    }
    // <<< [S3-T29] kết thúc
}
