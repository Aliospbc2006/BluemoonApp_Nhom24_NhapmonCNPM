package vn.bluemoon.model;

/** [S1-T41][S1-T43] Loại tạm trú / tạm vắng. */
public enum PeriodType {
    // >>> [S1-T41][S1-T43] bắt đầu: hai loại tạm trú / tạm vắng
    TEMP_RESIDENCE("Tạm trú"),
    TEMP_ABSENCE("Tạm vắng");

    private final String label;

    PeriodType(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
    // <<< [S1-T41][S1-T43] kết thúc
}
