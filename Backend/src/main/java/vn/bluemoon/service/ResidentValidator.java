package vn.bluemoon.service;

import java.time.LocalDate;
import java.util.regex.Pattern;

import vn.bluemoon.model.Resident;

/**
 * [S1-T24] Kiểm tra form nhân khẩu (AC-US10): họ tên, ngày sinh, giới tính, quan hệ với chủ hộ bắt buộc;
 * số CCCD/CMND tùy chọn nhưng nếu nhập phải gồm 9 hoặc 12 chữ số (đề xuất).
 * [S1-T34] Dùng lại khi sửa nhân khẩu (AC-US11).
 */
final class ResidentValidator {

    // >>> [S1-T24] bắt đầu: mẫu số CCCD/CMND (9 hoặc 12 chữ số)
    private static final Pattern ID_NUMBER = Pattern.compile("[0-9]{9}|[0-9]{12}");

    private ResidentValidator() {
    }
    // <<< [S1-T24] kết thúc

    // >>> [S1-T24][S1-T34] bắt đầu: kiểm tra form nhân khẩu, dùng chung cho thêm và sửa
    /** Thêm lỗi vào {@code errors}; trả về null nếu có lỗi. Người gọi phải gọi errors.throwIfAny(). */
    static Resident validate(long id, long householdId, ResidentForm form, LocalDate today, Errors errors) {
        String name = InputParsers.requireText(form.fullName(), "fullName", "Họ tên", 100, errors);
        LocalDate dob = InputParsers.requireDate(form.dateOfBirthText(), "dateOfBirth", "Ngày sinh", errors);
        if (dob != null && dob.isAfter(today)) {
            errors.add("dateOfBirth", "Ngày sinh không được sau ngày hôm nay.");
            dob = null;
        }
        if (form.gender() == null) {
            errors.add("gender", "Giới tính là bắt buộc.");
        }
        String relation = InputParsers.requireText(form.relationToOwner(), "relationToOwner", "Quan hệ với chủ hộ", 50, errors);
        String idNumber = form.idNumber() == null ? "" : form.idNumber().trim();
        boolean idInvalid = !idNumber.isEmpty() && !ID_NUMBER.matcher(idNumber).matches();
        if (idInvalid) {
            errors.add("idNumber", "Số CCCD/CMND phải gồm 9 hoặc 12 chữ số.");
        }
        if (name == null || dob == null || form.gender() == null || relation == null || idInvalid) {
            return null;
        }
        return new Resident(id, householdId, name, dob, form.gender(), relation, idNumber.isEmpty() ? null : idNumber);
    }
    // <<< [S1-T24][S1-T34] kết thúc
}
