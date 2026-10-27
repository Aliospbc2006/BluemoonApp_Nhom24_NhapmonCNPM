package vn.bluemoon.model;

import java.time.LocalDate;

/** [S1-T22][S1-T24] Nhân khẩu. idNumber có thể null (tùy chọn). Không có trạng thái: xem ResidentStatus. */
// >>> [S1-T22][S1-T24] bắt đầu: thực thể nhân khẩu (bảng residents) và dữ liệu được kiểm tra khi thêm
public record Resident(long id, long householdId, String fullName, LocalDate dateOfBirth, Gender gender,
                       String relationToOwner, String idNumber) {
                       // <<< [S1-T22][S1-T24] kết thúc
}
