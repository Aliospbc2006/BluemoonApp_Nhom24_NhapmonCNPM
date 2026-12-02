package vn.bluemoon.service;

import vn.bluemoon.model.PaymentMethod;

// >>> [S2-T30][S2-T31] bắt đầu: dữ liệu form sửa thanh toán (số tiền, ngày, hình thức MỚI và lý do bắt buộc)
/**
 * [S2-T31] Dữ liệu form SỬA một thanh toán: giá trị MỚI của số tiền, ngày nộp, hình thức và lý do sửa (bắt buộc, AC-US26-03).
 * Khoá lỗi theo trường (ValidationException): amount, paidOn, method, reason; lỗi chung của thao tác dùng khoá payment.
 * Số tiền đọc theo quy ước {@code Money.parsePositive} ("362.500"); ngày dạng dd/MM/yyyy.
 */
public record PaymentEditForm(String amountText, String paidOnText, PaymentMethod method, String reasonText) {
}
// <<< [S2-T30][S2-T31] kết thúc
