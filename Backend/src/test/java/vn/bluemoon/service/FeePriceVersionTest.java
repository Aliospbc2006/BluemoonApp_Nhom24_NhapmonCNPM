package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.db.SchemaLoader;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeePriceVersion;
import vn.bluemoon.model.FeeStatus;
import vn.bluemoon.model.FeeType;

/**
 * [S2-T05] Test quy tắc dữ liệu của phiên bản đơn giá: đơn giá có hiệu lực theo thời điểm, đơn giá hiện hành luôn khớp
 * cột fees.unit_price, dữ liệu giả của Sprint 2 nạp được. Đồng hồ giả bắt đầu 03/11/2026 10:00 (giờ Việt Nam).
 */
class FeePriceVersionTest {

    // >>> [S2-T05] bắt đầu: test phiên bản đơn giá theo thời điểm và dữ liệu giả Sprint 2
    private TestApp app;

    @BeforeEach
    void setUp() {
        app = TestApp.create();
        app.loginAdmin();
    }

    private static void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual), "Mong đợi " + expected + " nhưng là " + actual);
    }

    private BigDecimal priceAt(long feeId, LocalDateTime at) {
        return app.db.read(c -> app.ctx.fees.unitPriceAt(c, feeId, at)).orElseThrow();
    }

    @Test
    @DisplayName("T05: đơn giá tại một thời điểm là phiên bản có hiệu lực mới nhất tính đến thời điểm đó")
    void price_at_returns_version_effective_at_that_time() {
        Fee fee = app.ctx.fees.create(FeeTestData.mandatory("Phí quản lý", "11/2026"));   // 7.000 lúc 10:00
        LocalDateTime t0 = LocalDateTime.now(app.clock).withNano(0);
        app.clock.advance(Duration.ofDays(10));
        app.ctx.fees.update(fee.id(), new FeeUpdateForm("8.000", "30/11/2026"));
        app.clock.advance(Duration.ofDays(10));
        app.ctx.fees.update(fee.id(), new FeeUpdateForm("9.000", "30/11/2026"));

        assertMoney("7000", priceAt(fee.id(), t0));
        assertMoney("7000", priceAt(fee.id(), t0.plusDays(9)));
        assertMoney("8000", priceAt(fee.id(), t0.plusDays(10)));
        assertMoney("8000", priceAt(fee.id(), t0.plusDays(19)));
        assertMoney("9000", priceAt(fee.id(), t0.plusDays(20)));
        assertMoney("9000", app.ctx.fees.currentUnitPrice(fee.id()).orElseThrow());
        assertTrue(app.db.read(c -> app.ctx.fees.unitPriceAt(c, fee.id(), t0.minusSeconds(1))).isEmpty(),
                "Trước phiên bản đầu tiên thì chưa có đơn giá");
    }

    @Test
    @DisplayName("T05: hai lần đổi giá trong cùng một giây thì lần sau thắng (cùng thời điểm, id lớn hơn)")
    void same_instant_changes_resolve_by_id() {
        Fee fee = app.ctx.fees.create(FeeTestData.mandatory("Phí quản lý", "11/2026"));
        app.ctx.fees.update(fee.id(), new FeeUpdateForm("8000", "30/11/2026"));
        app.ctx.fees.update(fee.id(), new FeeUpdateForm("9000", "30/11/2026"));

        assertMoney("9000", app.ctx.fees.currentUnitPrice(fee.id()).orElseThrow());
        assertEquals(3, app.ctx.fees.priceHistory(fee.id()).size());
    }

    @Test
    @DisplayName("T05: đồng hồ máy bị chỉnh lùi thì phiên bản mới không có hiệu lực sớm hơn phiên bản trước")
    void effective_from_never_moves_backwards() {
        Fee fee = app.ctx.fees.create(FeeTestData.mandatory("Phí quản lý", "11/2026"));
        app.clock.advance(Duration.ofHours(5));
        app.ctx.fees.update(fee.id(), new FeeUpdateForm("8000", "30/11/2026"));
        app.clock.advance(Duration.ofHours(-3));
        app.ctx.fees.update(fee.id(), new FeeUpdateForm("9000", "30/11/2026"));

        List<FeePriceVersion> history = app.ctx.fees.priceHistory(fee.id());
        for (int i = 1; i < history.size(); i++) {
            assertTrue(!history.get(i).effectiveFrom().isBefore(history.get(i - 1).effectiveFrom()));
        }
        assertMoney("9000", history.get(history.size() - 1).unitPrice());
    }

    @Test
    @DisplayName("T05: cột fees.unit_price luôn bằng phiên bản đơn giá mới nhất sau mỗi lần tạo / đổi giá")
    void fee_unit_price_always_equals_latest_version() {
        Fee fee = app.ctx.fees.create(FeeTestData.mandatory("Phí quản lý", "11/2026"));
        for (String price : List.of("8000", "8000", "7.500", "12.000")) {
            app.clock.advance(Duration.ofMinutes(1));
            app.ctx.fees.update(fee.id(), new FeeUpdateForm(price, "30/11/2026"));
            List<FeePriceVersion> history = app.ctx.fees.priceHistory(fee.id());
            assertEquals(0, app.ctx.fees.get(fee.id()).unitPrice().compareTo(history.get(history.size() - 1).unitPrice()));
        }
        assertEquals(4, app.ctx.fees.priceHistory(fee.id()).size(), "7.000, 8.000, 7.500, 12.000 (lần nhập lại 8.000 không tạo thêm)");
    }

    @Test
    @DisplayName("T05: mỗi khoản thu có lịch sử đơn giá riêng")
    void price_history_is_per_fee() {
        Fee a = app.ctx.fees.create(FeeTestData.mandatory("Phí quản lý", "11/2026"));
        Fee b = app.ctx.fees.create(FeeTestData.mandatory("Phí dịch vụ", "11/2026"));
        app.clock.advance(Duration.ofMinutes(1));
        app.ctx.fees.update(a.id(), new FeeUpdateForm("8000", "30/11/2026"));
        assertEquals(2, app.ctx.fees.priceHistory(a.id()).size());
        assertEquals(1, app.ctx.fees.priceHistory(b.id()).size());
        assertMoney("7000", app.ctx.fees.currentUnitPrice(b.id()).orElseThrow());
    }

    @Test
    @DisplayName("T01/T05: nạp dữ liệu giả Sprint 2 được khoản thu và phiên bản đơn giá, đúng theo thời điểm")
    void demo_data_s2_loads_fees_and_price_versions() {
        SchemaLoader.loadDemoData(app.db);

        assertEquals(5, app.countRows("fees"));
        assertEquals(5, app.countRows("fee_price_versions"));
        List<Fee> all = app.ctx.fees.list(null, null);
        Fee management = all.stream().filter(f -> f.name().equals("Phí quản lý") && f.period().equals("11/2026"))
                .findFirst().orElseThrow();
        assertMoney("7000", management.unitPrice());
        assertMoney("7000", app.ctx.fees.currentUnitPrice(management.id()).orElseThrow());
        assertMoney("6500", priceAt(management.id(), LocalDateTime.of(2026, 10, 1, 12, 0)));
        assertEquals(1, all.stream().filter(f -> f.type() == FeeType.VOLUNTARY).count());
        assertEquals(1, all.stream().filter(f -> f.status() == FeeStatus.INACTIVE).count());
        assertEquals(4, app.ctx.fees.listSelectable().size());
    }
    // <<< [S2-T05] kết thúc
}
