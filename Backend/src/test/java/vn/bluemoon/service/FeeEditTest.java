package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.dao.FeeDao;
import vn.bluemoon.dao.FeePriceVersionDao;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeePriceVersion;
import vn.bluemoon.model.FeeStatus;
import vn.bluemoon.model.Role;

/**
 * [S2-T08] Test AC-US17 sửa / ngừng áp dụng / xóa khoản thu (logic ở [S2-T07], phiên bản đơn giá ở [S2-T05]).
 * Phần "đã được sử dụng" ở đây được kiểm thử bằng bảng giả lập {@code sim_receivables} (cột tham chiếu fee_id) nối vào cổng
 * {@link FeeUsageGate} để thử riêng cơ chế cổng. [S2-T42] Khối A viết khi chưa có bảng thật; nay bảng khoản phải thu (khối B) và bảng thanh toán
 * (khối C) đã nối cổng và có test trên bảng thật: {@code ReceivableGenerateTest.ac_US17_02_*}, {@code VoluntaryPaymentTest}.
 */
class FeeEditTest {

    // >>> [S2-T08] bắt đầu: dữ liệu giả lập "khoản phải thu" và các hàm hỗ trợ cho test AC-US17
    private TestApp app;
    private FeeService gatedFees;  // FeeService nối với bảng giả lập sim_receivables qua FeeUsageGate

    @BeforeEach
    void setUp() {
        app = TestApp.create();
        app.loginAdmin();
        app.db.inTransaction(c -> {
            try (var st = c.createStatement()) {
                st.execute("CREATE TABLE sim_receivables (id BIGINT AUTO_INCREMENT PRIMARY KEY, fee_id BIGINT NOT NULL,"
                        + " unit_price DECIMAL(15,2) NOT NULL, FOREIGN KEY (fee_id) REFERENCES fees (id))");
            }
            return null;
        });
        gatedFees = new FeeService(app.db, new FeeDao(), new FeePriceVersionDao(), app.ctx.session, app.clock,
                List.of(FeeUsageGate.byReference("sim_receivables", "fee_id")));
    }

    private Fee mandatory() {
        return app.ctx.fees.create(FeeTestData.mandatory("Phí quản lý", "11/2026"));
    }

    /** Giả lập khối B sinh một khoản phải thu: lấy đơn giá hiện hành rồi SAO CHÉP vào bản ghi của mình. */
    private void generateSimReceivable(long feeId) {
        app.db.inTransaction(c -> {
            BigDecimal price = app.ctx.fees.currentUnitPrice(c, feeId).orElseThrow();
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO sim_receivables (fee_id, unit_price) VALUES (?, ?)")) {
                ps.setLong(1, feeId);
                ps.setBigDecimal(2, price);
                ps.executeUpdate();
            }
            return null;
        });
    }

    private List<BigDecimal> simReceivablePrices() {
        return app.db.read(c -> {
            List<BigDecimal> prices = new java.util.ArrayList<>();
            try (var st = c.createStatement(); var rs = st.executeQuery("SELECT unit_price FROM sim_receivables ORDER BY id")) {
                while (rs.next()) {
                    prices.add(rs.getBigDecimal(1));
                }
            }
            return prices;
        });
    }

    private ValidationException invalid(long id, FeeUpdateForm form) {
        return assertThrows(ValidationException.class, () -> app.ctx.fees.update(id, form));
    }

    private static void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual), "Mong đợi " + expected + " nhưng là " + actual);
    }
    // <<< [S2-T08] kết thúc

    // >>> [S2-T08] bắt đầu: test AC-US17-01 đổi đơn giá chỉ áp dụng cho khoản phải thu sinh sau đó
    @Test
    @DisplayName("AC-US17-01: đổi đơn giá thì đơn giá mới chỉ dùng cho khoản phải thu sinh sau, khoản đã có giữ nguyên")
    void ac_US17_01_new_price_only_applies_to_later_receivables() {
        Fee fee = mandatory();
        generateSimReceivable(fee.id());                       // sinh trước khi đổi giá: 7.000
        app.clock.advance(java.time.Duration.ofHours(1));
        Fee updated = app.ctx.fees.update(fee.id(), new FeeUpdateForm("8.500", "30/11/2026"));
        app.clock.advance(java.time.Duration.ofHours(1));
        generateSimReceivable(fee.id());                       // sinh sau khi đổi giá: 8.500

        assertMoney("8500", updated.unitPrice());
        List<BigDecimal> prices = simReceivablePrices();
        assertEquals(2, prices.size());
        assertMoney("7000", prices.get(0));                    // khoản phải thu cũ không đổi
        assertMoney("8500", prices.get(1));
        assertMoney("8500", app.ctx.fees.get(fee.id()).unitPrice());
        assertMoney("8500", app.ctx.fees.currentUnitPrice(fee.id()).orElseThrow());
    }

    @Test
    @DisplayName("AC-US17-01: đổi đơn giá chỉ ghi thêm phiên bản mới, phiên bản cũ còn nguyên")
    void ac_US17_01_old_price_version_is_kept() {
        Fee fee = mandatory();
        app.clock.advance(java.time.Duration.ofDays(1));
        app.ctx.fees.update(fee.id(), new FeeUpdateForm("8500", "30/11/2026"));

        List<FeePriceVersion> history = app.ctx.fees.priceHistory(fee.id());
        assertEquals(2, history.size());
        assertMoney("7000", history.get(0).unitPrice());
        assertMoney("8500", history.get(1).unitPrice());
        assertTrue(history.get(1).effectiveFrom().isAfter(history.get(0).effectiveFrom()));
        assertEquals("admin", history.get(1).createdBy());
    }

    @Test
    @DisplayName("AC-US17-01: đổi hạn nộp thì không tạo phiên bản đơn giá; nhập lại đúng đơn giá cũ cũng không tạo")
    void ac_US17_01_due_date_change_and_same_price_do_not_add_versions() {
        Fee fee = mandatory();
        Fee moved = app.ctx.fees.update(fee.id(), new FeeUpdateForm("7000", "15/12/2026"));
        assertEquals(LocalDate.of(2026, 12, 15), moved.dueDate());
        assertEquals(LocalDate.of(2026, 12, 15), app.ctx.fees.get(fee.id()).dueDate());

        app.ctx.fees.update(fee.id(), new FeeUpdateForm("7.000", "15/12/2026"));
        assertEquals(1, app.ctx.fees.priceHistory(fee.id()).size());
    }

    @Test
    @DisplayName("AC-US17-01: dữ liệu sai thì giữ nguyên khoản thu và không thêm phiên bản")
    void ac_US17_01_invalid_update_changes_nothing() {
        Fee fee = mandatory();
        assertTrue(invalid(fee.id(), new FeeUpdateForm("", "30/11/2026")).fieldErrors().containsKey("unitPrice"));
        assertTrue(invalid(fee.id(), new FeeUpdateForm("-1", "30/11/2026")).fieldErrors().containsKey("unitPrice"));
        assertTrue(invalid(fee.id(), new FeeUpdateForm("8000", "31/02/2026")).fieldErrors().containsKey("dueDate"));

        Fee stored = app.ctx.fees.get(fee.id());
        assertMoney("7000", stored.unitPrice());
        assertEquals(LocalDate.of(2026, 11, 30), stored.dueDate());
        assertEquals(1, app.ctx.fees.priceHistory(fee.id()).size());
    }

    @Test
    @DisplayName("AC-US17-01: khoản tự nguyện không có đơn giá để đổi, chỉ đổi được hạn nộp")
    void ac_US17_01_voluntary_fee_only_due_date_changes() {
        Fee fee = app.ctx.fees.create(FeeTestData.voluntary("Quỹ từ thiện", "Đợt Tết 2027"));
        assertTrue(invalid(fee.id(), new FeeUpdateForm("50000", "20/01/2027")).fieldErrors().containsKey("unitPrice"));
        Fee moved = app.ctx.fees.update(fee.id(), new FeeUpdateForm("", "28/01/2027"));
        assertEquals(LocalDate.of(2027, 1, 28), moved.dueDate());
        assertEquals(0, app.countRows("fee_price_versions"));
    }
    // <<< [S2-T08] kết thúc

    // >>> [S2-T08] bắt đầu: test AC-US17-02 chặn xóa khoản thu đã được sử dụng
    @Test
    @DisplayName("AC-US17-02: khoản thu đã được sử dụng thì xóa bị từ chối, chỉ có thể ngừng áp dụng")
    void ac_US17_02_used_fee_cannot_be_deleted_only_deactivated() {
        Fee fee = mandatory();
        generateSimReceivable(fee.id());

        ValidationException e = assertThrows(ValidationException.class, () -> gatedFees.delete(fee.id()));
        assertTrue(e.fieldErrors().get("fee").contains("ngừng áp dụng"), e.getMessage());
        assertEquals(1, app.countRows("fees"));
        assertEquals(1, app.countRows("fee_price_versions"), "Phiên bản đơn giá không bị xóa khi từ chối xóa");

        Fee stopped = gatedFees.deactivate(fee.id());
        assertEquals(FeeStatus.INACTIVE, stopped.status());
        assertEquals(FeeStatus.INACTIVE, app.ctx.fees.get(fee.id()).status());
        // đã ngừng áp dụng thì vẫn không xóa được
        assertThrows(ValidationException.class, () -> gatedFees.delete(fee.id()));
        assertEquals(1, simReceivablePrices().size(), "Khoản phải thu giả lập không bị ảnh hưởng");
    }

    @Test
    @DisplayName("AC-US17-02: cổng tự viết (lambda) báo đã sử dụng cũng chặn xóa")
    void ac_US17_02_custom_gate_blocks_delete() {
        Fee fee = mandatory();
        FeeService stub = new FeeService(app.db, new FeeDao(), new FeePriceVersionDao(), app.ctx.session, app.clock,
                List.of((c, id) -> false, (c, id) -> id == fee.id()));
        assertThrows(ValidationException.class, () -> stub.delete(fee.id()));
        assertEquals(1, app.countRows("fees"));
    }

    @Test
    @DisplayName("AC-US17-02: khoản thu chưa được sử dụng thì xóa được, kèm các phiên bản đơn giá của nó")
    void ac_US17_02_unused_fee_can_be_deleted() {
        Fee fee = mandatory();
        app.ctx.fees.update(fee.id(), new FeeUpdateForm("8000", "30/11/2026"));
        Fee other = app.ctx.fees.create(FeeTestData.mandatory("Phí dịch vụ", "11/2026"));
        assertEquals(3, app.countRows("fee_price_versions"));

        gatedFees.delete(fee.id());

        assertEquals(1, app.countRows("fees"));
        assertEquals(1, app.countRows("fee_price_versions"));
        assertEquals(other.id(), app.ctx.fees.list(null, null).get(0).id());
        assertThrows(NotFoundException.class, () -> app.ctx.fees.get(fee.id()));
    }

    @Test
    @DisplayName("AC-US17-02: khi chưa nối cổng nào, khóa ngoại của bảng tham chiếu vẫn không cho xóa khoản thu đã dùng (lớp bảo vệ cuối)")
    void ac_US17_02_foreign_key_is_the_last_line_of_defence() {
        Fee fee = mandatory();
        generateSimReceivable(fee.id());
        assertThrows(vn.bluemoon.db.DataAccessException.class, () -> app.ctx.fees.delete(fee.id()));
        assertEquals(1, app.countRows("fees"));
    }
    // <<< [S2-T08] kết thúc

    // >>> [S2-T08] bắt đầu: test AC-US17-03 khoản thu ngừng áp dụng không được đưa ra để chọn nhưng vẫn nằm trong lịch sử
    @Test
    @DisplayName("AC-US17-03: khoản thu ngừng áp dụng không có trong danh sách để chọn nhưng vẫn có trong lịch sử / báo cáo")
    void ac_US17_03_inactive_fee_is_not_selectable_but_stays_in_history() {
        Fee stopped = mandatory();
        Fee active = app.ctx.fees.create(FeeTestData.mandatory("Phí dịch vụ", "11/2026"));
        app.ctx.fees.deactivate(stopped.id());

        List<Long> selectable = app.ctx.fees.listSelectable().stream().map(Fee::id).toList();
        assertEquals(List.of(active.id()), selectable);

        List<Long> all = app.ctx.fees.list(null, null).stream().map(Fee::id).toList();
        assertTrue(all.contains(stopped.id()) && all.contains(active.id()));
        assertEquals(List.of(stopped.id()),
                app.ctx.fees.list(null, FeeStatus.INACTIVE).stream().map(Fee::id).toList());
        assertEquals(1, app.ctx.fees.priceHistory(stopped.id()).size(), "Lịch sử đơn giá vẫn còn");
    }

    @Test
    @DisplayName("AC-US17-03: tầng service chặn dùng khoản thu đã ngừng áp dụng (requireActive), không chỉ ẩn khỏi danh sách")
    void ac_US17_03_service_rejects_use_of_inactive_fee() {
        Fee fee = mandatory();
        assertEquals(fee.id(), app.db.read(c -> app.ctx.fees.requireActive(c, fee.id())).id());

        app.ctx.fees.deactivate(fee.id());
        ValidationException e = assertThrows(ValidationException.class,
                () -> app.db.read(c -> app.ctx.fees.requireActive(c, fee.id())));
        assertTrue(e.fieldErrors().get("fee").contains("ngừng áp dụng"));
        assertThrows(NotFoundException.class, () -> app.db.read(c -> app.ctx.fees.requireActive(c, 999_999L)));
    }

    @Test
    @DisplayName("AC-US17-03: khoản thu ngừng áp dụng không sửa được; áp dụng lại thì chọn và sửa được trở lại")
    void ac_US17_03_inactive_fee_cannot_be_edited_until_reactivated() {
        Fee fee = mandatory();
        app.ctx.fees.deactivate(fee.id());
        assertTrue(invalid(fee.id(), new FeeUpdateForm("9000", "30/11/2026")).fieldErrors().containsKey("fee"));

        app.ctx.fees.reactivate(fee.id());
        assertEquals(1, app.ctx.fees.listSelectable().size());
        assertMoney("9000", app.ctx.fees.update(fee.id(), new FeeUpdateForm("9000", "30/11/2026")).unitPrice());
    }

    @Test
    @DisplayName("AC-US17-03: ngừng áp dụng hai lần không lỗi; mã không tồn tại báo không tìm thấy")
    void ac_US17_03_deactivate_is_idempotent_and_unknown_id_is_reported() {
        Fee fee = mandatory();
        app.ctx.fees.deactivate(fee.id());
        assertEquals(FeeStatus.INACTIVE, app.ctx.fees.deactivate(fee.id()).status());
        assertThrows(NotFoundException.class, () -> app.ctx.fees.deactivate(999_999L));
        assertThrows(NotFoundException.class, () -> app.ctx.fees.update(999_999L, new FeeUpdateForm("1", "30/11/2026")));
        assertThrows(NotFoundException.class, () -> app.ctx.fees.delete(999_999L));
    }
    // <<< [S2-T08] kết thúc

    // >>> [S2-T08] bắt đầu: test quyền cho sửa / ngừng áp dụng / xóa khoản thu (AC-US05 mở rộng sang Sprint 2)
    @Test
    @DisplayName("Quyền: Thủ quỹ không được sửa, ngừng áp dụng, xóa khoản thu; chưa đăng nhập cũng bị chặn")
    void treasurer_and_anonymous_cannot_modify_fees() {
        Fee fee = mandatory();
        app.ctx.auth.logout();
        FeeUpdateForm form = new FeeUpdateForm("9000", "30/11/2026");
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.fees.update(fee.id(), form));
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.fees.deactivate(fee.id()));
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.fees.reactivate(fee.id()));
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.fees.delete(fee.id()));
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.fees.get(fee.id()));
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.fees.priceHistory(fee.id()));
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.fees.currentUnitPrice(fee.id()));

        app.addAccount("thu.quy", Role.TREASURER, "MatKhau#Thuquy1");
        app.ctx.auth.login("thu.quy", "MatKhau#Thuquy1");
        assertThrows(AccessDeniedException.class, () -> app.ctx.fees.update(fee.id(), form));
        assertThrows(AccessDeniedException.class, () -> app.ctx.fees.deactivate(fee.id()));
        assertThrows(AccessDeniedException.class, () -> app.ctx.fees.reactivate(fee.id()));
        assertThrows(AccessDeniedException.class, () -> app.ctx.fees.delete(fee.id()));
        // Thủ quỹ chỉ xem
        assertEquals(1, app.ctx.fees.listSelectable().size());
        assertMoney("7000", app.ctx.fees.currentUnitPrice(fee.id()).orElseThrow());
        assertEquals(FeeStatus.ACTIVE, app.ctx.fees.get(fee.id()).status());
    }

    @Test
    @DisplayName("Quyền: ma trận cho khoản thu - Quản trị có FEE_VIEW / FEE_EDIT / PRICE_EDIT, Thủ quỹ chỉ có FEE_VIEW")
    void permission_matrix_for_fees() {
        Set<Permission> feePermissions = EnumSet.of(Permission.FEE_VIEW, Permission.FEE_EDIT, Permission.PRICE_EDIT);
        for (Permission p : feePermissions) {
            assertTrue(PermissionMatrix.allows(Role.ADMIN, p), "Quản trị phải được " + p);
        }
        assertTrue(PermissionMatrix.allows(Role.TREASURER, Permission.FEE_VIEW));
        assertFalse(PermissionMatrix.allows(Role.TREASURER, Permission.FEE_EDIT));
        assertFalse(PermissionMatrix.allows(Role.TREASURER, Permission.PRICE_EDIT));
    }
    // <<< [S2-T08] kết thúc
}
