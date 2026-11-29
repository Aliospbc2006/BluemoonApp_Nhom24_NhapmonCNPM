package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.dao.DuplicateKeyException;
import vn.bluemoon.dao.FeeDao;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeCalcBasis;
import vn.bluemoon.model.FeeStatus;
import vn.bluemoon.model.FeeType;
import vn.bluemoon.model.Role;

/** [S2-T04] Test AC-US16 tạo khoản thu (logic ở [S2-T03], bảng ở [S2-T01]). Hôm nay (đồng hồ giả) = 03/11/2026. */
class FeeCreateTest {

    // >>> [S2-T04] bắt đầu: test AC-US16-01..04 tạo khoản thu, kiểm tra theo loại, chặn trùng và quyền
    private TestApp app;

    @BeforeEach
    void setUp() {
        app = TestApp.create();
        app.loginAdmin();
    }

    private ValidationException invalid(FeeForm form) {
        return assertThrows(ValidationException.class, () -> app.ctx.fees.create(form));
    }

    @Test
    @DisplayName("AC-US16-01: khoản thu bắt buộc hợp lệ, có đơn giá, được tạo và xuất hiện trong danh sách")
    void ac_US16_01_valid_mandatory_fee_is_created_and_listed() {
        Fee created = app.ctx.fees.create(new FeeForm("  Phí   quản lý ", FeeType.MANDATORY, " 11/2026 ",
                FeeCalcBasis.PER_M2, "7.000 đ", "30/11/2026"));

        assertTrue(created.id() > 0);
        assertEquals("Phí quản lý", created.name(), "Khoảng trắng thừa được gộp");
        assertEquals("11/2026", created.period());
        assertEquals(0, new BigDecimal("7000").compareTo(created.unitPrice()));
        assertEquals(FeeStatus.ACTIVE, created.status());

        List<Fee> listed = app.ctx.fees.list(null, null);
        assertEquals(1, listed.size());
        Fee row = listed.get(0);
        assertEquals(created.id(), row.id());
        assertEquals(FeeType.MANDATORY, row.type());
        assertEquals(FeeCalcBasis.PER_M2, row.calcBasis());
        assertEquals(java.time.LocalDate.of(2026, 11, 30), row.dueDate());
        assertEquals(0, new BigDecimal("7000").compareTo(row.unitPrice()));
        assertEquals(1, app.ctx.fees.priceHistory(created.id()).size(), "Đơn giá ban đầu là phiên bản đơn giá đầu tiên");
    }

    @Test
    @DisplayName("AC-US16-01: các cách gõ đơn giá hợp lệ đều được đọc đúng bằng BigDecimal")
    void ac_US16_01_price_formats_are_parsed_exactly() {
        String[][] cases = {
            {"7000", "7000"}, {"7.000", "7000"}, {"1.250.000", "1250000"}, {"7000,5", "7000.5"},
            {"7.000,50", "7000.5"}, {"7000 VND", "7000"}, {"7.000đ", "7000"}, {"7.5", "7.5"}};
        int n = 0;
        for (String[] c : cases) {
            Fee fee = app.ctx.fees.create(new FeeForm("Phí thử " + n++, FeeType.MANDATORY, "11/2026",
                    FeeCalcBasis.FIXED, c[0], "30/11/2026"));
            assertEquals(0, new BigDecimal(c[1]).compareTo(fee.unitPrice()), "Đơn giá '" + c[0] + "'");
        }
    }

    @Test
    @DisplayName("AC-US16-02: khoản thu bắt buộc không có đơn giá thì không lưu gì và nêu rõ đơn giá là bắt buộc")
    void ac_US16_02_mandatory_without_price_saves_nothing_and_names_unit_price() {
        for (String blank : new String[] {null, "", "   "}) {
            ValidationException e = invalid(new FeeForm("Phí quản lý", FeeType.MANDATORY, "11/2026",
                    FeeCalcBasis.PER_M2, blank, "30/11/2026"));
            String message = e.fieldErrors().get("unitPrice");
            assertTrue(message.contains("Đơn giá") && message.contains("bắt buộc"), message);
            assertEquals(1, e.fieldErrors().size(), "Chỉ trường đơn giá sai");
        }
        assertEquals(0, app.countRows("fees"));
        assertEquals(0, app.countRows("fee_price_versions"));
    }

    @Test
    @DisplayName("AC-US16-02: đơn giá bằng 0, âm, không phải số, mơ hồ hoặc quá lớn bị từ chối và không lưu gì")
    void ac_US16_02_invalid_prices_are_rejected() {
        for (String bad : List.of("0", "0,00", "-5", "-7.000", "abc", "1e3", "7,500", "12.34.56", "7.0000", "1.000.000.001",
                "5 m2")) {
            ValidationException e = invalid(new FeeForm("Phí quản lý", FeeType.MANDATORY, "11/2026",
                    FeeCalcBasis.PER_M2, bad, "30/11/2026"));
            assertTrue(e.fieldErrors().containsKey("unitPrice"), "Đơn giá '" + bad + "' phải bị từ chối");
        }
        assertEquals(0, app.countRows("fees"));
    }

    @Test
    @DisplayName("AC-US16-02: khoản thu bắt buộc thiếu cách tính bị từ chối")
    void ac_US16_02_mandatory_requires_calc_basis() {
        ValidationException e = invalid(new FeeForm("Phí quản lý", FeeType.MANDATORY, "11/2026", null, "7000",
                "30/11/2026"));
        assertTrue(e.fieldErrors().containsKey("calcBasis"));
        assertEquals(0, app.countRows("fees"));
    }

    @Test
    @DisplayName("AC-US16-03: khoản đóng góp tự nguyện được tạo mà không có số tiền cố định")
    void ac_US16_03_voluntary_fee_has_no_fixed_amount() {
        Fee created = app.ctx.fees.create(FeeTestData.voluntary("Quỹ từ thiện", "Đợt Tết 2027"));

        Fee stored = app.ctx.fees.get(created.id());
        assertEquals(FeeType.VOLUNTARY, stored.type());
        assertNull(stored.unitPrice());
        assertNull(stored.calcBasis());
        assertEquals(0, app.countRows("fee_price_versions"), "Khoản tự nguyện không có phiên bản đơn giá");
        assertTrue(app.ctx.fees.currentUnitPrice(created.id()).isEmpty());
    }

    @Test
    @DisplayName("AC-US16-03: khoản tự nguyện mà nhập đơn giá thì bị từ chối (không âm thầm bỏ qua số tiền)")
    void ac_US16_03_voluntary_with_price_is_rejected() {
        ValidationException e = invalid(new FeeForm("Quỹ từ thiện", FeeType.VOLUNTARY, "Đợt Tết 2027", null, "50000",
                "20/01/2027"));
        assertTrue(e.fieldErrors().containsKey("unitPrice"));
        assertEquals(0, app.countRows("fees"));
    }

    @Test
    @DisplayName("AC-US16-04: cùng tên và cùng kỳ bị từ chối vì trùng, kể cả khác hoa thường / khoảng trắng")
    void ac_US16_04_same_name_and_period_is_rejected() {
        app.ctx.fees.create(FeeTestData.mandatory("Phí quản lý", "11/2026"));

        for (String[] variant : new String[][] {
            {"Phí quản lý", "11/2026"}, {"phí QUẢN LÝ", "11/2026"}, {"  Phí   quản  lý  ", " 11/2026  "}}) {
            ValidationException e = invalid(FeeTestData.mandatory(variant[0], variant[1]));
            String message = e.fieldErrors().get("name");
            assertTrue(message.toLowerCase().contains("quản lý") && message.contains("11/2026") && message.contains("đã tồn tại"),
                    message);
        }
        // trùng cũng áp dụng giữa khoản bắt buộc và tự nguyện cùng tên + kỳ
        assertTrue(invalid(FeeTestData.voluntary("Phí quản lý", "11/2026")).fieldErrors().containsKey("name"));
        assertEquals(1, app.countRows("fees"));
    }

    @Test
    @DisplayName("AC-US16-04: cùng tên nhưng khác kỳ, hoặc cùng kỳ nhưng khác tên thì được tạo")
    void ac_US16_04_different_period_or_name_is_allowed() {
        app.ctx.fees.create(FeeTestData.mandatory("Phí quản lý", "11/2026"));
        app.ctx.fees.create(FeeTestData.mandatory("Phí quản lý", "12/2026"));
        app.ctx.fees.create(FeeTestData.mandatory("Phí dịch vụ", "11/2026"));
        assertEquals(3, app.countRows("fees"));
    }

    @Test
    @DisplayName("AC-US16-04: khoản thu đã ngừng áp dụng vẫn tính là trùng")
    void ac_US16_04_inactive_fee_still_counts_as_duplicate() {
        Fee fee = app.ctx.fees.create(FeeTestData.mandatory("Phí quản lý", "11/2026"));
        app.ctx.fees.deactivate(fee.id());
        assertTrue(invalid(FeeTestData.mandatory("Phí quản lý", "11/2026")).fieldErrors().containsKey("name"));
    }

    @Test
    @DisplayName("AC-US16-04: ràng buộc UNIQUE của DB là chốt cuối khi hai lần lưu chạy đồng thời")
    void ac_US16_04_database_unique_constraint_is_the_last_line_of_defence() {
        Fee fee = app.ctx.fees.create(FeeTestData.mandatory("Phí quản lý", "11/2026"));
        FeeDao dao = new FeeDao();
        assertThrows(DuplicateKeyException.class, () -> app.db.inTransaction(c ->
                dao.insert(c, new Fee(0, "Phí quản lý", FeeType.MANDATORY, "11/2026", FeeCalcBasis.PER_M2,
                        new BigDecimal("1000.00"), fee.dueDate(), FeeStatus.ACTIVE), "phí quản lý", "11/2026", "test")));
        assertEquals(1, app.countRows("fees"));
    }

    @Test
    @DisplayName("T03: thiếu tên, kỳ, loại, hạn nộp hoặc hạn nộp sai định dạng thì báo đồng thời theo từng trường")
    void t03_all_field_errors_reported_together() {
        ValidationException e = invalid(new FeeForm("", null, "", null, "", "31/02/2026"));
        assertEquals(List.of("name", "period", "dueDate", "type"), List.copyOf(e.fieldErrors().keySet()));
        assertEquals(0, app.countRows("fees"));
    }

    @Test
    @DisplayName("T03: tên quá dài bị từ chối")
    void t03_name_length_limit() {
        ValidationException e = invalid(FeeTestData.mandatory("x".repeat(151), "11/2026"));
        assertTrue(e.fieldErrors().containsKey("name"));
    }

    @Test
    @DisplayName("T03/Quyền: Thủ quỹ không được tạo khoản thu; chưa đăng nhập cũng bị chặn")
    void t03_treasurer_and_anonymous_cannot_create() {
        app.ctx.auth.logout();
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.fees.create(FeeTestData.mandatory("A", "1")));

        app.addAccount("thu.quy", Role.TREASURER, "MatKhau#Thuquy1");
        app.ctx.auth.login("thu.quy", "MatKhau#Thuquy1");
        assertThrows(AccessDeniedException.class, () -> app.ctx.fees.create(FeeTestData.mandatory("A", "1")));
        assertEquals(0, app.countRows("fees"));
    }

    @Test
    @DisplayName("T03/Quyền: Thủ quỹ xem được danh sách khoản thu (FEE_VIEW) nhưng chưa đăng nhập thì không")
    void t03_treasurer_can_view_but_anonymous_cannot() {
        app.ctx.fees.create(FeeTestData.mandatory("Phí quản lý", "11/2026"));
        app.ctx.auth.logout();
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.fees.list(null, null));

        app.addAccount("thu.quy", Role.TREASURER, "MatKhau#Thuquy1");
        app.ctx.auth.login("thu.quy", "MatKhau#Thuquy1");
        assertEquals(1, app.ctx.fees.list(null, null).size());
    }

    @Test
    @DisplayName("T02/T03: định dạng VND dùng dấu chấm ngăn nghìn và hậu tố đ")
    void t02_vnd_format() {
        assertEquals("7.000 đ", Money.format(new BigDecimal("7000.00")));
        assertEquals("1.250.000 đ", Money.format(new BigDecimal("1250000")));
        assertEquals("7.000,5 đ", Money.format(new BigDecimal("7000.50")));
        assertEquals("0 đ", Money.format(BigDecimal.ZERO));
        assertEquals("", Money.format(null));
        assertEquals("7.000", Money.formatNumber(new BigDecimal("7000.00")));
    }
    // <<< [S2-T04] kết thúc
}
