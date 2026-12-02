package vn.bluemoon.model;

// >>> [S2-T30] bắt đầu: loại thay đổi trong lịch sử thanh toán (sửa / hủy)
/** [S2-T30] Loại một dòng lịch sử thanh toán (cột {@code revision_type}). Lưu trong DB bằng name(). */
public enum PaymentRevisionType {
    EDIT("Sửa"),
    CANCEL("Hủy");

    private final String label;

    PaymentRevisionType(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
// <<< [S2-T30] kết thúc
