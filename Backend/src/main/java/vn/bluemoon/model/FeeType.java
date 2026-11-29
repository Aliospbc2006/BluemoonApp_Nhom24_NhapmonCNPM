package vn.bluemoon.model;

// >>> [S2-T01] bắt đầu: loại khoản thu (bắt buộc / tự nguyện)
/** [S2-T01] Loại khoản thu. Lưu trong DB bằng name(). */
public enum FeeType {
    MANDATORY("Bắt buộc"),
    VOLUNTARY("Tự nguyện");

    private final String label;

    FeeType(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
// <<< [S2-T01] kết thúc
