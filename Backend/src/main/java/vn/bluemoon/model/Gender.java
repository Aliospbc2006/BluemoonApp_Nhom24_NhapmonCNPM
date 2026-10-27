package vn.bluemoon.model;

/** [S1-T22][S1-T24] Giới tính nhân khẩu. */
public enum Gender {
    // >>> [S1-T22][S1-T24] bắt đầu: giới tính nhân khẩu
    MALE("Nam"),
    FEMALE("Nữ"),
    OTHER("Khác");

    private final String label;

    Gender(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
    // <<< [S1-T22][S1-T24] kết thúc
}
