package vn.bluemoon.service;

import vn.bluemoon.model.FeeBalance;
import vn.bluemoon.model.Payment;
import vn.bluemoon.model.PaymentRevision;

// >>> [S2-T31][S2-T32] bắt đầu: kết quả một lần sửa / hủy thanh toán: thanh toán sau thao tác, dòng lịch sử, số dư / trạng thái TRƯỚC và SAU khi tính lại
/**
 * [S2-T32] Kết quả {@link PaymentService#edit} / {@link PaymentService#cancel}: thanh toán sau thao tác, dòng lịch sử vừa ghi và số dư đóng
 * phí TRƯỚC và SAU khi tính lại từ các thanh toán còn hiệu lực (AC-US26-04), để giao diện báo ngay "Đã đóng -> Đóng một phần".
 * Khoản tự nguyện: chỉ có tổng đã đóng góp, không có trạng thái.
 */
public record PaymentCorrection(Payment payment, PaymentRevision revision, FeeBalance balanceBefore, FeeBalance balanceAfter) {
}
// <<< [S2-T31][S2-T32] kết thúc
