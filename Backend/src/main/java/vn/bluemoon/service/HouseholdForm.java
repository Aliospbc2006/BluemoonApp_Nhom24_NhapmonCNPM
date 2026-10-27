package vn.bluemoon.service;

/** [S1-T19][S1-T30] Dữ liệu form hộ gia đình (toàn bộ dạng chữ để dịch vụ báo lỗi theo từng trường). */
// >>> [S1-T19][S1-T30] bắt đầu: dữ liệu form hộ gia đình cho thêm và sửa
public record HouseholdForm(String apartmentNumber, String ownerName, String areaText, String contact) {
// <<< [S1-T19][S1-T30] kết thúc
}
