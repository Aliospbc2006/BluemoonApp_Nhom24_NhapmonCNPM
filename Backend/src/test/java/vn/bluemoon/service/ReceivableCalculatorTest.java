package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.model.FeeCalcBasis;
import vn.bluemoon.model.RoundingRule;

/**
 * [S2-T09][S2-T11] Test phép tính số tiền và các quy tắc làm tròn VND (quy tắc mặc định là ĐỀ XUẤT, chờ PO chốt).
 * Các số liệu trình diễn đều nhân ra số nguyên đồng nên cần test riêng với phần lẻ để chứng minh việc làm tròn.
 */
class ReceivableCalculatorTest {

    // >>> [S2-T09][S2-T11] bắt đầu: test phép tính diện tích x đơn giá và các quy tắc làm tròn
    private static BigDecimal d(String value) {
        return new BigDecimal(value);
    }

    private static void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, d(expected).compareTo(actual), "Mong đợi " + expected + " nhưng là " + actual);
        assertEquals(2, actual.scale(), "Số tiền phải giữ scale 2: " + actual);
    }

    @Test
    @DisplayName("T09: quy tắc mặc định đề xuất là VND_HALF_UP, đặt ở một chỗ duy nhất")
    void default_rounding_is_the_proposed_rule() {
        assertEquals(RoundingRule.VND_HALF_UP, ReceivableCalculator.DEFAULT_ROUNDING);
    }

    @Test
    @DisplayName("T11: số tiền PER_M2 = diện tích x đơn giá, kết quả nguyên đồng giữ nguyên")
    void per_m2_whole_result() {
        assertMoney("507500", ReceivableCalculator.amount(FeeCalcBasis.PER_M2, d("72.50"), d("7000.00"),
                RoundingRule.VND_HALF_UP));
    }

    @Test
    @DisplayName("T11: VND_HALF_UP làm tròn một lần ở kết quả cuối (0,5 đồng thì lên)")
    void half_up_rounds_once_at_the_end() {
        // 0,01 m2 x 50 đ = 0,5 đ -> 1 đ
        assertMoney("1", ReceivableCalculator.amount(FeeCalcBasis.PER_M2, d("0.01"), d("50.00"), RoundingRule.VND_HALF_UP));
        // 72,50 x 6.543,21 = 474.382,725 -> 474.383
        assertMoney("474383", ReceivableCalculator.amount(FeeCalcBasis.PER_M2, d("72.50"), d("6543.21"),
                RoundingRule.VND_HALF_UP));
        // 0,01 x 49 = 0,49 -> 0 (tiền sau làm tròn bằng 0 sẽ bị service bỏ qua)
        assertMoney("0", ReceivableCalculator.amount(FeeCalcBasis.PER_M2, d("0.01"), d("49.00"), RoundingRule.VND_HALF_UP));
    }

    @Test
    @DisplayName("T09: các quy tắc làm tròn khác nhau cho kết quả khác nhau trên cùng một phép nhân")
    void other_rules_give_different_results() {
        BigDecimal area = d("72.50");
        BigDecimal price = d("6543.21");  // = 474.382,725
        assertMoney("474383", ReceivableCalculator.amount(FeeCalcBasis.PER_M2, area, price, RoundingRule.VND_HALF_UP));
        assertMoney("474383", ReceivableCalculator.amount(FeeCalcBasis.PER_M2, area, price, RoundingRule.VND_HALF_EVEN));
        assertMoney("474382", ReceivableCalculator.amount(FeeCalcBasis.PER_M2, area, price, RoundingRule.VND_DOWN));
        assertMoney("474383", ReceivableCalculator.amount(FeeCalcBasis.PER_M2, area, price, RoundingRule.VND_UP));
        // đúng 0,5: HALF_UP lên, HALF_EVEN về số chẵn
        // 0,01 m2 x 250 đ = 2,5 đ
        assertMoney("3", ReceivableCalculator.amount(FeeCalcBasis.PER_M2, d("0.01"), d("250.00"), RoundingRule.VND_HALF_UP));
        assertMoney("2", ReceivableCalculator.amount(FeeCalcBasis.PER_M2, d("0.01"), d("250.00"), RoundingRule.VND_HALF_EVEN));
    }

    @Test
    @DisplayName("T11: FIXED lấy đơn giá làm số tiền, không phụ thuộc diện tích")
    void fixed_ignores_area() {
        assertMoney("120000", ReceivableCalculator.amount(FeeCalcBasis.FIXED, null, d("120000.00"), RoundingRule.VND_HALF_UP));
        assertMoney("120000", ReceivableCalculator.amount(FeeCalcBasis.FIXED, d("0"), d("120000.00"), RoundingRule.VND_HALF_UP));
    }

    @Test
    @DisplayName("T11: PER_M2 với diện tích thiếu hoặc không dương bị từ chối, không tính ra 0 đồng một cách âm thầm")
    void per_m2_rejects_invalid_area() {
        assertThrows(IllegalArgumentException.class,
                () -> ReceivableCalculator.rawAmount(FeeCalcBasis.PER_M2, null, d("7000")));
        assertThrows(IllegalArgumentException.class,
                () -> ReceivableCalculator.rawAmount(FeeCalcBasis.PER_M2, d("0.00"), d("7000")));
        assertTrue(ReceivableCalculator.isValidArea(d("0.01")));
        assertEquals(false, ReceivableCalculator.isValidArea(d("-1")));
    }

    @Test
    @DisplayName("T11: diện tích tối đa x đơn giá tối đa vẫn là BigDecimal chính xác (không tràn, không mất chữ số)")
    void maximum_values_are_exact() {
        BigDecimal result = ReceivableCalculator.amount(FeeCalcBasis.PER_M2, d("10000.00"), d("1000000000.00"),
                RoundingRule.VND_HALF_UP);
        assertMoney("10000000000000", result);
    }
    // <<< [S2-T09][S2-T11] kết thúc
}
