package vn.bluemoon.service;

import java.time.LocalDate;

import vn.bluemoon.model.Gender;
import vn.bluemoon.model.ResidentStatus;

/**
 * [S3-T19] Một dòng kết quả tìm nhân khẩu (US-28): thông tin cơ bản của nhân khẩu kèm HỘ GIA ĐÌNH của người đó (mã hộ, số căn hộ, tên chủ hộ).
 * Cố ý KHÔNG có số giấy tờ thật: {@link #idNumberText} là chữ để HIỂN THỊ do {@link ResidentSearchService} quyết định (chỗ duy nhất, xem
 * {@code ResidentSearchService.idNumberText}), để việc che số giấy tờ và phân quyền xem đầy đủ (S3-T26, S3-T27) chỉ sửa ở service. Chỉ service tạo dòng.
 */
public record ResidentSearchRow(long residentId, String fullName, LocalDate dateOfBirth, Gender gender, String relationToOwner,
                                String idNumberText, ResidentStatus status, long householdId, String apartmentNumber, String ownerName) {

    // >>> [S3-T19] bắt đầu: chữ mô tả hộ của nhân khẩu, ví dụ "A-101 (chủ hộ Nguyễn Văn Mẫu)"
    public String householdText() {
        return apartmentNumber + " (chủ hộ " + ownerName + ")";
    }
    // <<< [S3-T19] kết thúc
}
