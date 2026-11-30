package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.db.SchemaLoader;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.Receivable;

/**
 * [S2-T14] Test AC-US19 sinh khoản phải thu trên BỘ DỮ LIỆU TRÌNH DIỄN (90_du_lieu_gia.sql + 91_du_lieu_gia_s2.sql):
 * 5 hộ (A-101 72,50 m2; A-102 65,00; B-201 90,00; B-202 58,75; C-301 110,00), "Phí quản lý 11/2026" 7.000 đ/m2 CHƯA sinh,
 * "Phí dịch vụ 11/2026" 5.000 đ/m2 ĐÃ sinh sẵn cho 5 hộ, "Phí gửi xe 11/2026" cố định 120.000 đ/hộ, "Quỹ từ thiện" tự nguyện,
 * "Phí quản lý 10/2026" đã ngừng áp dụng.
 *
 * <p>AC-US19-03: bảng households của Sprint 1 có {@code area_m2 NOT NULL} và {@code CHECK (area_m2 > 0)} nên với lược đồ thật KHÔNG thể có hộ
 * thiếu / bằng 0 diện tích. Test nới ràng buộc này TRÊN H2 (ALTER TABLE ngay trong test, không có trong script Database) để mô phỏng dữ liệu cũ
 * hoặc bị sửa trực tiếp trong CSDL, và chứng minh service vẫn phòng thủ.
 */
class ReceivableGenerateTest {

    // >>> [S2-T14] bắt đầu: dựng bộ dữ liệu trình diễn và các hàm hỗ trợ
    private TestApp app;

    @BeforeEach
    void setUp() {
        app = TestApp.create();
        app.loginAdmin();
        SchemaLoader.loadDemoData(app.db);
    }

    private Fee fee(String name, String period) {
        return app.ctx.fees.list(null, null).stream()
                .filter(f -> f.name().equals(name) && f.period().equals(period)).findFirst().orElseThrow();
    }

    private Fee management() {
        return fee("Phí quản lý", "11/2026");
    }

    private static BigDecimal d(String value) {
        return new BigDecimal(value);
    }

    private static void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, d(expected).compareTo(actual), "Mong đợi " + expected + " nhưng là " + actual);
    }

    private Map<String, Receivable> byApartment(List<Receivable> list) {
        return list.stream().collect(Collectors.toMap(Receivable::apartmentNumber, r -> r));
    }

    /** Nới ràng buộc diện tích của bảng households (chỉ trên H2 trong test) để mô phỏng dữ liệu không hợp lệ. */
    private void relaxAreaConstraint() {
        app.db.inTransaction(c -> {
            try (var st = c.createStatement()) {
                st.execute("ALTER TABLE households DROP CONSTRAINT ck_households_area");
                st.execute("ALTER TABLE households ALTER COLUMN area_m2 SET NULL");
            }
            return null;
        });
    }

    private void setArea(String apartment, String area) {
        app.db.inTransaction(c -> {
            try (var st = c.createStatement()) {
                st.execute("UPDATE households SET area_m2 = " + area + " WHERE apartment_number = '" + apartment + "'");
            }
            return null;
        });
    }
    // <<< [S2-T14] kết thúc




}
