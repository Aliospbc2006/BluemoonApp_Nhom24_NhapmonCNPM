package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.db.SchemaLoader;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeCalcBasis;
import vn.bluemoon.model.Receivable;
import vn.bluemoon.model.Role;
import vn.bluemoon.model.RoundingRule;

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

    // >>> [S2-T14] bắt đầu: test AC-US19-01 mỗi hộ nhận số tiền bằng diện tích nhân đơn giá
    @Test
    @DisplayName("AC-US19-01: mỗi hộ nhận số tiền bằng diện tích nhân đơn giá, diện tích và đơn giá được chụp lại")
    void ac_US19_01_each_household_gets_area_times_price() {
        ReceivableGeneration result = app.ctx.receivables.generate(management().id());

        assertEquals(5, result.created().size());
        assertTrue(result.alreadyExisting().isEmpty());
        assertTrue(result.skipped().isEmpty());
        assertFalse(result.hasWarnings());
        assertEquals(10, app.countRows("receivables"));  // 5 dòng mới + 5 dòng của Phí dịch vụ đã có sẵn trong dữ liệu trình diễn

        Map<String, Receivable> rows = byApartment(app.ctx.receivables.listByFee(management().id()));
        assertEquals(5, rows.size());
        assertMoney("507500", rows.get("A-101").amountDue());   // 72,50 x 7.000
        assertMoney("455000", rows.get("A-102").amountDue());   // 65 x 7.000
        assertMoney("630000", rows.get("B-201").amountDue());   // 90 x 7.000
        assertMoney("411250", rows.get("B-202").amountDue());   // 58,75 x 7.000
        assertMoney("770000", rows.get("C-301").amountDue());   // 110 x 7.000
        for (Receivable r : rows.values()) {
            assertMoney("7000", r.unitPrice());                 // đơn giá hiện hành được chụp
            assertEquals(FeeCalcBasis.PER_M2, r.calcBasis());
            assertEquals(RoundingRule.VND_HALF_UP, r.roundingRule());
            assertEquals("11/2026", r.period());
            assertEquals(0, r.areaM2().multiply(r.unitPrice()).compareTo(r.amountDue()));
        }
        assertMoney("72.50", rows.get("A-101").areaM2());
    }

    @Test
    @DisplayName("AC-US19-01: số tiền có phần lẻ được làm tròn về đồng nguyên theo quy tắc mặc định (HALF_UP)")
    void ac_US19_01_fractional_amounts_are_rounded() {
        Fee fee = app.ctx.fees.create(new FeeForm("Phí vệ sinh", vn.bluemoon.model.FeeType.MANDATORY, "11/2026",
                FeeCalcBasis.PER_M2, "6.543,21", "30/11/2026"));
        ReceivableGeneration result = app.ctx.receivables.generate(fee.id());

        assertEquals(5, result.created().size());
        Map<String, Receivable> rows = byApartment(app.ctx.receivables.listByFee(fee.id()));
        assertMoney("474383", rows.get("A-101").amountDue());   // 72,50 x 6.543,21 = 474.382,725
        for (Receivable r : rows.values()) {
            BigDecimal expected = r.areaM2().multiply(d("6543.21")).setScale(0, RoundingMode.HALF_UP);
            assertEquals(0, expected.compareTo(r.amountDue()), r.apartmentNumber());
            assertEquals(2, r.amountDue().scale());
            assertEquals(0, r.amountDue().remainder(BigDecimal.ONE).signum(), "Số tiền phải là đồng nguyên");
        }
    }

    @Test
    @DisplayName("AC-US19-01: khoản thu cố định mỗi hộ (FIXED) lấy đơn giá làm số tiền, không chụp diện tích")
    void ac_US19_01_fixed_fee_uses_price_as_amount() {
        ReceivableGeneration result = app.ctx.receivables.generate(fee("Phí gửi xe", "11/2026").id());

        assertEquals(5, result.created().size());
        for (Receivable r : result.created()) {
            assertMoney("120000", r.amountDue());
            assertNull(r.areaM2(), "FIXED không dùng diện tích nên không chụp");
            assertEquals(FeeCalcBasis.FIXED, r.calcBasis());
        }
    }

    @Test
    @DisplayName("AC-US19-01: khoản thu tự nguyện và khoản thu đã ngừng áp dụng không sinh khoản phải thu")
    void ac_US19_01_voluntary_and_inactive_fees_are_rejected() {
        Fee voluntary = fee("Quỹ từ thiện", "Đợt Tết 2027");
        ValidationException e = assertThrows(ValidationException.class, () -> app.ctx.receivables.generate(voluntary.id()));
        assertTrue(e.fieldErrors().get("fee").contains("tự nguyện"));

        Fee inactive = fee("Phí quản lý", "10/2026");
        e = assertThrows(ValidationException.class, () -> app.ctx.receivables.generate(inactive.id()));
        assertTrue(e.fieldErrors().get("fee").contains("ngừng áp dụng"));

        assertThrows(NotFoundException.class, () -> app.ctx.receivables.generate(987654));
        assertEquals(5, app.countRows("receivables"), "Không sinh gì thêm ngoài 5 dòng của dữ liệu trình diễn");
    }
    // <<< [S2-T14] kết thúc

    // >>> [S2-T12][S2-T14] bắt đầu: test AC-US19-02 chống trùng cùng khoản thu và kỳ
    @Test
    @DisplayName("AC-US19-02: sinh lại khoản thu đã sinh thì không tạo bản ghi trùng và báo là đã tồn tại")
    void ac_US19_02_regenerating_creates_no_duplicates() {
        Fee dichVu = fee("Phí dịch vụ", "11/2026");  // đã sinh sẵn cho 5 hộ trong dữ liệu trình diễn
        long before = app.countRows("receivables");

        ReceivableGeneration result = app.ctx.receivables.generate(dichVu.id());

        assertTrue(result.created().isEmpty());
        assertEquals(5, result.alreadyExisting().size());
        assertTrue(result.skipped().isEmpty());
        assertEquals(before, app.countRows("receivables"));
        assertTrue(result.message().contains("đã tồn tại"), result.message());
    }

    @Test
    @DisplayName("AC-US19-02: sinh hai lần liên tiếp, lần hai báo cả 5 hộ đã tồn tại và số dòng không đổi")
    void ac_US19_02_second_run_reports_all_existing() {
        Fee fee = management();
        app.ctx.receivables.generate(fee.id());
        long afterFirst = app.countRows("receivables");

        ReceivableGeneration second = app.ctx.receivables.generate(fee.id());

        assertEquals(0, second.created().size());
        assertEquals(5, second.alreadyExisting().size());
        assertEquals(afterFirst, app.countRows("receivables"));
        assertTrue(second.message().contains("đã tồn tại"));
    }

    @Test
    @DisplayName("AC-US19-02: hộ mới thêm sau lần sinh đầu chỉ được tạo phần còn thiếu, các hộ cũ giữ nguyên giá trị đã chụp")
    void ac_US19_02_regeneration_creates_only_missing_and_keeps_old_values() {
        Fee fee = management();
        app.ctx.receivables.generate(fee.id());
        app.clock.advance(Duration.ofHours(1));
        app.ctx.fees.update(fee.id(), new FeeUpdateForm("8.000", "30/11/2026"));  // đổi giá sau khi đã sinh
        app.ctx.households.create(new HouseholdForm("D-401", "Chủ Mới", "50", "0900000009"));

        ReceivableGeneration result = app.ctx.receivables.generate(fee.id());

        assertEquals(1, result.created().size());
        assertEquals("D-401", result.created().get(0).apartmentNumber());
        assertMoney("400000", result.created().get(0).amountDue());           // 50 x 8.000: hộ mới dùng đơn giá hiện hành
        assertEquals(5, result.alreadyExisting().size());
        Map<String, Receivable> rows = byApartment(app.ctx.receivables.listByFee(fee.id()));
        assertMoney("507500", rows.get("A-101").amountDue());                  // hộ cũ vẫn theo đơn giá 7.000 đã chụp
        assertMoney("7000", rows.get("A-101").unitPrice());
        assertTrue(result.message().contains("giữ nguyên"));
    }

    @Test
    @DisplayName("AC-US19-02: ràng buộc UNIQUE (hộ, khoản thu, kỳ) của CSDL chặn bản ghi trùng dù đi vòng qua service")
    void ac_US19_02_unique_constraint_is_the_last_guard() {
        Fee dichVu = fee("Phí dịch vụ", "11/2026");
        Receivable existing = app.ctx.receivables.listByFee(dichVu.id()).get(0);
        var dao = new vn.bluemoon.dao.ReceivableDao();

        assertThrows(vn.bluemoon.dao.DuplicateKeyException.class, () -> app.db.inTransaction(c -> dao.insert(c,
                existing.householdId(), dichVu.id(), "11/2026", "11/2026", FeeCalcBasis.PER_M2, existing.areaM2(),
                existing.unitPrice(), RoundingRule.VND_HALF_UP, existing.amountDue(), "test")));
        assertEquals(5, app.ctx.receivables.listByFee(dichVu.id()).size());
    }
    // <<< [S2-T12][S2-T14] kết thúc

    // >>> [S2-T13][S2-T14] bắt đầu: test AC-US19-03 hộ không có diện tích hoặc diện tích bằng 0 bị bỏ qua và được cảnh báo
    @Test
    @DisplayName("AC-US19-03: hộ thiếu diện tích hoặc diện tích bằng 0 bị bỏ qua và được liệt kê trong cảnh báo")
    void ac_US19_03_households_with_invalid_area_are_skipped_and_listed() {
        relaxAreaConstraint();
        setArea("A-102", "0");
        setArea("B-201", "NULL");

        ReceivableGeneration result = app.ctx.receivables.generate(management().id());

        assertEquals(3, result.created().size());
        assertEquals(2, result.skipped().size());
        assertTrue(result.hasWarnings());
        List<String> skippedApartments = result.skipped().stream().map(s -> s.household().apartmentNumber()).toList();
        assertTrue(skippedApartments.containsAll(List.of("A-102", "B-201")));
        String message = result.message();
        assertTrue(message.contains("CẢNH BÁO"), message);
        assertTrue(message.contains("A-102") && message.contains("B-201"), message);
        assertTrue(message.contains("chưa có diện tích") && message.contains("bằng 0"), message);
        Map<String, Receivable> rows = byApartment(app.ctx.receivables.listByFee(management().id()));
        assertEquals(3, rows.size());
        assertFalse(rows.containsKey("A-102"));
        assertFalse(rows.containsKey("B-201"));
    }

    @Test
    @DisplayName("AC-US19-03: sửa lại diện tích rồi sinh lại thì chỉ tạo thêm các hộ bị bỏ qua trước đó")
    void ac_US19_03_after_fixing_area_regeneration_completes_the_rest() {
        relaxAreaConstraint();
        setArea("A-102", "0");
        app.ctx.receivables.generate(management().id());
        setArea("A-102", "65.00");

        ReceivableGeneration result = app.ctx.receivables.generate(management().id());

        assertEquals(1, result.created().size());
        assertEquals("A-102", result.created().get(0).apartmentNumber());
        assertEquals(4, result.alreadyExisting().size());
        assertTrue(result.skipped().isEmpty());
        assertEquals(5, app.ctx.receivables.listByFee(management().id()).size());
    }

    @Test
    @DisplayName("AC-US19-03: khoản thu cố định mỗi hộ không phụ thuộc diện tích nên không bỏ qua hộ nào")
    void ac_US19_03_fixed_fee_does_not_skip_households_without_area() {
        relaxAreaConstraint();
        setArea("A-102", "NULL");

        ReceivableGeneration result = app.ctx.receivables.generate(fee("Phí gửi xe", "11/2026").id());

        assertEquals(5, result.created().size());
        assertTrue(result.skipped().isEmpty());
    }

    @Test
    @DisplayName("AC-US19-03: số tiền sau làm tròn bằng 0 cũng bị bỏ qua và báo lý do, không ghi khoản 0 đồng")
    void ac_US19_03_zero_amount_after_rounding_is_skipped() {
        relaxAreaConstraint();
        setArea("A-101", "0.01");
        Fee tiny = app.ctx.fees.create(new FeeForm("Phí thử", vn.bluemoon.model.FeeType.MANDATORY, "11/2026",
                FeeCalcBasis.PER_M2, "49", "30/11/2026"));  // 0,01 x 49 = 0,49 -> 0

        ReceivableGeneration result = app.ctx.receivables.generate(tiny.id());

        assertEquals(1, result.skipped().size());
        assertEquals("A-101", result.skipped().get(0).household().apartmentNumber());
        assertTrue(result.skipped().get(0).reason().contains("bằng 0"));
        assertEquals(4, result.created().size());
    }
    // <<< [S2-T13][S2-T14] kết thúc

    // >>> [S2-T14] bắt đầu: test quyền sinh khoản phải thu và nối cổng xóa khoản thu đã dùng (AC-US17-01/02 trên bảng thật)
    @Test
    @DisplayName("Quyền: chưa đăng nhập và Thủ quỹ không sinh được khoản phải thu, Thủ quỹ vẫn xem được")
    void generate_requires_fee_edit_permission() {
        long feeId = management().id();
        app.ctx.auth.logout();
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.receivables.generate(feeId));
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.receivables.listByFee(feeId));

        app.addAccount("thu.quy", Role.TREASURER, "MatKhau#Thuquy1");
        app.ctx.auth.login("thu.quy", "MatKhau#Thuquy1");
        assertThrows(AccessDeniedException.class, () -> app.ctx.receivables.generate(feeId));
        assertEquals(0, app.ctx.receivables.listByFee(feeId).size());
        long dichVuId = fee("Phí dịch vụ", "11/2026").id();
        assertEquals(5, app.ctx.receivables.listByFee(dichVuId).size());
        assertEquals(5, app.countRows("receivables"), "Bị từ chối thì không sinh gì");
    }

    @Test
    @DisplayName("AC-US17-02: khoản thu đã có khoản phải thu không xóa được, báo lỗi dễ hiểu, khoản chưa dùng vẫn xóa được")
    void ac_US17_02_fee_with_receivables_cannot_be_deleted() {
        Fee used = fee("Phí dịch vụ", "11/2026");
        ValidationException e = assertThrows(ValidationException.class, () -> app.ctx.fees.delete(used.id()));
        assertTrue(e.fieldErrors().get("fee").contains("đã được sử dụng"));
        assertEquals(used, app.ctx.fees.get(used.id()));
        assertEquals(5, app.ctx.receivables.listByFee(used.id()).size());

        Fee unused = management();  // chưa sinh: xóa được
        app.ctx.fees.delete(unused.id());
        assertThrows(NotFoundException.class, () -> app.ctx.fees.get(unused.id()));

        Fee other = app.ctx.fees.create(FeeTestData.mandatory("Phí mới", "12/2026"));
        app.ctx.receivables.generate(other.id());
        assertThrows(ValidationException.class, () -> app.ctx.fees.delete(other.id()));
        app.ctx.fees.deactivate(other.id());  // khoản đã dùng chỉ ngừng áp dụng được
        assertFalse(app.ctx.fees.get(other.id()).isActive());
        assertEquals(5, app.ctx.receivables.listByFee(other.id()).size(), "Khoản phải thu vẫn còn trong lịch sử");
    }

    @Test
    @DisplayName("AC-US17-03: khoản thu đã ngừng áp dụng không sinh thêm khoản phải thu nhưng khoản đã sinh vẫn còn")
    void ac_US17_03_deactivated_fee_blocks_new_receivables_but_keeps_old() {
        Fee fee = management();
        app.ctx.receivables.generate(fee.id());
        app.ctx.fees.deactivate(fee.id());

        assertThrows(ValidationException.class, () -> app.ctx.receivables.generate(fee.id()));
        assertEquals(5, app.ctx.receivables.listByFee(fee.id()).size());
    }

    @Test
    @DisplayName("AC-US17-01: đổi đơn giá và sửa diện tích hộ sau khi sinh không làm đổi khoản phải thu đã có (bảng thật)")
    void ac_US17_01_price_and_area_changes_do_not_alter_existing_receivables() {
        Fee fee = management();
        app.ctx.receivables.generate(fee.id());
        Receivable before = byApartment(app.ctx.receivables.listByFee(fee.id())).get("A-101");

        app.clock.advance(Duration.ofHours(2));
        app.ctx.fees.update(fee.id(), new FeeUpdateForm("9.000", "30/11/2026"));
        Long householdId = before.householdId();
        app.ctx.households.update(householdId, new HouseholdForm("A-101", "Nguyễn Văn Mẫu", "100", "0900000001"));

        Receivable after = app.ctx.receivables.get(before.id());
        assertEquals(before, after);
        assertMoney("507500", after.amountDue());
        assertMoney("7000", after.unitPrice());
        assertMoney("72.50", after.areaM2());
    }
    // <<< [S2-T14] kết thúc
}
