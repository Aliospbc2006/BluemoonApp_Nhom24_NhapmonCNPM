package vn.bluemoon.service;

import vn.bluemoon.model.FeeBalance;
import vn.bluemoon.model.Payment;

// >>> [S2-T19][S2-T20] bắt đầu: kết quả một lần ghi nhận thanh toán: thanh toán đã lưu và số dư / trạng thái sau khi lưu
/**
 * [S2-T19] Kết quả {@link PaymentService#record}: thanh toán vừa lưu và [S2-T20] số dư đóng phí SAU thanh toán (phải đóng, đã nộp, còn lại,
 * trạng thái) để giao diện báo ngay cho thủ quỹ. Với khoản tự nguyện chỉ có tổng đã đóng góp.
 */
public record RecordedPayment(Payment payment, FeeBalance balanceAfter) {
}
// <<< [S2-T19][S2-T20] kết thúc
