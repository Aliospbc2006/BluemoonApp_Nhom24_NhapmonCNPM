package vn.bluemoon.service;

import vn.bluemoon.model.PaymentMethod;

// >>> [S2-T18][S2-T19] bắt đầu: dữ liệu form ghi nhận thanh toán (số tiền và ngày dạng chữ để báo lỗi theo từng trường)
/**
 * [S2-T18][S2-T19] Dữ liệu form ghi nhận thanh toán. {@code householdId}, {@code feeId}, {@code method} là null khi chưa chọn.
 * Số tiền đọc bằng quy ước của {@code Money.parsePositive} ("362.500"); ngày dạng dd/MM/yyyy.
 * Khoá lỗi theo trường (ValidationException): household, fee, amount, paidOn, method.
 */
public record PaymentForm(Long householdId, Long feeId, String amountText, String paidOnText, PaymentMethod method) {
}
// <<< [S2-T18][S2-T19] kết thúc
