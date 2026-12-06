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
import static vn.bluemoon.service.PaymentTestData.management;
import static vn.bluemoon.service.PaymentTestData.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.model.CollectionStatus;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeBalance;
import vn.bluemoon.model.PaymentMethod;

/**
 * [S3-T11] Test AC-US31-01..03: danh sách hộ chưa đóng của một khoản thu bắt buộc và kỳ (logic ở [S3-T09], màn hình ở [S3-T10]).
 * Chạy ở tầng service trên bộ dữ liệu trình diễn (xem {@link PaymentTestData}); giao diện Swing không được test tự động.
 */
class UnpaidHouseholdTest {

    // >>> [S3-T11] bắt đầu: test AC-US31-01..03 (hộ chưa đóng, hộ đã đóng đủ, khoản tự nguyện) trên bộ dữ liệu trình diễn, thủ quỹ đã đăng nhập
    private static List<String> apartments(UnpaidHouseholdList list) {
        return list.rows().stream().map(UnpaidHouseholdRow::apartmentNumber).collect(Collectors.toList());
    }

    private static UnpaidHouseholdRow rowOf(UnpaidHouseholdList list, String apartment) {
        List<UnpaidHouseholdRow> found = list.rows().stream().filter(r -> r.apartmentNumber().equals(apartment)).toList();
        assertEquals(1, found.size(), "Mong đợi đúng một dòng cho " + apartment + " nhưng là " + found.size());
        return found.get(0);
    }

    /** Tạo khoản thu bắt buộc mới bằng quản trị, sinh khoản phải thu cho mọi hộ rồi đăng nhập lại bằng thủ quỹ. */
    private static Fee createAndGenerate(TestApp app, String name, String period) {
        app.loginAdmin();
        Fee fee = app.ctx.fees.create(FeeTestData.mandatory(name, period));
        app.ctx.receivables.generate(fee.id());
        app.ctx.auth.login(PaymentTestData.TREASURER, PaymentTestData.TREASURER_PASSWORD);
        return fee;
    }

    @Test
    @DisplayName("AC-US31-01: mọi hộ còn số tiền lớn hơn 0 của khoản thu và kỳ được liệt kê cùng số tiền đó, theo thứ tự số căn hộ")
    void ac_us31_01_lists_every_household_with_remaining_amount() {
        TestApp app = PaymentTestData.demo();
        UnpaidHouseholdList list = app.ctx.unpaidHouseholds.list(service(app).id());

        assertEquals(List.of("A-102", "B-201", "B-202", "C-301"), apartments(list));  // A-101 đã đóng đủ nên không có
        assertEquals(service(app).id(), list.fee().id());
        assertNull(list.emptyMessage());
        assertFalse(list.isEmpty());

        UnpaidHouseholdRow partial = rowOf(list, "A-102");  // phải đóng 325.000, đã nộp 100.000
        assertMoney("325000", partial.amountDue());
        assertMoney("100000", partial.paid());
        assertMoney("225000", partial.remaining());
        assertEquals(CollectionStatus.PARTIAL, partial.status());
        assertEquals("225.000 đ", Money.format(partial.remaining()));
        assertFalse(partial.ownerName().isBlank());

        UnpaidHouseholdRow twoPayments = rowOf(list, "B-201");  // 450.000, đã nộp 200.000 + 100.000
        assertMoney("150000", twoPayments.remaining());
        assertEquals(CollectionStatus.PARTIAL, twoPayments.status());

        UnpaidHouseholdRow unpaid = rowOf(list, "B-202");  // 293.750, chưa nộp
        assertMoney("293750", unpaid.remaining());
        assertMoney("0", unpaid.paid());
        assertEquals(CollectionStatus.UNPAID, unpaid.status());
        assertMoney("550000", rowOf(list, "C-301").remaining());

        assertMoney("1218750", list.totalRemaining());
        for (UnpaidHouseholdRow row : list.rows()) {
            assertTrue(row.remaining().signum() > 0, "Mọi hộ trong danh sách phải còn số tiền lớn hơn 0");
        }
    }

    @Test
    @DisplayName("AC-US31-01: số liệu trùng nguồn nợ dùng chung của PaymentService (outstandingDues) và tổng nợ của từng hộ")
    void ac_us31_01_matches_payment_service_outstanding_dues() {
        TestApp app = PaymentTestData.demoWithManagementReceivables();
        long serviceId = service(app).id();
        List<FeeBalance> dues = app.ctx.payments.outstandingDues(serviceId);
        UnpaidHouseholdList list = app.ctx.unpaidHouseholds.list(serviceId);

        assertEquals(dues.size(), list.rows().size());
        BigDecimal expected = dues.stream().map(FeeBalance::remaining).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertMoney(expected.toPlainString(), list.totalRemaining());
        for (FeeBalance due : dues) {
            assertMoney(due.remaining().toPlainString(), rowOf(list, due.apartmentNumber()).remaining());
        }
        // Phí quản lý 11/2026 (đã sinh cho 5 hộ, chưa ai đóng): cả 5 hộ chưa đóng, đúng số phải đóng; cộng cả hai khoản bằng tổng nợ của từng hộ
        UnpaidHouseholdList management = app.ctx.unpaidHouseholds.list(management(app).id());
        assertEquals(List.of("A-101", "A-102", "B-201", "B-202", "C-301"), apartments(management));
        assertMoney("507500", rowOf(management, "A-101").remaining());
        assertMoney("2773750", management.totalRemaining());
        for (String apartment : List.of("A-101", "A-102", "B-201", "B-202", "C-301")) {
            BigDecimal both = list.rows().stream().filter(r -> r.apartmentNumber().equals(apartment)).map(UnpaidHouseholdRow::remaining)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .add(rowOf(management, apartment).remaining());
            assertMoney(both.toPlainString(), app.ctx.payments.totalOutstanding(household(app, apartment)));
        }
    }

    @Test
    @DisplayName("AC-US31-01: danh sách theo đúng khoản thu và kỳ được chọn, kỳ khác không lẫn vào")
    void ac_us31_01_filters_by_fee_and_period() {
        TestApp app = PaymentTestData.demo();
        Fee december = createAndGenerate(app, "Phí dịch vụ", "12/2026");  // khoản thu CÙNG TÊN, kỳ khác
        app.ctx.payments.record(form(household(app, "A-101"), december.id(), "507500"));  // A-101 đóng đủ kỳ 12/2026 (72,5 m² x 7.000 đ)

        UnpaidHouseholdList decemberList = app.ctx.unpaidHouseholds.list(december.id());
        assertEquals(List.of("A-102", "B-201", "B-202", "C-301"), apartments(decemberList));
        assertMoney("455000", rowOf(decemberList, "A-102").amountDue());
        assertMoney("0", rowOf(decemberList, "A-102").paid());  // thanh toán kỳ 11/2026 của A-102 không tính vào kỳ 12/2026
        assertMoney("2266250", decemberList.totalRemaining());  // 455.000 + 630.000 + 411.250 + 770.000

        UnpaidHouseholdList novemberList = app.ctx.unpaidHouseholds.list(service(app).id());
        assertMoney("225000", rowOf(novemberList, "A-102").remaining());  // kỳ 11/2026 không đổi
        assertMoney("1218750", novemberList.totalRemaining());
    }

    @Test
    @DisplayName("AC-US31-02: hộ đã đóng đủ không có trong danh sách; đóng đủ nốt thì rời khỏi danh sách; mọi hộ đã đóng đủ thì có thông báo")
    void ac_us31_02_fully_paid_household_is_not_listed() {
        TestApp app = PaymentTestData.demo();
        long serviceId = service(app).id();
        assertFalse(apartments(app.ctx.unpaidHouseholds.list(serviceId)).contains("A-101"));  // đã đóng đủ 362.500

        app.ctx.payments.record(form(household(app, "A-102"), serviceId, "225000"));  // đóng nốt phần còn lại
        UnpaidHouseholdList afterOne = app.ctx.unpaidHouseholds.list(serviceId);
        assertEquals(List.of("B-201", "B-202", "C-301"), apartments(afterOne));
        assertMoney("993750", afterOne.totalRemaining());

        app.ctx.payments.record(form(household(app, "B-201"), serviceId, "150000"));
        app.ctx.payments.record(form(household(app, "B-202"), serviceId, "293750"));
        app.ctx.payments.record(form(household(app, "C-301"), serviceId, "550000"));
        UnpaidHouseholdList none = app.ctx.unpaidHouseholds.list(serviceId);
        assertTrue(none.isEmpty());
        assertMoney("0", none.totalRemaining());
        assertEquals(UnpaidHouseholdService.allPaidMessage(service(app)), none.emptyMessage());
        assertTrue(none.emptyMessage().contains("đã đóng đủ"), none.emptyMessage());
    }

    @Test
    @DisplayName("AC-US31-02: thanh toán đã hủy không tính là đã đóng; thanh toán đã sửa tính theo số tiền hiện hành")
    void ac_us31_02_cancelled_does_not_count_and_edited_uses_current_amount() {
        TestApp app = PaymentTestData.demo();
        long serviceId = service(app).id();
        long a101 = household(app, "A-101");
        long b201 = household(app, "B-201");

        // hủy thanh toán đủ của A-101: hộ phải xuất hiện lại với toàn bộ số tiền
        app.ctx.payments.cancel(app.ctx.payments.history(a101, serviceId).get(0).id(), "Ghi nhầm hộ");
        UnpaidHouseholdList afterCancel = app.ctx.unpaidHouseholds.list(serviceId);
        assertEquals(List.of("A-101", "A-102", "B-201", "B-202", "C-301"), apartments(afterCancel));
        assertMoney("362500", rowOf(afterCancel, "A-101").remaining());
        assertEquals(CollectionStatus.UNPAID, rowOf(afterCancel, "A-101").status());

        // sửa thanh toán mới nhất của B-201 từ 100.000 lên 120.000: còn lại 450.000 - 320.000 = 130.000
        long latest = app.ctx.payments.history(b201, serviceId).get(0).id();
        app.ctx.payments.edit(latest, new PaymentEditForm("120000", "02/11/2026", PaymentMethod.CASH, "Sửa số tiền theo biên lai"));
        UnpaidHouseholdList afterEdit = app.ctx.unpaidHouseholds.list(serviceId);
        assertMoney("130000", rowOf(afterEdit, "B-201").remaining());
        assertMoney("320000", rowOf(afterEdit, "B-201").paid());
    }

    @Test
    @DisplayName("AC-US31-03: khoản thu tự nguyện không có hộ nào được liệt kê, kể cả hộ chưa đóng góp; có thông báo")
    void ac_us31_03_voluntary_fee_lists_no_household() {
        TestApp app = PaymentTestData.demo();  // Quỹ từ thiện: A-101 và B-202 đã đóng góp, ba hộ còn lại chưa
        UnpaidHouseholdList list = app.ctx.unpaidHouseholds.list(charity(app).id());

        assertTrue(list.isEmpty());
        assertTrue(list.rows().isEmpty());
        assertMoney("0", list.totalRemaining());
        assertEquals(UnpaidHouseholdService.voluntaryMessage(charity(app)), list.emptyMessage());
        assertTrue(list.emptyMessage().contains("tự nguyện"), list.emptyMessage());
        assertEquals(charity(app).id(), list.fee().id());
    }

    @Test
    @DisplayName("Khoản thu bắt buộc chưa sinh khoản phải thu: danh sách rỗng kèm thông báo nêu việc cần làm, không báo lỗi")
    void mandatory_fee_without_receivables_has_message() {
        TestApp app = PaymentTestData.demo();  // Phí quản lý 11/2026 chưa sinh khoản phải thu
        UnpaidHouseholdList list = app.ctx.unpaidHouseholds.list(management(app).id());

        assertTrue(list.isEmpty());
        assertMoney("0", list.totalRemaining());
        assertEquals(UnpaidHouseholdService.noReceivableMessage(management(app)), list.emptyMessage());
        assertTrue(list.emptyMessage().contains("sinh khoản phải thu"), list.emptyMessage());
    }

    @Test
    @DisplayName("Quyền và lỗi: chưa đăng nhập bị từ chối; khoản thu không tồn tại báo không tìm thấy; Quản trị cũng xem được")
    void access_requires_login_and_existing_fee() {
        TestApp anonymous = TestApp.create();
        assertThrows(AuthenticationRequiredException.class, () -> anonymous.ctx.unpaidHouseholds.list(1));

        TestApp app = PaymentTestData.demo();
        NotFoundException missing = assertThrows(NotFoundException.class, () -> app.ctx.unpaidHouseholds.list(999_999));
        assertEquals("Không tìm thấy khoản thu.", missing.getMessage());

        app.loginAdmin();
        assertEquals(4, app.ctx.unpaidHouseholds.list(service(app).id()).rows().size());
    }
    // <<< [S3-T11] kết thúc
}
