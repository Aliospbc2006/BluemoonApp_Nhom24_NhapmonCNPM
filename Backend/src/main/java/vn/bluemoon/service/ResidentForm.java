package vn.bluemoon.service;

import vn.bluemoon.model.Gender;

/** [S1-T23][S1-T33] Dữ liệu form nhân khẩu. idNumber tùy chọn. */
// >>> [S1-T23][S1-T33] bắt đầu: dữ liệu form nhân khẩu cho thêm và sửa
public record ResidentForm(String fullName, String dateOfBirthText, Gender gender, String relationToOwner,
                           String idNumber) {
                           // <<< [S1-T23][S1-T33] kết thúc
}
