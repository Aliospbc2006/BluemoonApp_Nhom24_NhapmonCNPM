package vn.bluemoon.model;

import java.math.BigDecimal;

/** [S1-T18][S1-T20] Hộ gia đình. id = 0 khi chưa lưu. */
// >>> [S1-T18][S1-T20] bắt đầu: thực thể hộ gia đình (bảng households) và dữ liệu được kiểm tra khi thêm
public record Household(long id, String apartmentNumber, String ownerName, BigDecimal areaM2, String contact) {
// <<< [S1-T18][S1-T20] kết thúc
}
