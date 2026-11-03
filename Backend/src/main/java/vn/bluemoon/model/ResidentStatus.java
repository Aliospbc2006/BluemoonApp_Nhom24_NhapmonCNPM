package vn.bluemoon.model;

/** [S1-T37][S1-T39] Trạng thái cư trú tại một ngày, suy ra từ biến động. */
public enum ResidentStatus {
    // >>> [S1-T37][S1-T39] bắt đầu: ba trạng thái cư trú tại một ngày (suy ra từ biến động, không lưu)
    NOT_YET("Chưa chuyển đến"),
    RESIDING("Đang cư trú"),
    LEFT("Đã rời đi");

    private final String label;

    ResidentStatus(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
    // <<< [S1-T37][S1-T39] kết thúc
}
