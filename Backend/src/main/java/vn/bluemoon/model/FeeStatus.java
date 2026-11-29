package vn.bluemoon.model;

// >>> [S2-T01][S2-T07] bắt đầu: trạng thái khoản thu (đang áp dụng / ngừng áp dụng)
/** [S2-T01] Trạng thái khoản thu. [S2-T07] Khoản thu ngừng áp dụng không được đưa ra để chọn nhưng vẫn nằm trong lịch sử. */
public enum FeeStatus {
    ACTIVE("Đang áp dụng"),
    INACTIVE("Ngừng áp dụng");

    private final String label;

    FeeStatus(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
// <<< [S2-T01][S2-T07] kết thúc
