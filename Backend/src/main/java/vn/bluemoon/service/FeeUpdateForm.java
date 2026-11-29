package vn.bluemoon.service;

// >>> [S2-T06][S2-T07] bắt đầu: dữ liệu form sửa khoản thu (chỉ đơn giá và hạn nộp được đổi)
/**
 * [S2-T06][S2-T07] Dữ liệu form sửa khoản thu: chỉ đổi được đơn giá (khoản bắt buộc) và hạn nộp. Tên, loại, kỳ và cách tính
 * không đổi sau khi tạo vì đã dùng để chống trùng và để sinh khoản phải thu. Khoá lỗi theo trường: unitPrice, dueDate.
 */
public record FeeUpdateForm(String unitPriceText, String dueDateText) {
}
// <<< [S2-T06][S2-T07] kết thúc
