package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.bluemoon.service.PaymentTestData.assertMoney;
import static vn.bluemoon.service.PaymentTestData.charity;
import static vn.bluemoon.service.PaymentTestData.form;
import static vn.bluemoon.service.PaymentTestData.household;
import static vn.bluemoon.service.PaymentTestData.management;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.model.CollectionStatus;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeBalance;
import vn.bluemoon.model.Payment;
import vn.bluemoon.model.PaymentMethod;
import vn.bluemoon.model.PaymentRecordStatus;
import vn.bluemoon.model.PaymentRevision;
import vn.bluemoon.model.PaymentRevisionType;
import vn.bluemoon.model.StatusRecalculationRule;

/**
 * [S2-T33] Test AC-US26-01..04 sửa / hủy thanh toán trên BỘ DỮ LIỆU TRÌNH DIỄN (xem {@link PaymentTestData}), thủ quỹ đã đăng nhập.
 * "Phí quản lý 11/2026": A-101 phải đóng 507.500, B-202 phải đóng 411.250, chưa có thanh toán. Khoản "Quỹ từ thiện" (tự nguyện): A-101 đã
 * đóng góp 200.000 trong dữ liệu trình diễn. Kèm quy tắc tính lại (S2-T29, ĐỀ XUẤT) và kiểm tra quyền.
 */
class PaymentCorrectionTest {

    // >>> [S2-T33] bắt đầu: dựng bộ dữ liệu trình diễn với thủ quỹ đã đăng nhập và các hàm hỗ trợ
    private TestApp app;
    private Fee management;
    private long a101;

    @BeforeEach
    void setUp() {
        app = PaymentTestData.demoWithManagementReceivables();
        management = management(app);
        a101 = household(app, "A-101");
    }

    private long pay(String amount) {
        return app.ctx.payments.record(form(a101, management.id(), amount)).payment().id();
    }

    private static PaymentEditForm edit(String amount, String paidOn, PaymentMethod method, String reason) {
        return new PaymentEditForm(amount, paidOn, method, reason);
    }

    private FeeBalance balance() {
        return app.ctx.payments.balanceOf(a101, management.id()).orElseThrow();
    }
    // <<< [S2-T33] kết thúc

    // >>> [S2-T33] bắt đầu: test AC-US26-01 hủy kèm lý do: đánh dấu Đã hủy, không còn trong tổng, giữ bản ghi gốc
    @Test
    @DisplayName("AC-US26-01: hủy kèm lý do thì thanh toán Đã hủy, không còn trong tổng, bản ghi gốc được giữ và có dòng lịch sử")
    void ac_US26_01_cancel_marks_cancelled_excludes_from_totals_and_keeps_original() {
        long first = pay("300.000");
        pay("207.500");
        assertEquals(CollectionStatus.PAID, balance().status());
        long rowsBefore = app.countRows("payments");

        PaymentCorrection result = app.ctx.payments.cancel(first, "Ghi nhầm hộ");

        assertEquals(rowsBefore, app.countRows("payments"), "Không xóa dòng nào");
        Payment cancelled = app.ctx.payments.get(first);
        assertEquals(PaymentRecordStatus.CANCELLED, cancelled.status());
        assertEquals("Đã hủy", cancelled.status().toString());
        assertFalse(cancelled.isActive());
        assertMoney("300000", cancelled.amount());
        assertEquals(LocalDate.of(2026, 11, 3), cancelled.paidOn());
        assertEquals(PaymentMethod.CASH, cancelled.method());
        assertEquals(PaymentTestData.TREASURER, cancelled.recordedBy());

        assertMoney("207500", balance().paid());
        assertEquals(1, balance().paymentCount(), "Chỉ còn một thanh toán còn hiệu lực");
        assertEquals(2, app.ctx.payments.history(a101, management.id()).size(), "Lịch sử vẫn liệt kê cả dòng đã hủy");

        PaymentRevision revision = result.revision();
        assertEquals(PaymentRevisionType.CANCEL, revision.type());
        assertEquals("Ghi nhầm hộ", revision.reason());
        assertEquals(PaymentTestData.TREASURER, revision.changedBy());
        assertMoney("300000", revision.oldAmount());
        assertEquals(first, revision.paymentId());
        assertEquals(1, app.countRows("payment_revisions"));
        assertEquals(PaymentRecordStatus.CANCELLED, result.payment().status());
    }

    @Test
    @DisplayName("AC-US26-01: thanh toán đã hủy không còn được tính vào nợ / tổng của hộ: hủy thanh toán duy nhất thì khoản nợ quay lại đủ")
    void ac_US26_01_cancelled_payment_no_longer_counts_in_outstanding() {
        long only = pay("507.500");
        assertTrue(app.ctx.payments.outstandingDues(management.id()).stream().noneMatch(b -> b.householdId() == a101));

        app.ctx.payments.cancel(only, "Hộ chưa đưa tiền");

        FeeBalance back = app.ctx.payments.outstandingDues(management.id()).stream()
                .filter(b -> b.householdId() == a101).findFirst().orElseThrow();
        assertMoney("507500", back.remaining());
        assertMoney("0", back.paid());
    }
    // <<< [S2-T33] kết thúc

    // >>> [S2-T33] bắt đầu: test AC-US26-02 sửa số tiền hoặc ngày kèm lý do: giá trị mới được dùng, giá trị cũ còn trong lịch sử
    @Test
    @DisplayName("AC-US26-02: sửa số tiền kèm lý do thì giá trị mới được dùng và giá trị cũ vẫn còn trong lịch sử")
    void ac_US26_02_edit_amount_uses_new_value_and_keeps_old_in_history() {
        long id = pay("100.000");

        PaymentCorrection result = app.ctx.payments.edit(id, edit("120.000", "03/11/2026", PaymentMethod.CASH, "Nhập thiếu 20.000"));

        Payment now = app.ctx.payments.get(id);
        assertMoney("120000", now.amount());
        assertTrue(now.isActive());
        assertMoney("120000", balance().paid());
        assertMoney("387500", balance().remaining());

        List<PaymentRevision> history = app.ctx.payments.revisionsOf(id);
        assertEquals(1, history.size());
        PaymentRevision revision = history.get(0);
        assertEquals(PaymentRevisionType.EDIT, revision.type());
        assertMoney("100000", revision.oldAmount());
        assertMoney("120000", revision.newAmount());
        assertEquals("Nhập thiếu 20.000", revision.reason());
        assertEquals(PaymentTestData.TREASURER, revision.changedBy());
        assertEquals(revision, result.revision());
        assertEquals("Sửa Số tiền: 100.000 đ -> 120.000 đ", PaymentService.describeRevision(revision));
    }

    @Test
    @DisplayName("AC-US26-02: sửa ngày nộp và hình thức, giá trị cũ còn trong lịch sử; sửa hai lần giữ cả hai lần")
    void ac_US26_02_edit_date_and_method_and_two_edits_keep_both_old_values() {
        long id = pay("100.000");

        app.ctx.payments.edit(id, edit("100.000", "02/11/2026", PaymentMethod.CASH, "Nộp hôm qua"));
        app.ctx.payments.edit(id, edit("100.000", "02/11/2026", PaymentMethod.BANK_TRANSFER, "Hộ chuyển khoản"));

        Payment now = app.ctx.payments.get(id);
        assertEquals(LocalDate.of(2026, 11, 2), now.paidOn());
        assertEquals(PaymentMethod.BANK_TRANSFER, now.method());
        List<PaymentRevision> history = app.ctx.payments.revisionsOf(id);
        assertEquals(2, history.size());
        assertEquals(LocalDate.of(2026, 11, 3), history.get(0).oldPaidOn(), "Lần sửa đầu giữ ngày cũ 03/11/2026");
        assertEquals(LocalDate.of(2026, 11, 2), history.get(0).newPaidOn());
        assertEquals(PaymentMethod.CASH, history.get(1).oldMethod(), "Lần sửa sau giữ hình thức cũ");
        assertEquals(PaymentMethod.BANK_TRANSFER, history.get(1).newMethod());
        assertEquals(2, app.ctx.payments.revisions(a101, management.id()).size());
    }
    // <<< [S2-T33] kết thúc

    // >>> [S2-T33] bắt đầu: test AC-US26-03 lý do để trống bị từ chối cho cả sửa và hủy, không thay đổi gì
    @Test
    @DisplayName("AC-US26-03: lý do để trống (rỗng, khoảng trắng, null) khi hủy bị từ chối, thông báo lý do bắt buộc, không đổi gì")
    void ac_US26_03_blank_reason_rejected_for_cancel() {
        long id = pay("100.000");
        long revisionsBefore = app.countRows("payment_revisions");

        for (String blank : new String[] {"", "   ", null}) {
            ValidationException e = assertThrows(ValidationException.class, () -> app.ctx.payments.cancel(id, blank));
            String message = e.fieldErrors().get("reason");
            assertTrue(message.contains("Lý do") && message.contains("bắt buộc"), message);
        }
        assertTrue(app.ctx.payments.get(id).isActive());
        assertEquals(revisionsBefore, app.countRows("payment_revisions"));
        assertMoney("100000", balance().paid());
    }

    @Test
    @DisplayName("AC-US26-03: lý do để trống khi sửa bị từ chối, giá trị cũ giữ nguyên, không có dòng lịch sử")
    void ac_US26_03_blank_reason_rejected_for_edit() {
        long id = pay("100.000");

        for (String blank : new String[] {"", "  \t ", null}) {
            ValidationException e = assertThrows(ValidationException.class,
                    () -> app.ctx.payments.edit(id, edit("150.000", "03/11/2026", PaymentMethod.CASH, blank)));
            assertTrue(e.fieldErrors().get("reason").contains("bắt buộc"));
        }
        assertMoney("100000", app.ctx.payments.get(id).amount());
        assertEquals(0, app.countRows("payment_revisions"));
    }

    @Test
    @DisplayName("AC-US26-03: số tiền / ngày / hình thức sai khi sửa cũng bị từ chối theo từng trường, không đổi gì")
    void ac_US26_03_invalid_edit_fields_rejected_per_field() {
        long id = pay("100.000");

        ValidationException e = assertThrows(ValidationException.class, () -> app.ctx.payments.edit(id, edit("1.000,5", "31/02/2026", null, "x")));
        assertTrue(e.fieldErrors().containsKey("amount"));
        assertTrue(e.fieldErrors().containsKey("paidOn"));
        assertTrue(e.fieldErrors().containsKey("method"));
        e = assertThrows(ValidationException.class, () -> app.ctx.payments.edit(id, edit("100.000", "04/11/2026", PaymentMethod.CASH, "x")));
        assertTrue(e.fieldErrors().get("paidOn").contains("tương lai"));
        e = assertThrows(ValidationException.class, () -> app.ctx.payments.edit(id, edit("100.000", "03/11/2026", PaymentMethod.CASH, "x")));
        assertTrue(e.fieldErrors().get("payment").contains("Không có giá trị nào thay đổi"));
        assertMoney("100000", app.ctx.payments.get(id).amount());
        assertEquals(0, app.countRows("payment_revisions"));
    }
    // <<< [S2-T33] kết thúc

    // >>> [S2-T33] bắt đầu: test AC-US26-04 trạng thái đóng phí được tính lại từ các thanh toán còn hiệu lực sau khi sửa hoặc hủy
    @Test
    @DisplayName("AC-US26-04: Đã đóng -> hủy một thanh toán -> Đóng một phần; hủy nốt thanh toán còn lại -> Chưa đóng")
    void ac_US26_04_cancel_recomputes_paid_to_partial_to_unpaid() {
        long first = pay("300.000");
        long second = pay("207.500");
        assertEquals(CollectionStatus.PAID, balance().status());

        PaymentCorrection one = app.ctx.payments.cancel(first, "Ghi nhầm");
        assertEquals(CollectionStatus.PAID, one.balanceBefore().status());
        assertEquals(CollectionStatus.PARTIAL, one.balanceAfter().status());
        assertMoney("300000", one.balanceAfter().remaining());
        assertEquals(CollectionStatus.PARTIAL, balance().status());

        PaymentCorrection two = app.ctx.payments.cancel(second, "Ghi nhầm tiếp");
        assertEquals(CollectionStatus.UNPAID, two.balanceAfter().status());
        assertEquals(CollectionStatus.UNPAID, balance().status());
        assertMoney("507500", balance().remaining());
        assertEquals(0, balance().paymentCount());
    }

    @Test
    @DisplayName("AC-US26-04: sửa số tiền làm trạng thái đổi theo tổng mới (Đóng một phần <-> Đã đóng)")
    void ac_US26_04_edit_recomputes_status_both_directions() {
        long id = pay("200.000");
        assertEquals(CollectionStatus.PARTIAL, balance().status());

        PaymentCorrection up = app.ctx.payments.edit(id, edit("507.500", "03/11/2026", PaymentMethod.CASH, "Hộ đóng đủ"));
        assertEquals(CollectionStatus.PARTIAL, up.balanceBefore().status());
        assertEquals(CollectionStatus.PAID, up.balanceAfter().status());
        assertMoney("0", balance().remaining());

        PaymentCorrection down = app.ctx.payments.edit(id, edit("100.000", "03/11/2026", PaymentMethod.CASH, "Nhập dư"));
        assertEquals(CollectionStatus.PAID, down.balanceBefore().status());
        assertEquals(CollectionStatus.PARTIAL, down.balanceAfter().status());
        assertMoney("407500", balance().remaining());
    }

    @Test
    @DisplayName("AC-US26-04: sửa số tiền làm tổng vượt số phải đóng bị từ chối, nêu số tối đa, không đổi gì")
    void ac_US26_04_edit_over_remaining_is_rejected_with_maximum() {
        long first = pay("300.000");
        pay("100.000");
        long revisionsBefore = app.countRows("payment_revisions");

        ValidationException e = assertThrows(ValidationException.class,
                () -> app.ctx.payments.edit(first, edit("407.501", "03/11/2026", PaymentMethod.CASH, "Sửa lên")));
        assertTrue(e.fieldErrors().get("amount").contains("407.500 đ"), e.fieldErrors().get("amount"));
        assertMoney("300000", app.ctx.payments.get(first).amount());
        assertEquals(revisionsBefore, app.countRows("payment_revisions"));

        PaymentCorrection exact = app.ctx.payments.edit(first, edit("407.500", "03/11/2026", PaymentMethod.CASH, "Sửa lên đúng mức"));
        assertEquals(CollectionStatus.PAID, exact.balanceAfter().status());
    }

    @Test
    @DisplayName("AC-US26-04: tiền của thanh toán đã hủy được trả lại số còn lại, nên nộp bù được đúng mức, không hơn")
    void ac_US26_04_cancelled_amount_becomes_payable_again() {
        long id = pay("300.000");
        app.ctx.payments.cancel(id, "Ghi nhầm");

        assertThrows(ValidationException.class, () -> app.ctx.payments.record(form(a101, management.id(), "507.501")));
        assertEquals(CollectionStatus.PAID, app.ctx.payments.record(form(a101, management.id(), "507.500")).balanceAfter().status());
    }

    @Test
    @DisplayName("AC-US26-04: khoản tự nguyện: hủy đóng góp duy nhất thì tổng về 0 (không lỗi), sửa số tiền đóng góp theo số dương bất kỳ")
    void ac_US26_04_voluntary_cancel_goes_to_zero_and_edit_any_positive() {
        Fee charity = charity(app);
        long contribution = app.ctx.payments.record(form(household(app, "C-301"), charity.id(), "50.000")).payment().id();

        PaymentCorrection edited = app.ctx.payments.edit(contribution, edit("5.000.000", "03/11/2026", PaymentMethod.CASH, "Hộ góp thêm"));
        assertTrue(edited.balanceAfter().voluntary());
        assertMoney("5000000", edited.balanceAfter().paid());
        assertEquals(null, edited.balanceAfter().status(), "Khoản tự nguyện không có trạng thái đóng phí");

        PaymentCorrection cancelled = app.ctx.payments.cancel(contribution, "Hộ rút lại");
        assertTrue(cancelled.balanceAfter().voluntary());
        assertMoney("0", cancelled.balanceAfter().paid());
        assertEquals(0, cancelled.balanceAfter().paymentCount());
        assertTrue(app.ctx.payments.balancesOfFee(charity.id()).stream().noneMatch(b -> b.apartmentNumber().equals("C-301")),
                "Hộ không còn đóng góp nào thì không có dòng, không bị coi là nợ");
        assertEquals(1, app.ctx.payments.history(household(app, "C-301"), charity.id()).size());
    }
    // <<< [S2-T33] kết thúc

    // >>> [S2-T33] bắt đầu: test thanh toán đã hủy là bản ghi cuối cùng, không tồn tại, nhật ký người thao tác
    @Test
    @DisplayName("Thanh toán đã hủy không sửa, không hủy lại được (báo lỗi, không thêm dòng lịch sử); mã không tồn tại báo không tìm thấy")
    void cancelled_payment_cannot_be_edited_or_cancelled_again() {
        long id = pay("100.000");
        app.ctx.payments.cancel(id, "Ghi nhầm");
        long revisions = app.countRows("payment_revisions");

        ValidationException again = assertThrows(ValidationException.class, () -> app.ctx.payments.cancel(id, "Hủy lần nữa"));
        assertTrue(again.fieldErrors().get("payment").contains("đã bị hủy"));
        ValidationException editCancelled = assertThrows(ValidationException.class,
                () -> app.ctx.payments.edit(id, edit("200.000", "03/11/2026", PaymentMethod.CASH, "Sửa sau khi hủy")));
        assertTrue(editCancelled.fieldErrors().get("payment").contains("đã bị hủy"));
        assertEquals(revisions, app.countRows("payment_revisions"));

        assertThrows(NotFoundException.class, () -> app.ctx.payments.cancel(999_999, "x"));
        assertThrows(NotFoundException.class, () -> app.ctx.payments.edit(999_999, edit("1.000", "03/11/2026", PaymentMethod.CASH, "x")));
    }

    @Test
    @DisplayName("Nhật ký: ghi ai sửa / hủy, lúc nào, lý do (Quản trị và Thủ quỹ đều sửa / hủy được)")
    void revision_log_records_who_when_and_why() {
        long id = pay("100.000");
        app.ctx.payments.edit(id, edit("110.000", "03/11/2026", PaymentMethod.CASH, "Sửa bởi thủ quỹ"));
        app.loginAdmin();
        app.ctx.payments.cancel(id, "Hủy bởi quản trị");

        List<PaymentRevision> log = app.ctx.payments.revisionsOf(id);
        assertEquals(2, log.size());
        assertEquals(PaymentTestData.TREASURER, log.get(0).changedBy());
        assertEquals("admin", log.get(1).changedBy());
        assertEquals("Hủy bởi quản trị", log.get(1).reason());
        assertEquals(java.time.LocalDateTime.of(2026, 11, 3, 10, 0), log.get(1).changedAt(), "Giờ lấy từ đồng hồ của ứng dụng (10:00 giờ Việt Nam)");
    }
    // <<< [S2-T33] kết thúc

    // >>> [S2-T29][S2-T33] bắt đầu: test quy tắc tính lại (ĐỀ XUẤT mặc định và phương án thận trọng), chỉ đổi ở MỘT chỗ
    @Test
    @DisplayName("T29: quy tắc mặc định (đề xuất) là tính lại từ thanh toán còn hiệu lực, cho phép hủy cả khoản đã đóng đủ")
    void rule_default_is_recompute_from_active() {
        assertEquals(StatusRecalculationRule.RECOMPUTE_FROM_ACTIVE, PaymentService.DEFAULT_RECALCULATION_RULE);
        long id = pay("507.500");
        assertEquals(CollectionStatus.PAID, balance().status());

        assertEquals(CollectionStatus.UNPAID, app.ctx.payments.cancel(id, "Ghi nhầm").balanceAfter().status());
    }

    @Test
    @DisplayName("T29: phương án BLOCK_WHEN_SETTLED chặn sửa / hủy khoản đã đóng đủ nhưng vẫn cho khoản chưa đủ")
    void rule_block_when_settled_blocks_paid_but_not_partial() {
        app.ctx.payments.useRecalculationRule(StatusRecalculationRule.BLOCK_WHEN_SETTLED);
        long partial = pay("200.000");
        app.ctx.payments.edit(partial, edit("250.000", "03/11/2026", PaymentMethod.CASH, "Sửa khi chưa đủ"));
        long rest = pay("257.500");
        assertEquals(CollectionStatus.PAID, balance().status());
        long revisions = app.countRows("payment_revisions");

        ValidationException cancel = assertThrows(ValidationException.class, () -> app.ctx.payments.cancel(rest, "Hủy"));
        assertTrue(cancel.fieldErrors().get("payment").contains("đã đóng đủ"));
        assertThrows(ValidationException.class, () -> app.ctx.payments.edit(partial, edit("100.000", "03/11/2026", PaymentMethod.CASH, "Sửa")));
        assertTrue(app.ctx.payments.get(rest).isActive());
        assertEquals(revisions, app.countRows("payment_revisions"));
    }
    // <<< [S2-T29][S2-T33] kết thúc

    // >>> [S2-T32][S2-T33] bắt đầu: test khóa dòng: hai người hủy cùng một thanh toán thì người đến sau chờ rồi thấy thanh toán đã hủy
    @Test
    @DisplayName("T32: hủy đồng thời: người đến sau chờ khóa, thấy thanh toán đã hủy, không hủy hai lần và không thêm dòng lịch sử")
    void concurrent_cancel_waits_for_lock_and_cannot_cancel_twice() throws Exception {
        long id = pay("100.000");
        long receivableId = app.ctx.receivables.find(a101, management.id()).orElseThrow().id();
        vn.bluemoon.dao.PaymentDao paymentDao = new vn.bluemoon.dao.PaymentDao();
        vn.bluemoon.dao.PaymentRevisionDao revisionDao = new vn.bluemoon.dao.PaymentRevisionDao();
        java.util.concurrent.CountDownLatch locked = new java.util.concurrent.CountDownLatch(1);
        java.util.concurrent.ExecutorService executor = java.util.concurrent.Executors.newSingleThreadExecutor();
        try {
            java.util.concurrent.Future<?> first = executor.submit(() -> app.db.inTransaction(c -> {
                paymentDao.lockReceivable(c, receivableId);
                revisionDao.lockPayment(c, id);
                locked.countDown();
                try {
                    Thread.sleep(600);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                revisionDao.markCancelled(c, id);
                revisionDao.insert(c, id, PaymentRevisionType.CANCEL, "Người thứ nhất hủy", d100(), LocalDate.of(2026, 11, 3),
                        PaymentMethod.CASH, null, null, null, "nguoi.thu.1", java.time.LocalDateTime.of(2026, 11, 3, 10, 0));
                return null;
            }));
            assertTrue(locked.await(5, java.util.concurrent.TimeUnit.SECONDS));

            ValidationException e = assertThrows(ValidationException.class, () -> app.ctx.payments.cancel(id, "Người thứ hai hủy"));
            first.get(10, java.util.concurrent.TimeUnit.SECONDS);

            assertTrue(e.fieldErrors().get("payment").contains("đã bị hủy"), e.getMessage());
            assertEquals(1, app.ctx.payments.revisionsOf(id).size(), "Chỉ có dòng lịch sử của người thứ nhất");
        } finally {
            executor.shutdownNow();
        }
    }

    private static java.math.BigDecimal d100() {
        return new java.math.BigDecimal("100000.00");
    }
    // <<< [S2-T32][S2-T33] kết thúc

    // >>> [S2-T33] bắt đầu: test quyền: chưa đăng nhập bị chặn ở tầng service; mọi vai trò hiện có đều có PAYMENT_RECORD nên chưa có nhánh bị từ chối
    @Test
    @DisplayName("Quyền: chưa đăng nhập không sửa, hủy, xem lịch sử sửa / hủy được (AuthenticationRequiredException)")
    void anonymous_cannot_edit_cancel_or_view_revisions() {
        long id = pay("100.000");
        app.ctx.auth.logout();

        assertThrows(AuthenticationRequiredException.class,
                () -> app.ctx.payments.edit(id, edit("120.000", "03/11/2026", PaymentMethod.CASH, "x")));
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.payments.cancel(id, "x"));
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.payments.revisionsOf(id));
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.payments.revisions(null, null));
        assertEquals(0, app.countRows("payment_revisions"));
    }

    @Test
    @DisplayName("Quyền: sửa / hủy dùng PAYMENT_RECORD có sẵn; cả Thủ quỹ và Quản trị đều có, nên hiện không có vai trò bị từ chối")
    void edit_and_cancel_use_existing_payment_record_permission() {
        for (vn.bluemoon.model.Role role : vn.bluemoon.model.Role.values()) {
            assertTrue(PermissionMatrix.allows(role, Permission.PAYMENT_RECORD), "Vai trò " + role + " phải có PAYMENT_RECORD");
        }
        assertTrue(PermissionMatrix.allows(vn.bluemoon.model.Role.TREASURER, Permission.PAYMENT_RECORD));
    }
    // <<< [S2-T33] kết thúc
}
