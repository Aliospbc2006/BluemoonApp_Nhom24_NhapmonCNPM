package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.bluemoon.service.PaymentTestData.charity;
import static vn.bluemoon.service.PaymentTestData.form;
import static vn.bluemoon.service.PaymentTestData.household;
import static vn.bluemoon.service.PaymentTestData.service;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.Payment;
import vn.bluemoon.model.PaymentMethod;
import vn.bluemoon.model.Receivable;

/**
 * [S3-T14] Đối chiếu thống kê thu phí ({@link FeeStatisticsService}) với danh sách thanh toán trên dữ liệu trình diễn: với TỪNG khoản thu và TỪNG tháng, số đã thu,
 * số còn lại và số khoản theo trạng thái của thống kê phải bằng số tính tay từ danh sách thanh toán ({@code PaymentService.history}, chỉ cộng bản ghi còn hiệu lực)
 * và danh sách khoản phải thu ({@code ReceivableService.listByFee}). Đường tính tay KHÔNG dùng truy vấn số dư của thống kê nên hai bên độc lập.
 * Kết quả từng dòng được ghi vào {@code Backend/target/doi_chieu_thong_ke_s3.txt} để người viết biên bản lấy số thật (xem docs/Ket_Qua_Kiem_Thu_S3.md).
 */
class FeeStatisticsReconciliationTest {

    // >>> [S3-T14] bắt đầu: đối chiếu từng khoản thu và từng tháng của thống kê với tổng tính tay từ danh sách thanh toán, trên dữ liệu trình diễn gốc và trên dữ liệu đã có thêm thao tác
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);

    /** Một lần đối chiếu: ghi từng dòng vào {@code report} và khẳng định bằng nhau; trả về số dòng đã so. */
    private static int reconcile(String scenario, TestApp app, List<String> report) {
        List<Payment> payments = app.ctx.payments.history(null, null);
        List<Payment> active = payments.stream().filter(Payment::isActive).toList();
        Map<Long, BigDecimal> activeByReceivable = new HashMap<>();
        for (Payment p : active) {
            if (p.receivableId() != null) {
                activeByReceivable.merge(p.receivableId(), p.amount(), BigDecimal::add);
            }
        }
        report.add("== " + scenario + " ==");
        report.add("Danh sách thanh toán: " + payments.size() + " bản ghi, " + active.size() + " còn hiệu lực, " + (payments.size() - active.size()) + " đã hủy");

        int compared = 0;
        // (1) từng khoản thu (đã gắn với một kỳ)
        report.add("-- Theo khoản thu và kỳ: khoản thu | kỳ | phải thu (thống kê) | đã thu (thống kê) | đã thu (tính tay) | còn lại (thống kê) | còn lại (tính tay) | đúng");
        for (Fee fee : app.ctx.fees.list(null, null)) {
            FeeCollectionStat stat = app.ctx.feeStatistics.forFee(fee.id());
            BigDecimal manualCollected = active.stream().filter(p -> p.feeId() == fee.id()).map(Payment::amount).reduce(ZERO, BigDecimal::add);
            BigDecimal manualDue = ZERO;
            BigDecimal manualRemaining = ZERO;
            int paid = 0;
            int partial = 0;
            int unpaid = 0;
            for (Receivable r : app.ctx.receivables.listByFee(fee.id())) {
                BigDecimal got = activeByReceivable.getOrDefault(r.id(), ZERO);
                BigDecimal left = r.amountDue().subtract(got).max(ZERO);
                manualDue = manualDue.add(r.amountDue());
                manualRemaining = manualRemaining.add(left);
                if (left.signum() == 0) {
                    paid++;
                } else if (got.signum() > 0) {
                    partial++;
                } else {
                    unpaid++;
                }
            }
            CollectionFigures f = stat.figures();
            String label = fee.name() + " | " + fee.period() + " | " + Money.format(f.totalDue()) + " | " + Money.format(f.totalCollected()) + " | "
                    + Money.format(manualCollected) + " | " + Money.format(f.totalRemaining()) + " | " + Money.format(manualRemaining);
            boolean same = f.totalCollected().compareTo(manualCollected) == 0 && f.totalDue().compareTo(manualDue) == 0
                    && f.totalRemaining().compareTo(manualRemaining) == 0 && f.paidCount() == paid && f.partialCount() == partial
                    && f.unpaidCount() == unpaid;
            report.add(label + " | " + (same ? "khớp" : "LỆCH"));
            assertEquals(0, f.totalCollected().compareTo(manualCollected), "Đã thu " + fee.name() + " " + fee.period());
            assertEquals(0, f.totalDue().compareTo(manualDue), "Phải thu " + fee.name() + " " + fee.period());
            assertEquals(0, f.totalRemaining().compareTo(manualRemaining), "Còn lại " + fee.name() + " " + fee.period());
            assertEquals(paid, f.paidCount(), "Số khoản đã đóng " + fee.name() + " " + fee.period());
            assertEquals(partial, f.partialCount(), "Số khoản đóng một phần " + fee.name() + " " + fee.period());
            assertEquals(unpaid, f.unpaidCount(), "Số khoản chưa đóng " + fee.name() + " " + fee.period());
            compared++;
        }

        // (2) từng tháng: cộng thanh toán theo kỳ GHI TRÊN CHÍNH THANH TOÁN (không đi qua khoản thu), rồi so với dòng tháng của thống kê
        report.add("-- Theo tháng: tháng | số khoản thu | đã thu (thống kê) | đã thu (tính tay từ kỳ của thanh toán) | đúng");
        for (MonthCollectionStat month : app.ctx.feeStatistics.byMonth()) {
            BigDecimal manual = active.stream().filter(p -> sameMonth(FeeStatisticsService.monthOf(p.period()), month.month()))
                    .map(Payment::amount).reduce(ZERO, BigDecimal::add);
            boolean same = month.figures().totalCollected().compareTo(manual) == 0;
            report.add(month.label() + " | " + month.feeCount() + " | " + Money.format(month.figures().totalCollected()) + " | " + Money.format(manual)
                    + " | " + (same ? "khớp" : "LỆCH"));
            assertEquals(0, month.figures().totalCollected().compareTo(manual), "Đã thu tháng " + month.label());
            compared++;
        }

        // (3) tổng cộng = tổng mọi thanh toán còn hiệu lực
        BigDecimal manualTotal = active.stream().map(Payment::amount).reduce(ZERO, BigDecimal::add);
        CollectionFigures total = app.ctx.feeStatistics.total();
        report.add("-- Tổng cộng: đã thu (thống kê) " + Money.format(total.totalCollected()) + " | tổng thanh toán còn hiệu lực (tính tay) "
                + Money.format(manualTotal) + " | " + (total.totalCollected().compareTo(manualTotal) == 0 ? "khớp" : "LỆCH"));
        assertEquals(0, total.totalCollected().compareTo(manualTotal), "Tổng đã thu");
        compared++;
        return compared;
    }

    private static boolean sameMonth(YearMonth a, YearMonth b) {
        return a == null ? b == null : a.equals(b);
    }

    @Test
    @DisplayName("Đối chiếu trên dữ liệu trình diễn gốc: từng khoản thu và từng tháng khớp tổng tính tay từ danh sách thanh toán (AC-US32-02)")
    void statistics_match_payment_list_on_demo_data() throws IOException {
        TestApp app = PaymentTestData.demo();
        List<String> report = new ArrayList<>();
        int compared = reconcile("Dữ liệu trình diễn gốc (90_ + 91_), thủ quỹ đăng nhập", app, report);

        // số tổng đã biết của bộ dữ liệu trình diễn: 6 thanh toán, 1.012.500 đ (762.500 phí dịch vụ + 250.000 quỹ từ thiện)
        assertEquals(6, app.ctx.payments.history(null, null).size());
        assertEquals(0, new BigDecimal("1012500").compareTo(app.ctx.feeStatistics.total().totalCollected()));
        assertTrue(compared >= 5 + 3 + 1, "Phải so từng khoản thu, từng tháng và tổng");
        writeReport("demo", report);
    }

    @Test
    @DisplayName("Đối chiếu sau khi có thêm khoản thu kỳ mới, thanh toán, sửa và hủy: thống kê vẫn khớp tổng tính tay (AC-US32-02)")
    void statistics_match_payment_list_after_new_period_edit_and_cancel() throws IOException {
        TestApp app = PaymentTestData.demoWithManagementReceivables();
        app.loginAdmin();
        Fee december = app.ctx.fees.create(FeeTestData.mandatory("Phí dịch vụ", "12/2026"));
        app.ctx.receivables.generate(december.id());
        app.ctx.auth.login(PaymentTestData.TREASURER, PaymentTestData.TREASURER_PASSWORD);

        long serviceId = service(app).id();
        long managementId = PaymentTestData.management(app).id();
        app.ctx.payments.record(form(household(app, "A-101"), december.id(), "507500"));  // đóng đủ kỳ 12/2026
        app.ctx.payments.record(form(household(app, "B-201"), december.id(), "200000"));  // đóng một phần kỳ 12/2026
        app.ctx.payments.record(form(household(app, "A-101"), managementId, "300000"));  // đóng một phần phí quản lý 11/2026
        app.ctx.payments.record(form(household(app, "C-301"), serviceId, "550000"));  // đóng đủ phí dịch vụ 11/2026
        app.ctx.payments.record(form(household(app, "A-102"), charity(app).id(), "75000"));  // thêm đóng góp tự nguyện

        // sửa thanh toán mới nhất của B-201 (phí dịch vụ 11/2026) 100.000 -> 120.000
        long edited = app.ctx.payments.history(household(app, "B-201"), serviceId).get(0).id();
        app.ctx.payments.edit(edited, new PaymentEditForm("120000", "02/11/2026", PaymentMethod.CASH, "Sửa số tiền theo biên lai"));
        // hủy thanh toán đủ của A-101 (phí dịch vụ 11/2026) và một đóng góp tự nguyện
        app.ctx.payments.cancel(app.ctx.payments.history(household(app, "A-101"), serviceId).get(0).id(), "Ghi nhầm hộ");
        app.ctx.payments.cancel(app.ctx.payments.history(household(app, "B-202"), charity(app).id()).get(0).id(), "Đóng góp ghi nhầm");

        List<String> report = new ArrayList<>();
        reconcile("Dữ liệu trình diễn đã thêm 12/2026, 5 thanh toán mới, 1 lần sửa, 2 lần hủy", app, report);
        List<Payment> all = app.ctx.payments.history(null, null);
        assertEquals(11, all.size());
        assertEquals(2, all.stream().filter(p -> !p.isActive()).count());
        writeReport("them", report);
    }

    /** Ghi biên bản đối chiếu ra thư mục target (không phải mã nguồn, không đưa vào git). */
    private static void writeReport(String name, List<String> lines) throws IOException {
        Path dir = Path.of("target");
        Files.createDirectories(dir);
        Files.write(dir.resolve("doi_chieu_thong_ke_s3_" + name + ".txt"), lines, StandardCharsets.UTF_8);
    }
    // <<< [S3-T14] kết thúc
}
