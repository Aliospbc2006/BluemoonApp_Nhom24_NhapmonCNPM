package vn.bluemoon.model;

/** [S1-T36][S1-T37] Các loại biến động nhân khẩu (đề xuất, chờ PO xác nhận ở OQ-13). */
public enum MovementType {
    // >>> [S1-T36] bắt đầu: bốn loại biến động (chuyển đến, sinh, chuyển đi, mất), đề xuất chờ PO
    ARRIVE("Chuyển đến", true),
    BIRTH("Sinh", true),
    DEPART("Chuyển đi", false),
    DEATH("Mất", false);

    private final String label;
    private final boolean joins;

    MovementType(String label, boolean joins) {
        this.label = label;
        this.joins = joins;
    }
    // <<< [S1-T36] kết thúc

    // >>> [S1-T37] bắt đầu: joins(): loại nào làm nhân khẩu bắt đầu cư trú, dùng để tính trạng thái
    /** true nếu biến động này làm nhân khẩu bắt đầu cư trú (chuyển đến, sinh). */
    public boolean joins() {
        return joins;
    }

    @Override
    public String toString() {
        return label;
    }
    // <<< [S1-T37] kết thúc
}
