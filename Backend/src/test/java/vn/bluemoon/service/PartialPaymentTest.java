package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.bluemoon.service.PaymentTestData.assertMoney;
import static vn.bluemoon.service.PaymentTestData.d;
import static vn.bluemoon.service.PaymentTestData.form;
import static vn.bluemoon.service.PaymentTestData.household;
import static vn.bluemoon.service.PaymentTestData.management;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.dao.PaymentDao;
import vn.bluemoon.model.CollectionStatus;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeBalance;
import vn.bluemoon.model.Payment;
import vn.bluemoon.model.PaymentMethod;

/**
 * [S2-T25] Test AC-US23-01..03 thanh toán một phần trên BỘ DỮ LIỆU TRÌNH DIỄN (xem {@link PaymentTestData}), cùng trạng thái "Đóng một phần" ở
 * truy vấn dùng cho màn hình (T24), nhiều thanh toán cho một khoản phải thu (T23), khóa chống ghi chồng (T19) và điểm nối tính lại cho khối D (T20).
 * "Phí quản lý 11/2026": A-101 phải đóng 507.500, chưa có thanh toán. "Phí dịch vụ 11/2026" có thanh toán giả trong dữ liệu trình diễn.
 */
class PartialPaymentTest {

    // >>> [S2-T25] bắt đầu: dựng bộ dữ liệu trình diễn với thủ quỹ đã đăng nhập
    private TestApp app;
    private Fee management;
    private long a101;
    private ExecutorService executor;

    @BeforeEach
    void setUp() {
        app = PaymentTestData.demoWithManagementReceivables();
        management = management(app);
        a101 = household(app, "A-101");
    }

    @AfterEach
    void tearDown() {
        if (executor != null) {
            executor.shutdownNow();
        }
    }

    private Map<String, FeeBalance> byApartment(List<FeeBalance> balances) {
        return balances.stream().collect(Collectors.toMap(FeeBalance::apartmentNumber, b -> b));
    }
    // <<< [S2-T25] kết thúc

    // >>> [S2-T25] bắt đầu: test AC-US23-01 thanh toán nhỏ hơn số phải đóng
    @Test
    @DisplayName("AC-US23-01: nộp số tiền nhỏ hơn thì thanh toán được lưu, trạng thái Đóng một phần, còn lại bằng phải đóng trừ tổng đã nộp")
    void ac_US23_01_partial_payment_is_saved_and_remaining_is_due_minus_paid() {
        RecordedPayment result = app.ctx.payments.record(form(a101, management.id(), "200.000"));

        assertEquals(1, app.ctx.payments.history(a101, management.id()).size());
        assertEquals(CollectionStatus.PARTIAL, result.balanceAfter().status());
        assertEquals("Đóng một phần", result.balanceAfter().status().toString());
        assertMoney("507500", result.balanceAfter().amountDue());
        assertMoney("200000", result.balanceAfter().paid());
        assertMoney("307500", result.balanceAfter().remaining());
    }

    @Test
    @DisplayName("AC-US23-01: nhiều thanh toán cho một khoản phải thu: còn lại = phải đóng trừ tổng mọi lần đã nộp")
    void ac_US23_01_several_payments_accumulate() {
        app.ctx.payments.record(form(a101, management.id(), "100.000"));
        app.ctx.payments.record(form(a101, management.id(), "50.000"));
        RecordedPayment third = app.ctx.payments.record(form(a101, management.id(), "7.500"));

        assertEquals(3, third.balanceAfter().paymentCount());
        assertMoney("157500", third.balanceAfter().paid());
        assertMoney("350000", third.balanceAfter().remaining());
        assertEquals(CollectionStatus.PARTIAL, third.balanceAfter().status());
        assertEquals(1, app.ctx.receivables.listByFee(management.id()).stream()
                .filter(r -> r.householdId() == a101).count(), "Vẫn chỉ một khoản phải thu, nhiều thanh toán");
    }
    // <<< [S2-T25] kết thúc

    // >>> [S2-T25] bắt đầu: test AC-US23-02 thanh toán cuối làm tổng bằng số phải đóng
    @Test
    @DisplayName("AC-US23-02: đang Đóng một phần, thanh toán sau làm tổng đã nộp bằng phải đóng thì thành Đã đóng và còn lại bằng 0")
    void ac_US23_02_final_payment_completes() {
        app.ctx.payments.record(form(a101, management.id(), "200.000"));
        assertEquals(CollectionStatus.PARTIAL, app.ctx.payments.balanceOf(a101, management.id()).orElseThrow().status());

        RecordedPayment result = app.ctx.payments.record(form(a101, management.id(), "307.500"));

        assertEquals(CollectionStatus.PAID, result.balanceAfter().status());
        assertMoney("0", result.balanceAfter().remaining());
        assertMoney("507500", result.balanceAfter().paid());
        assertEquals(2, result.balanceAfter().paymentCount());
    }
    // <<< [S2-T25] kết thúc

    // >>> [S2-T25] bắt đầu: test AC-US23-03 nộp lớn hơn số còn lại bị từ chối và nêu số còn lại
    @Test
    @DisplayName("AC-US23-03: số tiền lớn hơn số còn lại bị từ chối, thông báo nêu số còn lại, không lưu gì")
    void ac_US23_03_amount_over_remaining_is_rejected_with_remaining_shown() {
        app.ctx.payments.record(form(a101, management.id(), "200.000"));
        long before = app.countRows("payments");

        ValidationException e = assertThrows(ValidationException.class,
                () -> app.ctx.payments.record(form(a101, management.id(), "307.501")));

        String message = e.fieldErrors().get("amount");
        assertTrue(message.contains("307.500 đ"), "Thông báo phải nêu số còn lại: " + message);
        assertEquals(before, app.countRows("payments"));
        assertMoney("307500", app.ctx.payments.balanceOf(a101, management.id()).orElseThrow().remaining());
    }

    @Test
    @DisplayName("AC-US23-03: nộp vượt ngay lần đầu cũng bị từ chối; nộp đúng số còn lại thì được (ranh giới)")
    void ac_US23_03_boundary_exact_remaining_ok_one_more_rejected() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> app.ctx.payments.record(form(a101, management.id(), "507.501")));
        assertTrue(e.fieldErrors().get("amount").contains("507.500 đ"));

        RecordedPayment exact = app.ctx.payments.record(form(a101, management.id(), "507.500"));
        assertEquals(CollectionStatus.PAID, exact.balanceAfter().status());
    }
    // <<< [S2-T25] kết thúc

    // >>> [S2-T20][S2-T24][S2-T25] bắt đầu: test trạng thái đóng phí tính đúng, hiển thị trên truy vấn dùng cho màn hình, dữ liệu trình diễn đủ ba trạng thái
    @Test
    @DisplayName("T20: CollectionStatus.of chỉ so sánh giá trị (2.00 = 2), 0 là Chưa đóng, thiếu là Đóng một phần, đủ là Đã đóng")
    void status_function_compares_values() {
        assertEquals(CollectionStatus.UNPAID, CollectionStatus.of(d("100.00"), d("0")));
        assertEquals(CollectionStatus.UNPAID, CollectionStatus.of(d("100.00"), d("0.00")));
        assertEquals(CollectionStatus.PARTIAL, CollectionStatus.of(d("100.00"), d("0.01")));
        assertEquals(CollectionStatus.PARTIAL, CollectionStatus.of(d("100.00"), d("99.99")));
        assertEquals(CollectionStatus.PAID, CollectionStatus.of(d("100.00"), d("100")));
        assertEquals(CollectionStatus.PAID, CollectionStatus.of(d("100"), d("100.00")));
        assertMoney("0", CollectionStatus.remaining(d("100"), d("100.00")));
        assertMoney("40", CollectionStatus.remaining(d("100"), d("60")));
        assertMoney("0", CollectionStatus.remaining(d("100"), d("130")));
        assertEquals("Chưa đóng", CollectionStatus.UNPAID.toString());
        assertEquals("Đã đóng", CollectionStatus.PAID.toString());
    }

    @Test
    @DisplayName("T24: dữ liệu trình diễn của Phí dịch vụ có đủ ba trạng thái và số dư đúng (truy vấn dùng cho màn hình)")
    void demo_data_shows_all_three_statuses() {
        Fee service = PaymentTestData.service(app);
        Map<String, FeeBalance> rows = byApartment(app.ctx.payments.balancesOfFee(service.id()));

        assertEquals(5, rows.size());
        assertEquals(CollectionStatus.PAID, rows.get("A-101").status());
        assertMoney("362500", rows.get("A-101").paid());
        assertMoney("0", rows.get("A-101").remaining());

        assertEquals(CollectionStatus.PARTIAL, rows.get("A-102").status());
        assertMoney("325000", rows.get("A-102").amountDue());
        assertMoney("100000", rows.get("A-102").paid());
        assertMoney("225000", rows.get("A-102").remaining());

        assertEquals(CollectionStatus.PARTIAL, rows.get("B-201").status());
        assertEquals(2, rows.get("B-201").paymentCount(), "Hai thanh toán một phần cho một khoản phải thu");
        assertMoney("450000", rows.get("B-201").amountDue());
        assertMoney("300000", rows.get("B-201").paid());
        assertMoney("150000", rows.get("B-201").remaining());

        assertEquals(CollectionStatus.UNPAID, rows.get("B-202").status());
        assertMoney("293750", rows.get("B-202").remaining());
        assertEquals(CollectionStatus.UNPAID, rows.get("C-301").status());
        assertMoney("550000", rows.get("C-301").remaining());
    }

    @Test
    @DisplayName("T24: số dư của một hộ gồm mọi khoản bắt buộc với trạng thái; khoản phải thu sinh sau hiện ngay là Chưa đóng")
    void household_balances_list_mandatory_with_status() {
        List<FeeBalance> rows = app.ctx.payments.balancesOfHousehold(a101).stream().filter(b -> !b.voluntary()).toList();

        assertEquals(2, rows.size(), "Phí dịch vụ (đã đóng đủ) và Phí quản lý (chưa đóng)");
        Map<String, FeeBalance> byFee = rows.stream().collect(Collectors.toMap(FeeBalance::feeName, b -> b));
        assertEquals(CollectionStatus.PAID, byFee.get("Phí dịch vụ").status());
        assertEquals(CollectionStatus.UNPAID, byFee.get("Phí quản lý").status());
    }

    @Test
    @DisplayName("T23: nợ (còn phải đóng) gồm khoản Chưa đóng và Đóng một phần theo số còn lại, không gồm khoản Đã đóng")
    void outstanding_includes_unpaid_and_partial_only() {
        Fee service = PaymentTestData.service(app);
        List<FeeBalance> debts = app.ctx.payments.outstandingDues(service.id());

        assertEquals(List.of("A-102", "B-201", "B-202", "C-301"),
                debts.stream().map(FeeBalance::apartmentNumber).toList(), "A-101 đã đóng đủ nên không nợ");
        assertTrue(debts.stream().allMatch(FeeBalance::isOutstanding));
        assertMoney("225000", debts.get(0).remaining());

        app.ctx.payments.record(form(household(app, "A-102"), service.id(), "225.000"));
        assertFalse(app.ctx.payments.outstandingDues(service.id()).stream().anyMatch(b -> b.apartmentNumber().equals("A-102")),
                "Đóng đủ phần còn lại thì hết nợ");
        assertMoney("455000", app.ctx.payments.totalOutstanding(household(app, "A-102")));  // chỉ còn nợ Phí quản lý 11/2026 (65 m2 x 7.000)
    }
    // <<< [S2-T20][S2-T24][S2-T25] kết thúc

    // >>> [S2-T19][S2-T25] bắt đầu: test khóa dòng khoản phải thu: hai thanh toán đồng thời không cùng vượt số phải đóng
    @Test
    @DisplayName("T19: thanh toán đồng thời cho một khoản phải thu: người đến sau chờ khóa, thấy thanh toán của người trước và không nộp vượt")
    void concurrent_payment_waits_for_lock_and_cannot_overpay() throws Exception {
        long receivableId = app.ctx.receivables.find(a101, management.id()).orElseThrow().id();
        PaymentDao dao = new PaymentDao();
        CountDownLatch locked = new CountDownLatch(1);
        executor = Executors.newSingleThreadExecutor();

        // Người thứ nhất: khóa khoản phải thu, giữ khóa một lúc rồi ghi đủ số phải đóng.
        Future<?> first = executor.submit(() -> app.db.inTransaction(c -> {
            dao.lockReceivable(c, receivableId);
            locked.countDown();
            try {
                Thread.sleep(600);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            dao.insert(c, a101, management.id(), receivableId, "11/2026", d("507500.00"), LocalDate.of(2026, 11, 3),
                    PaymentMethod.CASH, "nguoi.thu.1", LocalDateTime.of(2026, 11, 3, 10, 0));
            return null;
        }));
        assertTrue(locked.await(5, TimeUnit.SECONDS));

        // Người thứ hai (luồng chính) thử nộp đủ số phải đóng ngay khi người thứ nhất đang giữ khóa.
        // Nếu KHÔNG có khóa dòng, người này đọc tổng đã nộp = 0, thành công và khoản phải thu bị nộp gấp đôi.
        ValidationException e = assertThrows(ValidationException.class,
                () -> app.ctx.payments.record(form(a101, management.id(), "507.500")));
        first.get(10, TimeUnit.SECONDS);

        assertTrue(e.fieldErrors().get("amount").contains("đã đóng đủ"), e.getMessage());
        assertEquals(1, app.ctx.payments.history(a101, management.id()).size());
        assertMoney("507500", app.ctx.payments.balanceOf(a101, management.id()).orElseThrow().paid());
    }
    // <<< [S2-T19][S2-T25] kết thúc

    // >>> [S2-T20][S2-T23][S2-T25] bắt đầu: test điểm nối cho khối D: trạng thái là giá trị TÍNH, đổi dòng thanh toán rồi tính lại bằng cùng một hàm
    @Test
    @DisplayName("T20/T23: trạng thái được tính lại từ thanh toán còn hiệu lực: dòng đã hủy không được cộng (điểm nối cho khối D)")
    void cancelled_payment_is_excluded_when_recomputing() {
        RecordedPayment first = app.ctx.payments.record(form(a101, management.id(), "300.000"));
        app.ctx.payments.record(form(a101, management.id(), "207.500"));
        long receivableId = first.balanceAfter().receivableId();
        assertEquals(CollectionStatus.PAID, app.ctx.payments.balanceOf(a101, management.id()).orElseThrow().status());

        // Khối D sẽ hủy bằng thao tác của nó; ở đây mô phỏng bằng cách đổi cột payment_status của một dòng.
        app.db.inTransaction(c -> {
            try (var st = c.createStatement()) {
                st.execute("UPDATE payments SET payment_status = 'CANCELLED' WHERE id = " + first.payment().id());
            }
            FeeBalance recomputed = app.ctx.payments.balanceOfReceivable(c, receivableId);
            assertEquals(CollectionStatus.PARTIAL, recomputed.status());
            assertMoney("207500", recomputed.paid());
            assertMoney("300000", recomputed.remaining());
            return null;
        });

        assertEquals(2, app.ctx.payments.history(a101, management.id()).size(), "Dòng đã hủy vẫn nằm trong lịch sử");
        assertEquals(CollectionStatus.PARTIAL, app.ctx.payments.balanceOf(a101, management.id()).orElseThrow().status());
        // Số còn lại đã được trả lại nên nộp bù được đúng 300.000, không hơn.
        assertThrows(ValidationException.class, () -> app.ctx.payments.record(form(a101, management.id(), "300.001")));
        assertEquals(CollectionStatus.PAID, app.ctx.payments.record(form(a101, management.id(), "300.000")).balanceAfter().status());
    }
    // <<< [S2-T20][S2-T23][S2-T25] kết thúc
}
