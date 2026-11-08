package vn.bluemoon.model;

/** [S1-T43] Tình trạng của một đợt tạm trú / tạm vắng so với ngày hiện tại (AC-US14-03). */
public enum PeriodStatus {
    UPCOMING("Chưa bắt đầu"),
    ACTIVE("Đang hiệu lực"),
    EXPIRED("Đã hết hạn");

    private final String label;

    PeriodStatus(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
