package vn.bluemoon.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

// >>> [S2-T30] bắt đầu: một dòng lịch sử sửa / hủy thanh toán: lý do, giá trị cũ, giá trị mới, người thao tác, thời điểm
/**
 * [S2-T30] Một lần sửa hoặc hủy một thanh toán (bảng {@code payment_revisions}). {@code old*} là giá trị NGAY TRƯỚC thao tác;
 * {@code new*} là giá trị sau khi sửa và là null với {@link PaymentRevisionType#CANCEL} (hủy không đổi số tiền, ngày, hình thức).
 * {@code reason} luôn có (AC-US26-03). {@code changedBy} là tên tài khoản thao tác.
 */
public record PaymentRevision(long id, long paymentId, PaymentRevisionType type, String reason, BigDecimal oldAmount,
                              LocalDate oldPaidOn, PaymentMethod oldMethod, BigDecimal newAmount, LocalDate newPaidOn,
                              PaymentMethod newMethod, String changedBy, LocalDateTime changedAt) {
}
// <<< [S2-T30] kết thúc
