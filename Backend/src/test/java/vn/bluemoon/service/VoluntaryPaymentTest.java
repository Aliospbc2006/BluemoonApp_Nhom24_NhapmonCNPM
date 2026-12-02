package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.bluemoon.service.PaymentTestData.assertMoney;
import static vn.bluemoon.service.PaymentTestData.charity;
import static vn.bluemoon.service.PaymentTestData.form;
import static vn.bluemoon.service.PaymentTestData.household;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.model.CollectionStatus;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeBalance;
import vn.bluemoon.model.Payment;

/**
 * [S2-T28] Test AC-US21-01..03 khoản thu TỰ NGUYỆN trên BỘ DỮ LIỆU TRÌNH DIỄN (xem {@link PaymentTestData}): "Quỹ từ thiện - Đợt Tết 2027",
 * A-101 đã đóng góp 200.000, B-202 đã đóng góp 50.000, A-102, B-201, C-301 chưa đóng góp. Thủ quỹ đã đăng nhập.
 * Cũng kiểm thử phép tính nợ dùng chung loại khoản tự nguyện (T27) và lựa chọn thiết kế của T26 (thanh toán không qua khoản phải thu).
 */
class VoluntaryPaymentTest {

    // >>> [S2-T28] bắt đầu: dựng bộ dữ liệu trình diễn với thủ quỹ đã đăng nhập
    private TestApp app;
    private Fee charity;

    @BeforeEach
    void setUp() {
        app = PaymentTestData.demo();
        charity = charity(app);
    }

    private Map<String, FeeBalance> byApartment(List<FeeBalance> balances) {
        return balances.stream().collect(Collectors.toMap(FeeBalance::apartmentNumber, b -> b));
    }
    // <<< [S2-T28] kết thúc

    // >>> [S2-T28] bắt đầu: test AC-US21-01 không hiển thị số tiền bắt buộc và số tiền còn thiếu
    @Test
    @DisplayName("AC-US21-01: xem các khoản thu của một hộ, khoản tự nguyện không có số tiền bắt buộc, số còn thiếu và trạng thái")
    void ac_US21_01_voluntary_shows_no_required_or_remaining_amount() {
        List<FeeBalance> a101 = app.ctx.payments.balancesOfHousehold(household(app, "A-101"));

        FeeBalance voluntary = a101.stream().filter(FeeBalance::voluntary).findFirst().orElseThrow();
        assertEquals("Quỹ từ thiện", voluntary.feeName());
        assertNull(voluntary.amountDue(), "Không có số tiền bắt buộc");
        assertNull(voluntary.remaining(), "Không có số tiền còn thiếu");
        assertNull(voluntary.status(), "Không có trạng thái Chưa đóng / Đóng một phần / Đã đóng");
        assertNull(voluntary.receivableId());
        assertMoney("200000", voluntary.paid());
        assertFalse(voluntary.isOutstanding());

        // Khoản bắt buộc cùng hộ vẫn có đủ số liệu
        FeeBalance mandatory = a101.stream().filter(b -> !b.voluntary()).findFirst().orElseThrow();
        assertEquals(CollectionStatus.PAID, mandatory.status());
    }

    @Test
    @DisplayName("AC-US21-01: hộ chưa đóng góp vẫn thấy khoản tự nguyện đang áp dụng, đã đóng góp 0 và không có số còn thiếu")
    void ac_US21_01_household_without_contribution_sees_zero_not_debt() {
        FeeBalance c301 = app.ctx.payments.balancesOfHousehold(household(app, "C-301")).stream()
                .filter(FeeBalance::voluntary).findFirst().orElseThrow();

        assertMoney("0", c301.paid());
        assertEquals(0, c301.paymentCount());
        assertNull(c301.amountDue());
        assertNull(c301.remaining());
        assertNull(c301.status());

        FeeBalance direct = app.ctx.payments.balanceOf(household(app, "C-301"), charity.id()).orElseThrow();
        assertTrue(direct.voluntary());
        assertNull(direct.remaining());
    }
    // <<< [S2-T28] kết thúc

    // >>> [S2-T27][S2-T28] bắt đầu: test AC-US21-02 hộ chưa đóng góp không nằm trong danh sách nợ / chưa đóng
    @Test
    @DisplayName("AC-US21-02: hộ chưa đóng góp không xuất hiện trong danh sách chưa đóng của đợt và không bị tính là còn nợ")
    void ac_US21_02_non_contributor_not_in_unpaid_list() {
        assertTrue(app.ctx.payments.outstandingDues(charity.id()).isEmpty(), "Đợt tự nguyện không bao giờ có hộ chưa đóng");

        Map<String, FeeBalance> contributors = byApartment(app.ctx.payments.balancesOfFee(charity.id()));
        assertEquals(java.util.Set.of("A-101", "B-202"), contributors.keySet(), "Chỉ hộ đã đóng góp có dòng");
        assertTrue(contributors.values().stream().allMatch(FeeBalance::voluntary));
    }

    @Test
    @DisplayName("AC-US21-02: phần nợ của hộ và danh sách nợ chung không bao giờ gồm khoản tự nguyện, dù hộ có hay không đóng góp")
    void ac_US21_02_debt_calculations_exclude_voluntary() {
        List<FeeBalance> all = app.ctx.payments.outstandingDues(null);
        assertTrue(all.stream().noneMatch(FeeBalance::voluntary));
        assertTrue(all.stream().noneMatch(b -> b.feeName().equals("Quỹ từ thiện")));

        // C-301 chưa đóng góp: nợ chỉ gồm Phí dịch vụ 11/2026 (110 m2 x 5.000 = 550.000), không có gì từ đợt từ thiện
        assertMoney("550000", app.ctx.payments.totalOutstanding(household(app, "C-301")));
        // A-101 đã đóng đủ Phí dịch vụ và đóng góp 200.000: không nợ gì, khoản đóng góp không làm đổi (không bù trừ) số nợ
        assertMoney("0", app.ctx.payments.totalOutstanding(household(app, "A-101")));
        // B-202 đóng góp 50.000 nhưng vẫn nợ nguyên Phí dịch vụ (58,75 m2 x 5.000 = 293.750): đóng góp không bù vào nợ
        assertMoney("293750", app.ctx.payments.totalOutstanding(household(app, "B-202")));
    }

    @Test
    @DisplayName("AC-US21-02: ghi thêm đóng góp tự nguyện không làm đổi danh sách nợ chung")
    void ac_US21_02_contributions_do_not_change_outstanding() {
        List<FeeBalance> before = app.ctx.payments.outstandingDues(null);

        app.ctx.payments.record(form(household(app, "C-301"), charity.id(), "1.000.000"));

        assertEquals(before, app.ctx.payments.outstandingDues(null));
    }
    // <<< [S2-T27][S2-T28] kết thúc

    // >>> [S2-T26][S2-T28] bắt đầu: test AC-US21-03 ghi nhận số tiền dương bất kỳ, không so sánh với số phải đóng
    @Test
    @DisplayName("AC-US21-03: thủ quỹ ghi nhận số tiền dương bất kỳ vào đợt tự nguyện, không so sánh với số phải đóng và không qua khoản phải thu")
    void ac_US21_03_any_positive_amount_is_recorded() {
        long c301 = household(app, "C-301");
        long receivablesBefore = app.countRows("receivables");

        for (String amount : new String[] {"1", "1.000", "37.500", "250.000", "5.000.000"}) {
            RecordedPayment result = app.ctx.payments.record(form(c301, charity.id(), amount));

            Payment saved = result.payment();
            assertNull(saved.receivableId(), "Đóng góp tự nguyện tham chiếu trực tiếp (hộ, khoản thu), không có khoản phải thu");
            assertEquals(charity.id(), saved.feeId());
            assertEquals(c301, saved.householdId());
            assertEquals("Đợt Tết 2027", saved.period());
            assertTrue(result.balanceAfter().voluntary());
            assertNull(result.balanceAfter().remaining());
            assertNull(result.balanceAfter().status());
        }

        assertEquals(5, app.ctx.payments.history(c301, charity.id()).size());
        assertMoney("5288501", app.ctx.payments.balanceOf(c301, charity.id()).orElseThrow().paid());  // 1 + 1.000 + 37.500 + 250.000 + 5.000.000
        assertEquals(receivablesBefore, app.countRows("receivables"), "Không sinh khoản phải thu nào");
        assertTrue(app.ctx.payments.outstandingDues(null).stream().noneMatch(b -> b.apartmentNumber().equals("C-301")
                && b.feeId() == charity.id()));
    }

    @Test
    @DisplayName("AC-US21-03: số tiền không dương hoặc không hợp lệ vẫn bị từ chối với khoản tự nguyện; ngày và hình thức vẫn bắt buộc")
    void ac_US21_03_amount_must_still_be_positive() {
        long c301 = household(app, "C-301");
        long before = app.countRows("payments");

        for (String bad : new String[] {"", "0", "-1.000", "abc"}) {
            ValidationException e = assertThrows(ValidationException.class,
                    () -> app.ctx.payments.record(form(c301, charity.id(), bad)), "Số tiền: '" + bad + "'");
            assertTrue(e.fieldErrors().containsKey("amount"));
        }
        assertEquals(before, app.countRows("payments"));
    }

    @Test
    @DisplayName("AC-US21-03: một hộ đóng góp nhiều lần cho cùng đợt, tổng được cộng lại")
    void ac_US21_03_repeat_contributions_accumulate() {
        long a101 = household(app, "A-101");

        RecordedPayment second = app.ctx.payments.record(form(a101, charity.id(), "300.000"));

        assertMoney("500000", second.balanceAfter().paid());  // 200.000 của dữ liệu trình diễn + 300.000
        assertEquals(2, second.balanceAfter().paymentCount());
    }

    @Test
    @DisplayName("AC-US21-03: chưa đăng nhập thì không ghi nhận được đóng góp")
    void ac_US21_03_requires_login() {
        long c301 = household(app, "C-301");
        app.ctx.auth.logout();

        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.payments.record(form(c301, charity.id(), "1.000")));
    }

    @Test
    @DisplayName("T26: khoản tự nguyện đã ngừng áp dụng không nhận đóng góp mới (AC-US17-03)")
    void inactive_voluntary_fee_rejects_new_contributions() {
        app.loginAdmin();
        app.ctx.fees.deactivate(charity.id());
        app.ctx.auth.login(PaymentTestData.TREASURER, PaymentTestData.TREASURER_PASSWORD);

        ValidationException e = assertThrows(ValidationException.class,
                () -> app.ctx.payments.record(form(household(app, "C-301"), charity.id(), "1.000")));
        assertTrue(e.fieldErrors().get("fee").contains("ngừng áp dụng"));
        // Lịch sử đóng góp cũ vẫn xem được
        assertEquals(2, app.ctx.payments.balancesOfFee(charity.id()).size());
    }

    @Test
    @DisplayName("T26: khoản thu tự nguyện đã có đóng góp không xóa được (cổng payments.fee_id), báo lỗi dễ hiểu; khoản chưa dùng vẫn xóa được")
    void voluntary_fee_with_contributions_cannot_be_deleted() {
        app.loginAdmin();
        ValidationException e = assertThrows(ValidationException.class, () -> app.ctx.fees.delete(charity.id()));
        assertTrue(e.fieldErrors().get("fee").contains("đã được sử dụng"));
        assertEquals(charity, app.ctx.fees.get(charity.id()));

        Fee unused = app.ctx.fees.create(FeeTestData.voluntary("Quỹ khuyến học", "Đợt hè 2027"));
        app.ctx.fees.delete(unused.id());
        assertThrows(NotFoundException.class, () -> app.ctx.fees.get(unused.id()));
    }
    // <<< [S2-T26][S2-T28] kết thúc
}
