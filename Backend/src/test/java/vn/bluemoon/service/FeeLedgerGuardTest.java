package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.bluemoon.service.PaymentTestData.assertMoney;
import static vn.bluemoon.service.PaymentTestData.form;
import static vn.bluemoon.service.PaymentTestData.household;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vn.bluemoon.TestApp;
import vn.bluemoon.model.CollectionStatus;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeBalance;
import vn.bluemoon.model.FeeCalcBasis;
import vn.bluemoon.model.FeeType;
import vn.bluemoon.model.PaymentMethod;

/**
 * [S3-T40] Test BẢO VỆ cho nhóm khoản thu / thanh toán (US-16 đến US-26, US-29 đến US-33). Rà soát S3-T40 của Opus 5.5 KHÔNG tìm ra lỗi ở nhóm này; test này chỉ thêm
 * hàng rào cho các tính chất dễ bị phá khi sửa mã về sau: (1) năm đường tính nợ (tìm hộ, {@code PaymentService.totalOutstanding}, tổng quan của hộ, hộ chưa đóng,
 * thống kê) luôn nhất quán, kể cả SAU khi sao lưu rồi khôi phục vào cơ sở dữ liệu khác và sau chuỗi tạo / đổi giá / ngừng áp dụng / ghi / sửa / hủy thanh toán;
 * (2) làm tròn tiền đúng một lần ở cuối, biên 0,5 đồng và phần dư 1 đồng; (3) khoản tự nguyện không bao giờ là nợ, ở mọi đường tính và sau khôi phục.
 */
class FeeLedgerGuardTest {

    // >>> [S3-T40] bắt đầu: test bảo vệ sổ thu: năm đường tính nợ nhất quán (kể cả sau sao lưu và khôi phục), làm tròn tiền, khoản tự nguyện không bao giờ là nợ
    @TempDir
    Path dir;

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    /** Năm đường tính nợ phải cho cùng một con số: từng hộ (tìm hộ, totalOutstanding, tổng quan) và tổng (hộ chưa đóng, thống kê). */
    private static Map<String, BigDecimal> assertDebtPathsAgree(TestApp app, String when) {
        Map<String, BigDecimal> perHousehold = new LinkedHashMap<>();
        BigDecimal viaSearch = ZERO;
        for (HouseholdSearchRow row : app.ctx.householdSearch.listAll()) {
            long id = row.household().id();
            BigDecimal outstanding = app.ctx.payments.totalOutstanding(id);
            assertEquals(0, outstanding.compareTo(row.totalOutstanding()), when + ": tìm hộ khác totalOutstanding ở " + row.apartmentNumber());
            assertEquals(0, outstanding.compareTo(app.ctx.householdFees.overview(id).totalRemaining()), when + ": tổng quan khác totalOutstanding ở " + row.apartmentNumber());
            assertTrue(outstanding.signum() >= 0, when + ": nợ không bao giờ âm ở " + row.apartmentNumber());
            perHousehold.put(row.apartmentNumber(), outstanding);
            viaSearch = viaSearch.add(outstanding);
        }
        BigDecimal viaUnpaid = ZERO;
        for (Fee fee : app.ctx.fees.list(FeeType.MANDATORY, null)) {
            UnpaidHouseholdList list = app.ctx.unpaidHouseholds.list(fee.id());
            assertEquals(0, list.rows().stream().map(r -> r.balance().remaining()).reduce(ZERO, BigDecimal::add).compareTo(list.totalRemaining()),
                    when + ": tổng danh sách chưa đóng khác tổng từng dòng, khoản " + fee.name());
            viaUnpaid = viaUnpaid.add(list.totalRemaining());
        }
        assertEquals(0, viaSearch.compareTo(viaUnpaid), when + ": tổng nợ tìm hộ " + viaSearch + " khác tổng hộ chưa đóng " + viaUnpaid);
        assertEquals(0, viaSearch.compareTo(app.ctx.feeStatistics.total().totalRemaining()), when + ": tổng nợ tìm hộ khác thống kê");
        // khoản tự nguyện không bao giờ có "còn lại"
        for (FeeCollectionStat stat : app.ctx.feeStatistics.byFee()) {
            if (stat.voluntary()) {
                assertMoney("0", stat.figures().totalRemaining());
                assertMoney("0", stat.figures().totalDue());
            }
        }
        return perHousehold;
    }

    /** Sao lưu {@code source} rồi khôi phục vào một ứng dụng mới (cơ sở dữ liệu trống); trả về ứng dụng mới đã đăng nhập lại bằng quản trị. */
    private TestApp backupAndRestoreIntoFreshApp(TestApp source, String folder) {
        source.loginAdmin();
        BackupResult backup = source.ctx.backups.backup(dir.resolve(folder));
        TestApp fresh = TestApp.create();  // chỉ có quản trị khởi tạo; khôi phục thay TOÀN BỘ dữ liệu bằng tệp
        fresh.loginAdmin();
        fresh.ctx.backups.restore(backup.file(), true);
        fresh.loginAdmin();
        return fresh;
    }

    @Test
    @DisplayName("Năm đường tính nợ nhất quán sau chuỗi tạo, sinh, ghi, sửa, hủy, đổi giá, ngừng áp dụng và vẫn khớp từng con số sau sao lưu rồi khôi phục")
    void debt_paths_agree_through_a_chain_of_operations_and_after_restore() {
        TestApp app = PaymentTestData.demoWithManagementReceivables();
        app.loginAdmin();
        assertDebtPathsAgree(app, "ban đầu");

        Fee cleaning = app.ctx.fees.create(new FeeForm("Phí vệ sinh", FeeType.MANDATORY, "11/2026", FeeCalcBasis.FIXED, "100.000", "30/11/2026"));
        app.ctx.receivables.generate(cleaning.id());
        assertDebtPathsAgree(app, "sau khi sinh phí vệ sinh");

        long a101 = household(app, "A-101");
        long b201 = household(app, "B-201");
        long first = app.ctx.payments.record(form(a101, cleaning.id(), "60.000")).payment().id();
        app.ctx.payments.record(form(b201, cleaning.id(), "100.000"));
        assertDebtPathsAgree(app, "sau khi ghi thanh toán");
        app.ctx.payments.edit(first, new PaymentEditForm("90.000", "03/11/2026", PaymentMethod.BANK_TRANSFER, "Nhập nhầm số tiền"));
        assertDebtPathsAgree(app, "sau khi sửa thanh toán");
        long cancelled = app.ctx.payments.record(form(a101, PaymentTestData.management(app).id(), "50.000")).payment().id();
        app.ctx.payments.cancel(cancelled, "Nhập nhầm hộ");
        assertDebtPathsAgree(app, "sau khi hủy thanh toán");

        app.ctx.fees.update(cleaning.id(), new FeeUpdateForm("120.000", "30/11/2026"));
        long newHousehold = app.ctx.households.create(new HouseholdForm("D-401", "Võ Thị Mới", "50", "0900000004")).id();
        app.ctx.receivables.generate(cleaning.id());
        assertMoney("120000", app.ctx.receivables.find(newHousehold, cleaning.id()).orElseThrow().amountDue());
        assertMoney("100000", app.ctx.receivables.find(a101, cleaning.id()).orElseThrow().amountDue());
        assertDebtPathsAgree(app, "sau khi đổi đơn giá và sinh cho hộ mới");

        app.ctx.fees.deactivate(cleaning.id());
        Map<String, BigDecimal> before = assertDebtPathsAgree(app, "sau khi ngừng áp dụng");
        BigDecimal collectedBefore = app.ctx.feeStatistics.total().totalCollected();

        TestApp restored = backupAndRestoreIntoFreshApp(app, "chuoi");
        Map<String, BigDecimal> after = assertDebtPathsAgree(restored, "sau khôi phục");
        assertEquals(before.size(), after.size());
        before.forEach((apartment, debt) -> assertEquals(0, debt.compareTo(after.get(apartment)), "Nợ của " + apartment + " đổi sau khôi phục"));
        assertEquals(0, collectedBefore.compareTo(restored.ctx.feeStatistics.total().totalCollected()), "Tổng đã thu đổi sau khôi phục");
        // sau khôi phục vẫn ghi tiếp được và các đường vẫn khớp (bộ đếm tự tăng không đụng id cũ)
        long restoredA101 = household(restored, "A-101");
        restored.ctx.payments.record(form(restoredA101, PaymentTestData.management(restored).id(), "10.000"));
        assertDebtPathsAgree(restored, "ghi thêm sau khôi phục");
    }

    @Test
    @DisplayName("Làm tròn tiền: làm tròn một lần ở cuối, đúng 0,5 đồng thì lên; đóng thiếu 1 đồng vẫn còn nợ 1 đồng, đóng đủ thì hết nợ; kết quả giữ nguyên sau khôi phục")
    void rounding_boundary_and_one_dong_remainder() {
        TestApp app = PaymentTestData.demo();
        app.loginAdmin();
        long household = app.ctx.households.create(new HouseholdForm("R-501", "Phạm Làm Tròn", "10.5", "0900000005")).id();
        // 10,5 m2 x 3.333 đ = 34.996,5 đ: đúng nửa đồng => lên 34.997
        Fee fee = app.ctx.fees.create(new FeeForm("Phí làm tròn", FeeType.MANDATORY, "11/2026", FeeCalcBasis.PER_M2, "3.333", "30/11/2026"));
        app.ctx.receivables.generate(fee.id());
        assertMoney("34997", app.ctx.receivables.find(household, fee.id()).orElseThrow().amountDue());

        FeeBalance short1 = app.ctx.payments.record(form(household, fee.id(), "34.996")).balanceAfter();
        assertMoney("1", short1.remaining());
        assertEquals(CollectionStatus.PARTIAL, short1.status());
        assertMoney("1", app.ctx.payments.totalOutstanding(household));
        assertDebtPathsAgree(app, "còn nợ 1 đồng");

        FeeBalance full = app.ctx.payments.record(form(household, fee.id(), "1")).balanceAfter();
        assertMoney("0", full.remaining());
        assertEquals(CollectionStatus.PAID, full.status());
        assertMoney("0", app.ctx.payments.totalOutstanding(household));

        TestApp restored = backupAndRestoreIntoFreshApp(app, "lam-tron");
        long restoredId = household(restored, "R-501");
        assertMoney("34997", restored.ctx.receivables.find(restoredId, PaymentTestData.fee(restored, "Phí làm tròn", "11/2026").id()).orElseThrow().amountDue());
        assertMoney("0", restored.ctx.payments.totalOutstanding(restoredId));
        assertDebtPathsAgree(restored, "làm tròn sau khôi phục");
    }

    @Test
    @DisplayName("Khoản tự nguyện không bao giờ là nợ: đóng góp, sửa, hủy đóng góp, ngừng áp dụng và khôi phục đều không tạo nợ ở bất kỳ đường tính nào")
    void voluntary_contribution_is_never_debt() {
        TestApp app = PaymentTestData.demo();
        app.loginAdmin();
        Fee charity = PaymentTestData.charity(app);
        long a102 = household(app, "A-102");
        BigDecimal totalBefore = app.ctx.payments.totalOutstanding(a102);

        long contribution = app.ctx.payments.record(form(a102, charity.id(), "30.000")).payment().id();
        assertEquals(0, totalBefore.compareTo(app.ctx.payments.totalOutstanding(a102)), "Đóng góp không đổi nợ");
        app.ctx.payments.edit(contribution, new PaymentEditForm("45.000", "03/11/2026", PaymentMethod.CASH, "Đóng thêm"));
        assertDebtPathsAgree(app, "sau khi sửa đóng góp");
        app.ctx.payments.cancel(contribution, "Nhập nhầm hộ");
        assertEquals(0, totalBefore.compareTo(app.ctx.payments.totalOutstanding(a102)), "Hủy đóng góp không tạo nợ");
        assertDebtPathsAgree(app, "sau khi hủy đóng góp");
        assertTrue(app.ctx.unpaidHouseholds.list(charity.id()).isEmpty(), "Khoản tự nguyện không có danh sách hộ chưa đóng");

        app.ctx.fees.deactivate(charity.id());
        assertDebtPathsAgree(app, "sau khi ngừng đợt đóng góp");
        TestApp restored = backupAndRestoreIntoFreshApp(app, "tu-nguyen");
        assertDebtPathsAgree(restored, "đóng góp sau khôi phục");
        assertEquals(0, totalBefore.compareTo(restored.ctx.payments.totalOutstanding(household(restored, "A-102"))));
    }
    // <<< [S3-T40] kết thúc
}
