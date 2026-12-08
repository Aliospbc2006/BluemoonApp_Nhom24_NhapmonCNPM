package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.db.SchemaLoader;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeCalcBasis;
import vn.bluemoon.model.FeeType;
import vn.bluemoon.model.Receivable;
import vn.bluemoon.model.Role;

/**
 * [S2-T16] Test AC-US20 diễn giải cách tính khoản phải thu (chuỗi diễn giải sinh ở [S2-T15]) trên bộ dữ liệu trình diễn.
 * Màn hình Swing của T15 chỉ hiển thị chuỗi này; test kiểm tra chuỗi do service sinh, chưa kiểm tra hiển thị.
 */
class ReceivableExplainTest {

    // >>> [S2-T16] bắt đầu: dựng dữ liệu trình diễn và hàm hỗ trợ cho test AC-US20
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

    private Receivable receivable(Fee fee, String apartment) {
        return app.ctx.receivables.listByFee(fee.id()).stream()
                .filter(r -> r.apartmentNumber().equals(apartment)).findFirst().orElseThrow();
    }
    // <<< [S2-T16] kết thúc

    // >>> [S2-T16] bắt đầu: test AC-US20-01 hiển thị tên khoản thu, kỳ, diện tích, đơn giá và số tiền kết quả
    @Test
    @DisplayName("AC-US20-01: diễn giải có tên khoản thu, kỳ thu, diện tích, đơn giá và số tiền kết quả")
    void ac_US20_01_explanation_shows_all_inputs_and_result() {
        Fee dichVu = fee("Phí dịch vụ", "11/2026");
        Receivable r = receivable(dichVu, "A-101");

        ReceivableExplanation explanation = app.ctx.receivables.explain(r.id());
        String text = explanation.text();

        assertTrue(text.contains("Phí dịch vụ"), text);
        assertTrue(text.contains("11/2026"), text);
        assertTrue(text.contains("72,5 m²"), text);
        assertTrue(text.contains("5.000 đ/m²"), text);
        assertTrue(text.contains("362.500 đ"), text);   // 72,5 x 5.000
        assertEquals("72,5 m² × 5.000 đ/m² = 362.500 đ", explanation.formula());
        assertEquals("Phí dịch vụ - kỳ 11/2026", explanation.title());
        assertTrue(text.contains("A-101"), text);
        assertTrue(explanation.lines().contains("Số tiền phải đóng: 362.500 đ"), text);
    }

    @Test
    @DisplayName("AC-US20-01: kết quả có phần lẻ được ghi rõ kết quả gốc, quy tắc làm tròn và số tiền sau làm tròn")
    void ac_US20_01_explanation_describes_rounding() {
        Fee fee = app.ctx.fees.create(new FeeForm("Phí vệ sinh", FeeType.MANDATORY, "11/2026", FeeCalcBasis.PER_M2,
                "6.543,21", "30/11/2026"));
        app.ctx.receivables.generate(fee.id());

        ReceivableExplanation explanation = app.ctx.receivables.explain(receivable(fee, "A-101").id());

        assertEquals("72,5 m² × 6.543,21 đ/m² = 474.383 đ", explanation.formula());
        assertTrue(explanation.roundingNote().contains("474.382,725"), explanation.roundingNote());
    // <<< [S2-T16] kết thúc
    // >>> [S3-T33] bắt đầu: ghi chú làm tròn nêu mô tả tiếng Việt của quy tắc và không còn mã nội bộ (rà soát R-02)
        assertTrue(explanation.roundingNote().contains(vn.bluemoon.model.RoundingRule.VND_HALF_UP.description()), explanation.roundingNote());
        assertFalse(explanation.roundingNote().contains("VND_HALF_UP"), explanation.roundingNote());
    // <<< [S3-T33] kết thúc
    // >>> [S2-T16] bắt đầu: tiếp tục test AC-US20-01 (số tiền sau làm tròn)
        assertTrue(explanation.roundingNote().contains("474.383 đ"), explanation.roundingNote());
    }

    @Test
    @DisplayName("AC-US20-01: khoản cố định mỗi hộ được diễn giải không có diện tích")
    void ac_US20_01_fixed_fee_explanation_has_no_area() {
        Fee xe = fee("Phí gửi xe", "11/2026");
        app.ctx.receivables.generate(xe.id());

        ReceivableExplanation explanation = app.ctx.receivables.explain(receivable(xe, "A-101").id());

        assertEquals("Số tiền cố định mỗi hộ = 120.000 đ", explanation.formula());
        assertTrue(explanation.text().contains("120.000 đ/hộ"), explanation.text());
        assertFalse(explanation.text().contains("m²"), explanation.text());
        assertTrue(explanation.text().contains("Số tiền phải đóng: 120.000 đ"));
    }

    @Test
    @DisplayName("AC-US20-01: Thủ quỹ xem được diễn giải; chưa đăng nhập thì bị chặn; mã không tồn tại báo không tìm thấy")
    void ac_US20_01_treasurer_can_view_and_anonymous_cannot() {
        long id = receivable(fee("Phí dịch vụ", "11/2026"), "B-202").id();
        app.ctx.auth.logout();
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.receivables.explain(id));

        app.addAccount("thu.quy", Role.TREASURER, "MatKhau#Thuquy1");
        app.ctx.auth.login("thu.quy", "MatKhau#Thuquy1");
        assertTrue(app.ctx.receivables.explain(id).text().contains("58,75 m²"));
        assertThrows(NotFoundException.class, () -> app.ctx.receivables.explain(999999));
    }
    // <<< [S2-T16] kết thúc

    // >>> [S2-T16] bắt đầu: test AC-US20-02 đơn giá (và diện tích) đã dùng lúc sinh vẫn hiển thị sau khi đổi
    @Test
    @DisplayName("AC-US20-02: đổi đơn giá sau khi sinh thì diễn giải vẫn hiện đơn giá đã dùng lúc sinh")
    void ac_US20_02_explanation_keeps_price_used_at_generation() {
        Fee dichVu = fee("Phí dịch vụ", "11/2026");
        long id = receivable(dichVu, "A-101").id();
        String before = app.ctx.receivables.explain(id).text();

        app.clock.advance(Duration.ofHours(3));
        app.ctx.fees.update(dichVu.id(), new FeeUpdateForm("9.000", "30/11/2026"));
        assertEquals(0, new java.math.BigDecimal("9000").compareTo(app.ctx.fees.get(dichVu.id()).unitPrice()));

        ReceivableExplanation after = app.ctx.receivables.explain(id);
        assertEquals(before, after.text());
        assertTrue(after.text().contains("5.000 đ/m²"), after.text());
        assertFalse(after.text().contains("9.000"), after.text());
        assertTrue(after.text().contains("362.500 đ"), after.text());
    }

    @Test
    @DisplayName("AC-US20-02: sửa diện tích hộ sau khi sinh thì diễn giải vẫn hiện diện tích đã dùng lúc sinh")
    void ac_US20_02_explanation_keeps_area_used_at_generation() {
        Fee dichVu = fee("Phí dịch vụ", "11/2026");
        Receivable r = receivable(dichVu, "A-101");
        app.ctx.households.update(r.householdId(), new HouseholdForm("A-101", "Nguyễn Văn Mẫu", "100", "0900000001"));

        ReceivableExplanation after = app.ctx.receivables.explain(r.id());

        assertTrue(after.text().contains("72,5 m²"), after.text());
        assertFalse(after.text().contains("100 m²"), after.text());
        assertTrue(after.text().contains("362.500 đ"), after.text());
    }

    @Test
    @DisplayName("AC-US20-02: khoản sinh sau khi đổi giá hiển thị đơn giá mới, khoản sinh trước hiển thị đơn giá cũ")
    void ac_US20_02_each_receivable_shows_its_own_generation_price() {
        Fee fee = app.ctx.fees.create(FeeTestData.mandatory("Phí vệ sinh", "11/2026"));  // 7.000 đ/m²
        app.ctx.receivables.generate(fee.id());
        app.clock.advance(Duration.ofHours(1));
        app.ctx.fees.update(fee.id(), new FeeUpdateForm("8.000", "30/11/2026"));
        app.ctx.households.create(new HouseholdForm("D-401", "Chủ Mới", "50", "0900000009"));
        app.ctx.receivables.generate(fee.id());

        String oldText = app.ctx.receivables.explain(receivable(fee, "A-101").id()).text();
        String newText = app.ctx.receivables.explain(receivable(fee, "D-401").id()).text();

        assertTrue(oldText.contains("7.000 đ/m²"), oldText);
        assertTrue(newText.contains("8.000 đ/m²"), newText);
        assertTrue(newText.contains("400.000 đ"), newText);
        List<String> lines = app.ctx.receivables.explain(receivable(fee, "D-401").id()).lines();
        assertEquals("Khoản thu: Phí vệ sinh", lines.get(0));
        assertEquals("Kỳ thu: 11/2026", lines.get(1));
    }
    // <<< [S2-T16] kết thúc
}
