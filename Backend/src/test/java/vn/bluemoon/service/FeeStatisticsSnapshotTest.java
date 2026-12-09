package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.bluemoon.service.PaymentTestData.form;
import static vn.bluemoon.service.PaymentTestData.household;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;

/**
 * [S3-T41] Test sửa O-7 (logic ở [S3-T12], sửa tại chỗ kèm chú thích "Rà soát S3-T41"): bảng theo khoản thu, bảng theo tháng và dòng tổng của màn hình Thống kê tính từ MỘT lần
 * chụp số liệu ({@code byFee} rồi {@code monthsOf} / {@code totalOf}) nên không bao giờ lệch nhau, kể cả khi có thanh toán được ghi ở giữa.
 */
class FeeStatisticsSnapshotTest {

    // >>> [S3-T41] bắt đầu: test O-7: bảng và dòng tổng của màn hình Thống kê lấy từ cùng một lần chụp
    @Test
    @DisplayName("monthsOf / totalOf của MỘT danh sách byFee cho đúng số liệu byMonth() / total() lúc dữ liệu đứng yên; tổng các tháng bằng tổng chung")
    void snapshot_functions_equal_service_functions_on_quiet_data() {
        TestApp app = PaymentTestData.demoWithManagementReceivables();
        List<FeeCollectionStat> byFee = app.ctx.feeStatistics.byFee();
        assertEquals(app.ctx.feeStatistics.byMonth(), FeeStatisticsService.monthsOf(byFee));
        assertEquals(app.ctx.feeStatistics.total(), FeeStatisticsService.totalOf(byFee));
        CollectionFigures sumOfMonths = FeeStatisticsService.monthsOf(byFee).stream().map(MonthCollectionStat::figures)
                .reduce(CollectionFigures.ZERO, CollectionFigures::plus);
        assertEquals(FeeStatisticsService.totalOf(byFee), sumOfMonths);
        assertEquals(CollectionFigures.ZERO, FeeStatisticsService.totalOf(List.of()));
        assertEquals(List.of(), FeeStatisticsService.monthsOf(List.of()));
    }

    @Test
    @DisplayName("Thanh toán ghi SAU khi chụp: bảng theo tháng và dòng tổng tính từ danh sách đã chụp vẫn khớp nhau, trong khi gọi lại total() sẽ đã khác (đây là chỗ lệch cũ)")
    void table_and_total_stay_consistent_when_a_payment_lands_between_calls() {
        TestApp app = PaymentTestData.demoWithManagementReceivables();
        List<FeeCollectionStat> snapshot = app.ctx.feeStatistics.byFee();
        BigDecimal collectedAtSnapshot = FeeStatisticsService.totalOf(snapshot).totalCollected();

        app.ctx.payments.record(form(household(app, "B-202"), PaymentTestData.management(app).id(), "50.000"));  // ghi giữa các lần gọi

        BigDecimal monthsTotal = FeeStatisticsService.monthsOf(snapshot).stream().map(m -> m.figures().totalCollected()).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(0, collectedAtSnapshot.compareTo(FeeStatisticsService.totalOf(snapshot).totalCollected()));
        assertEquals(0, collectedAtSnapshot.compareTo(monthsTotal), "Bảng theo tháng và dòng tổng cùng một lần chụp");
        assertNotEquals(0, collectedAtSnapshot.compareTo(app.ctx.feeStatistics.total().totalCollected()), "Lần gọi total() mới thấy khoản vừa ghi");
        assertTrue(app.ctx.feeStatistics.total().totalCollected().compareTo(collectedAtSnapshot) > 0);
    }
    // <<< [S3-T41] kết thúc
}
