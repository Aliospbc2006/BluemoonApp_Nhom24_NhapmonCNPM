package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.dao.AccountStatusDao;
import vn.bluemoon.model.AccountStatus;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeType;
import vn.bluemoon.model.Receivable;
import vn.bluemoon.model.Role;

// >>> [S2-T42] bắt đầu: test các sửa sau rà soát Opus: F2 (đơn giá chụp khi đồng hồ lệch), F3 (chuẩn hóa Unicode tên khoản thu), F4 (vô hiệu hóa đồng thời cùng một tài khoản)
/**
 * [S2-T42] Test các phát hiện F2, F3, F4 của lần rà soát Opus (F1 nằm ở {@link WriteIsolationTest}). Chạy trên H2; chưa chạy trên MySQL thật.
 */
class ReviewOpusFixesTest {

    private TestApp app;
    private ExecutorService executor;

    @BeforeEach
    void setUp() {
        app = TestApp.create();
        app.loginAdmin();
    }

    @AfterEach
    void tearDown() {
        if (executor != null) {
            executor.shutdownNow();
        }
    }

    private static void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual), "Mong đợi " + expected + " nhưng là " + actual);
    }

    // ---------- F2: đơn giá chụp khi sinh khoản phải thu không phụ thuộc đồng hồ máy ----------

    @Test
    @DisplayName("F2: đồng hồ máy chạy lệch (phiên bản giá mới có hiệu lực sau 'bây giờ') thì khoản phải thu vẫn chụp đơn giá đang hiển thị, không chụp giá cũ")
    void f2_generate_captures_displayed_price_even_when_clock_is_behind() {
        Fee fee = app.ctx.fees.create(FeeTestData.mandatory("Phí quản lý", "11/2026"));   // 7.000 lúc 10:00
        app.clock.advance(Duration.ofHours(5));
        app.ctx.fees.update(fee.id(), new FeeUpdateForm("8000", "30/11/2026"));             // máy có đồng hồ nhanh đổi giá
        app.clock.advance(Duration.ofHours(-3));                                           // máy khác (đồng hồ chậm hơn) sinh khoản phải thu
        app.ctx.fees.update(fee.id(), new FeeUpdateForm("9000", "30/11/2026"));             // effective_from bị đẩy về sau, vẫn sau 'bây giờ'
        app.household("A-101");  // 75,5 m2

        // Tái hiện: theo đồng hồ máy thì phiên bản giá hiện hành vẫn là 7.000 (hai phiên bản mới đều có hiệu lực SAU bây giờ).
        assertMoney("7000", app.db.read(c -> app.ctx.fees.currentUnitPrice(c, fee.id())).orElseThrow());
        // Nhưng người dùng đang thấy 9.000.
        assertMoney("9000", app.ctx.fees.get(fee.id()).unitPrice());

        ReceivableGeneration result = app.ctx.receivables.generate(fee.id());

        assertEquals(1, result.created().size());
        Receivable r = result.created().get(0);
        assertMoney("9000", r.unitPrice());
        assertMoney("679500", r.amountDue());  // 75,5 x 9.000
        assertMoney("9000", app.ctx.receivables.get(r.id()).unitPrice());
        assertMoney("9000", app.db.read(c -> app.ctx.fees.latestUnitPrice(c, fee.id())).orElseThrow());
    }

    @Test
    @DisplayName("F2: đổi giá nhiều lần rồi sinh: khoản phải thu chụp đúng giá lần lưu sau cùng (bằng fees.unit_price)")
    void f2_latest_unit_price_equals_fee_unit_price_after_every_change() {
        Fee fee = app.ctx.fees.create(FeeTestData.mandatory("Phí quản lý", "11/2026"));
        for (String price : new String[] {"8000", "7500", "12000"}) {
            app.clock.advance(Duration.ofMinutes(1));
            app.ctx.fees.update(fee.id(), new FeeUpdateForm(price, "30/11/2026"));
            assertEquals(0, app.ctx.fees.get(fee.id()).unitPrice().compareTo(
                    app.db.read(c -> app.ctx.fees.latestUnitPrice(c, fee.id())).orElseThrow()));
        }
    }

    // ---------- F3: chuẩn hóa Unicode NFC trước khi so trùng / lưu ----------

    @Test
    @DisplayName("F3: tên khoản thu gõ dạng Unicode tổ hợp (NFD) và dạng dựng sẵn (NFC) được coi là TRÙNG nhau (AC-US16-04)")
    void f3_nfd_and_nfc_names_are_duplicates() {
        String nfc = Normalizer.normalize("Phí quản lý", Normalizer.Form.NFC);
        String nfd = Normalizer.normalize("Phí quản lý", Normalizer.Form.NFD);
        assertFalse(nfc.equals(nfd), "Điều kiện của test: hai dạng là hai chuỗi khác nhau");
        app.ctx.fees.create(FeeTestData.mandatory(nfc, "11/2026"));

        ValidationException e = assertThrows(ValidationException.class,
                () -> app.ctx.fees.create(FeeTestData.mandatory(nfd, "11/2026")));
        assertTrue(e.fieldErrors().containsKey("name"), e.getMessage());
        assertEquals(1, app.countRows("fees"));
    }

    @Test
    @DisplayName("F3: kỳ gõ dạng NFD cũng bị coi là trùng với kỳ dạng NFC; tên và kỳ được lưu dạng NFC")
    void f3_period_nfd_is_duplicate_and_stored_value_is_nfc() {
        String periodNfc = Normalizer.normalize("Đợt Tết 2027", Normalizer.Form.NFC);
        String periodNfd = Normalizer.normalize(periodNfc, Normalizer.Form.NFD);
        Fee created = app.ctx.fees.create(new FeeForm(Normalizer.normalize("Quỹ từ thiện", Normalizer.Form.NFD), FeeType.VOLUNTARY,
                periodNfd, null, "", "20/01/2027"));

        assertTrue(Normalizer.isNormalized(created.name(), Normalizer.Form.NFC), "Tên lưu ở dạng NFC");
        assertTrue(Normalizer.isNormalized(created.period(), Normalizer.Form.NFC), "Kỳ lưu ở dạng NFC");
        assertEquals(periodNfc, app.ctx.fees.get(created.id()).period());
        assertThrows(ValidationException.class, () -> app.ctx.fees.create(new FeeForm("Quỹ từ thiện", FeeType.VOLUNTARY,
                periodNfc, null, "", "20/01/2027")));
    }

    @Test
    @DisplayName("F3: hai khoản chỉ khác dấu (Quỹ / Quy) là HAI khoản khác nhau, không bị coi là trùng (cột name_key so theo byte, utf8mb4_bin)")
    void f3_names_differing_only_by_diacritics_are_distinct() {
        app.ctx.fees.create(FeeTestData.mandatory("Quỹ bảo trì", "11/2026"));
        app.ctx.fees.create(FeeTestData.mandatory("Quy bao tri", "11/2026"));
        assertEquals(2, app.countRows("fees"));
    }

    // ---------- F4: vô hiệu hóa đồng thời cùng một tài khoản ----------

    @Test
    @DisplayName("F4: hai quản trị cùng vô hiệu hóa MỘT tài khoản: người đến sau nhận thông báo nghiệp vụ 'đã bị vô hiệu hóa từ trước', không phải lỗi trùng khóa chính")
    void f4_concurrent_deactivate_same_account_gives_business_message() throws Exception {
        app.ctx.accounts.create("thu.quy2", "Thủ quỹ hai", Role.TREASURER, "MatKhau#Thuquy2");
        long id = app.ctx.accounts.list().stream().filter(a -> a.username().equals("thu.quy2")).findFirst().orElseThrow().id();
        AccountStatusDao statuses = new AccountStatusDao();
        CountDownLatch locked = new CountDownLatch(1);
        executor = Executors.newSingleThreadExecutor();

        // Người thứ nhất khóa (đúng thứ tự khóa của deactivate), giữ một lúc rồi ghi trạng thái "vô hiệu hóa" lần đầu (INSERT dòng trạng thái).
        Future<?> first = executor.submit(() -> app.db.inWriteTransaction(c -> {
            statuses.lockAdmins(c);
            statuses.lockAccount(c, id);
            locked.countDown();
            try {
                Thread.sleep(600);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            statuses.setStatus(c, id, AccountStatus.DISABLED, "quan.tri.khac");
            return null;
        }));
        assertTrue(locked.await(5, TimeUnit.SECONDS));

        ValidationException e = assertThrows(ValidationException.class, () -> app.ctx.accounts.deactivate(id));
        first.get(10, TimeUnit.SECONDS);

        assertTrue(e.fieldErrors().get("account").contains("đã bị vô hiệu hóa từ trước"), e.getMessage());
        assertEquals(1, app.countRows("account_status"), "Đúng một dòng trạng thái");
    }

    @Test
    @DisplayName("F4: hai quản trị cùng kích hoạt lại MỘT tài khoản: người đến sau nhận thông báo 'đang hoạt động'")
    void f4_concurrent_reactivate_same_account_gives_business_message() throws Exception {
        app.ctx.accounts.create("thu.quy2", "Thủ quỹ hai", Role.TREASURER, "MatKhau#Thuquy2");
        long id = app.ctx.accounts.list().stream().filter(a -> a.username().equals("thu.quy2")).findFirst().orElseThrow().id();
        app.ctx.accounts.deactivate(id);
        AccountStatusDao statuses = new AccountStatusDao();
        CountDownLatch locked = new CountDownLatch(1);
        executor = Executors.newSingleThreadExecutor();

        Future<?> first = executor.submit(() -> app.db.inWriteTransaction(c -> {
            statuses.lockAccount(c, id);
            locked.countDown();
            try {
                Thread.sleep(600);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            statuses.setStatus(c, id, AccountStatus.ACTIVE, "quan.tri.khac");
            return null;
        }));
        assertTrue(locked.await(5, TimeUnit.SECONDS));

        ValidationException e = assertThrows(ValidationException.class, () -> app.ctx.accounts.reactivate(id));
        first.get(10, TimeUnit.SECONDS);

        assertTrue(e.fieldErrors().get("account").contains("đang hoạt động"), e.getMessage());
    }

    @Test
    @DisplayName("F4: vô hiệu hóa hoặc kích hoạt lại tài khoản không tồn tại báo không tìm thấy (NotFoundException)")
    void f4_unknown_account_is_not_found() {
        assertThrows(NotFoundException.class, () -> app.ctx.accounts.deactivate(987654));
        assertThrows(NotFoundException.class, () -> app.ctx.accounts.reactivate(987654));
    }
}
// <<< [S2-T42] kết thúc
