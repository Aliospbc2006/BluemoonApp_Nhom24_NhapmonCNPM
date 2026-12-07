package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.bluemoon.service.LargeDemoTestData.scalar;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.db.SchemaLoader;
import vn.bluemoon.model.CollectionStatus;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeBalance;

/**
 * [S3-T29] Test bộ dữ liệu giả LỚN (US-39): số lượng, số căn hộ không trùng, khóa ngoại và tiền hợp lý, đủ các trạng thái thanh toán, nạp trùng bị từ chối,
 * nạp được sau bộ dữ liệu giả nhỏ, nạp lỗi thì không đổi gì, script chỉ dùng cú pháp chung. Chạy trên H2 (không phải MySQL thật).
 */
class LargeDemoDataTest {

    // >>> [S3-T29] bắt đầu: test bộ dữ liệu giả lớn (500 hộ, 2.000 nhân khẩu, khoản phải thu, thanh toán)
    /** Nạp MỘT lần cho các test chỉ đọc (nạp mất vài giây). */
    private static TestApp app;

    @BeforeAll
    static void loadOnce() {
        app = LargeDemoTestData.treasurer();
    }

    @Test
    @DisplayName("T29: đúng số lượng hộ, nhân khẩu, khoản thu, khoản phải thu, thanh toán và lịch sử hủy")
    void counts_match_the_generated_header() {
        assertEquals(LargeDemoTestData.HOUSEHOLDS, app.countRows("households"));
        assertEquals(LargeDemoTestData.RESIDENTS, app.countRows("residents"));
        assertEquals(6, app.countRows("fees"));
        assertEquals(5, app.countRows("fee_price_versions"));
        assertEquals(LargeDemoTestData.RECEIVABLES, app.countRows("receivables"));
        assertEquals(LargeDemoTestData.ACTIVE_PAYMENTS, scalar(app, "SELECT COUNT(*) FROM payments WHERE payment_status = 'ACTIVE'"));
        assertEquals(LargeDemoTestData.CANCELLED_PAYMENTS, scalar(app, "SELECT COUNT(*) FROM payments WHERE payment_status = 'CANCELLED'"));
        assertEquals(LargeDemoTestData.CANCELLED_PAYMENTS, app.countRows("payment_revisions"));
    }

    @Test
    @DisplayName("T29: số căn hộ không trùng, đúng dạng, mỗi hộ có đúng một chủ hộ và 2 đến 6 nhân khẩu; tên chủ hộ trùng nhân khẩu chủ hộ")
    void apartments_are_unique_and_households_are_well_formed() {
        assertEquals(LargeDemoTestData.HOUSEHOLDS, scalar(app, "SELECT COUNT(DISTINCT apartment_number) FROM households"));
        assertEquals(LargeDemoTestData.HOUSEHOLDS,
                scalar(app, "SELECT COUNT(*) FROM households WHERE apartment_number LIKE '" + SchemaLoader.LARGE_DEMO_APARTMENT_PATTERN + "'"));
        assertEquals(0, scalar(app, "SELECT COUNT(*) FROM households h WHERE (SELECT COUNT(*) FROM residents r WHERE r.household_id = h.id"
                + " AND r.relation_to_owner = 'Chủ hộ') <> 1"));
        assertEquals(0, scalar(app, "SELECT COUNT(*) FROM households h WHERE (SELECT COUNT(*) FROM residents r WHERE r.household_id = h.id) NOT BETWEEN 2 AND 6"));
        assertEquals(0, scalar(app, "SELECT COUNT(*) FROM households h JOIN residents r ON r.household_id = h.id"
                + " WHERE r.relation_to_owner = 'Chủ hộ' AND r.full_name <> h.owner_name"));
        assertEquals(0, scalar(app, "SELECT COUNT(*) FROM households WHERE area_m2 < 40 OR area_m2 > 130"));
        // tên giả tự đặt: không có số giấy tờ trùng nhau
        assertEquals(scalar(app, "SELECT COUNT(id_number) FROM residents"), scalar(app, "SELECT COUNT(DISTINCT id_number) FROM residents"));
    }

    @Test
    @DisplayName("T29: khóa ngoại đúng và tiền hợp lý (khoản phải thu đúng công thức, không ai nộp vượt, thanh toán khớp hộ và khoản thu của khoản phải thu)")
    void foreign_keys_and_money_are_consistent() {
        assertEquals(0, scalar(app, "SELECT COUNT(*) FROM payments p JOIN receivables r ON r.id = p.receivable_id"
                + " WHERE r.household_id <> p.household_id OR r.fee_id <> p.fee_id"));
        assertEquals(0, scalar(app, "SELECT COUNT(*) FROM receivables r JOIN households h ON h.id = r.household_id"
                + " WHERE r.calc_basis = 'PER_M2' AND r.amount_due <> ROUND(h.area_m2 * r.unit_price, 0)"));
        assertEquals(0, scalar(app, "SELECT COUNT(*) FROM receivables r WHERE r.calc_basis = 'PER_M2' AND r.area_m2 IS NULL"));
        assertEquals(LargeDemoTestData.TOTAL_DUE, scalar(app, "SELECT CAST(SUM(amount_due) AS BIGINT) FROM receivables"));
        assertEquals(LargeDemoTestData.TOTAL_PAID_ACTIVE, scalar(app, "SELECT CAST(SUM(amount) AS BIGINT) FROM payments WHERE payment_status = 'ACTIVE'"));
        assertEquals(0, scalar(app, "SELECT COUNT(*) FROM receivables r WHERE (SELECT COALESCE(SUM(p.amount), 0) FROM payments p"
                + " WHERE p.receivable_id = r.id AND p.payment_status = 'ACTIVE') > r.amount_due"));
        // khoản tự nguyện không có khoản phải thu; khoản bắt buộc luôn có
        assertEquals(0, scalar(app, "SELECT COUNT(*) FROM payments p JOIN fees f ON f.id = p.fee_id WHERE f.fee_type = 'VOLUNTARY' AND p.receivable_id IS NOT NULL"));
        assertEquals(0, scalar(app, "SELECT COUNT(*) FROM payments p JOIN fees f ON f.id = p.fee_id WHERE f.fee_type = 'MANDATORY' AND p.receivable_id IS NULL"));
        assertEquals(0, scalar(app, "SELECT COUNT(*) FROM receivables r JOIN fees f ON f.id = r.fee_id WHERE f.fee_type = 'VOLUNTARY'"));
        // ngày nộp trước "hôm nay" của đồng hồ kiểm thử (03/11/2026) và sau khi sinh khoản thu
        assertEquals(0, scalar(app, "SELECT COUNT(*) FROM payments WHERE paid_on > DATE '2026-11-03' OR paid_on < DATE '2026-09-01'"));
    }

    @Test
    @DisplayName("T29: đủ các trường hợp để trình diễn: đã đóng đủ, đóng một phần, chưa đóng, thanh toán đã hủy, đóng góp tự nguyện (cả đã hủy)")
    void covers_every_payment_situation() {
        Fee november = LargeDemoTestData.fee(app, "Phí vệ sinh", "11/2026");
        List<FeeBalance> balances = app.ctx.payments.balancesOfFee(november.id());
        assertEquals(LargeDemoTestData.HOUSEHOLDS, balances.size());
        for (CollectionStatus status : CollectionStatus.values()) {
            long count = balances.stream().filter(b -> b.status() == status).count();
            assertTrue(count >= 50, "Trạng thái " + status + " chỉ có " + count + " hộ; cần đủ nhiều để trình diễn và đo");
        }
        assertTrue(balances.stream().anyMatch(b -> b.paymentCount() >= 2), "Phải có hộ đóng nhiều lần");
        assertTrue(scalar(app, "SELECT COUNT(*) FROM payments p JOIN fees f ON f.id = p.fee_id"
                + " WHERE f.fee_type = 'MANDATORY' AND p.payment_status = 'CANCELLED'") > 0);
        // một khoản phải thu có thanh toán đã hủy mà vẫn chưa đóng: thanh toán đã hủy không được tính
        assertTrue(scalar(app, "SELECT COUNT(*) FROM receivables r WHERE EXISTS (SELECT 1 FROM payments p WHERE p.receivable_id = r.id AND p.payment_status = 'CANCELLED')"
                + " AND NOT EXISTS (SELECT 1 FROM payments q WHERE q.receivable_id = r.id AND q.payment_status = 'ACTIVE')") > 0);
        // đợt tự nguyện: có đóng góp, có lượt đã hủy
        Fee charity = LargeDemoTestData.fee(app, "Quỹ khuyến học", "Đợt Trung thu 2026");
        List<FeeBalance> contributions = app.ctx.payments.balancesOfFee(charity.id());
        assertFalse(contributions.isEmpty());
        assertTrue(contributions.size() < LargeDemoTestData.HOUSEHOLDS, "Hộ không đóng góp không có dòng và không bị coi là nợ");
        assertTrue(scalar(app, "SELECT COUNT(*) FROM payments p JOIN fees f ON f.id = p.fee_id"
                + " WHERE f.fee_type = 'VOLUNTARY' AND p.payment_status = 'CANCELLED'") > 0);
    }

    @Test
    @DisplayName("T29: các màn hình đọc dữ liệu lớn đúng: tìm hộ, tìm nhân khẩu, hộ chưa đóng, thống kê khớp tổng trong CSDL")
    void services_work_on_the_large_data() {
        assertEquals(LargeDemoTestData.HOUSEHOLDS, app.ctx.householdSearch.listAll().size());
        assertEquals("T1-0101", app.ctx.householdSearch.listAll().get(0).apartmentNumber());
        assertEquals("T5-2005", app.ctx.householdSearch.listAll().get(LargeDemoTestData.HOUSEHOLDS - 1).apartmentNumber());
        List<HouseholdSearchRow> one = app.ctx.householdSearch.search("T3-1005");
        assertEquals(1, one.size());
        assertNotNull(one.get(0).totalOutstanding());
        assertEquals(LargeDemoTestData.RESIDENTS, app.ctx.residentSearch.search("").size());
        assertFalse(app.ctx.residentSearch.search("phong").isEmpty());  // không dấu khớp tên "Phỏng"

        Fee november = LargeDemoTestData.fee(app, "Phí vệ sinh", "11/2026");
        UnpaidHouseholdList unpaid = app.ctx.unpaidHouseholds.list(november.id());
        assertEquals(app.ctx.payments.balancesOfFee(november.id()).stream().filter(b -> b.status() != CollectionStatus.PAID).count(), unpaid.rows().size());

        CollectionFigures total = app.ctx.feeStatistics.total();
        assertEquals(LargeDemoTestData.TOTAL_DUE, total.totalDue().longValueExact());
        assertEquals(LargeDemoTestData.TOTAL_PAID_ACTIVE, total.totalCollected().longValueExact());
        assertEquals(LargeDemoTestData.RECEIVABLES, total.receivableCount());
    }

    @Test
    @DisplayName("T29: nạp lần hai bị từ chối và không đổi dữ liệu")
    void second_load_is_refused() {
        TestApp fresh = TestApp.create();
        SchemaLoader.loadLargeDemoData(fresh.db);
        long payments = fresh.countRows("payments");
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> SchemaLoader.loadLargeDemoData(fresh.db));
        assertTrue(e.getMessage().contains("dữ liệu giả lớn"));
        assertEquals(LargeDemoTestData.HOUSEHOLDS, fresh.countRows("households"));
        assertEquals(payments, fresh.countRows("payments"));
    }

    @Test
    @DisplayName("T29: nạp được sau bộ dữ liệu giả nhỏ (không trùng số căn hộ lẫn khoản thu); bộ nhỏ vẫn nguyên 5 hộ khi không nạp bộ lớn")
    void loads_on_top_of_the_small_demo_without_changing_it() {
        TestApp both = TestApp.create();
        SchemaLoader.loadDemoData(both.db);
        assertEquals(5, both.countRows("households"));
        assertEquals(10, both.countRows("residents"));
        SchemaLoader.loadLargeDemoData(both.db);
        assertEquals(5 + LargeDemoTestData.HOUSEHOLDS, both.countRows("households"));
        assertEquals(10 + LargeDemoTestData.RESIDENTS, both.countRows("residents"));
        assertEquals(5 + 6, both.countRows("fees"));
        assertEquals(1, scalar(both, "SELECT COUNT(*) FROM households WHERE apartment_number = 'A-101'"));
        assertThrows(IllegalStateException.class, () -> SchemaLoader.loadLargeDemoData(both.db));
    }

    @Test
    @DisplayName("T29: nạp lỗi (đã có khoản thu trùng tên và kỳ) thì từ chối bằng thông báo rõ và KHÔNG ghi gì (giao dịch hoàn tác)")
    void conflicting_fee_refuses_and_rolls_back() {
        TestApp fresh = TestApp.create();
        fresh.db.read(c -> {
            try (var st = c.createStatement()) {
                st.execute("INSERT INTO fees (fee_name, name_key, fee_type, period_label, period_key, calc_basis, unit_price, due_date, fee_status, created_by)"
                        + " VALUES ('Phí vệ sinh', 'phí vệ sinh', 'MANDATORY', '11/2026', '11/2026', 'FIXED', 10000.00, '2026-11-30', 'ACTIVE', 'test')");
            }
            return null;
        });
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> SchemaLoader.loadLargeDemoData(fresh.db));
        assertTrue(e.getMessage().contains("chưa có gì được ghi"));
        assertEquals(0, fresh.countRows("households"));
        assertEquals(0, fresh.countRows("residents"));
        assertEquals(1, fresh.countRows("fees"));
    }

    @Test
    @DisplayName("T29: script chỉ dùng INSERT thuần và đúng quy ước của bộ nạp (mỗi câu một dấu chấm phẩy ở cuối dòng, chỉ chú thích cả dòng), chạy được cả MySQL lẫn H2")
    void script_follows_the_portable_conventions() throws IOException {
        String text;
        try (InputStream in = SchemaLoader.class.getResourceAsStream("/db/" + SchemaLoader.LARGE_DEMO_SCRIPT)) {
            assertNotNull(in);
            text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        List<String> statements = SchemaLoader.splitStatements(text);
        assertTrue(statements.size() > 4000, "Mong đợi hàng nghìn câu lệnh nhưng chỉ có " + statements.size());
        long semicolonLines = text.lines().filter(l -> !l.isBlank() && !l.trim().startsWith("--")).filter(l -> l.contains(";")).count();
        long semicolonsInCode = text.lines().filter(l -> !l.isBlank() && !l.trim().startsWith("--")).mapToLong(l -> l.chars().filter(ch -> ch == ';').count()).sum();
        assertEquals(statements.size(), semicolonLines);
        assertEquals(statements.size(), semicolonsInCode, "Không được có dấu chấm phẩy trong chuỗi hay giữa dòng");
        assertTrue(text.lines().filter(l -> !l.isBlank() && !l.trim().startsWith("--")).allMatch(l -> l.endsWith(";") || l.endsWith(",") || l.endsWith("VALUES")));
        for (String statement : statements) {
            assertTrue(statement.startsWith("INSERT INTO "), "Chỉ cho phép INSERT: " + statement);
        }
        assertFalse(text.toUpperCase().contains("ON DUPLICATE"), "Cú pháp riêng của MySQL");
        assertFalse(text.toUpperCase().contains("MERGE INTO"), "Cú pháp riêng của H2");
    }
    // <<< [S3-T29] kết thúc
}
