package vn.bluemoon.service;

/** [S1-T28][S1-T31][S1-T34] Không tìm thấy bản ghi theo mã (ví dụ hộ gia đình đã được chọn nhưng không còn). */
// >>> [S1-T28][S1-T31][S1-T34] bắt đầu: không tìm thấy bản ghi theo mã (chi tiết hộ, sửa hộ, sửa nhân khẩu)
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
    // <<< [S1-T28][S1-T31][S1-T34] kết thúc
}
