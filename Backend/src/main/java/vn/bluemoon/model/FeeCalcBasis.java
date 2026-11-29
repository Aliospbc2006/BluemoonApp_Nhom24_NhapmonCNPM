package vn.bluemoon.model;

// >>> [S2-T01] bắt đầu: cách tính của khoản thu bắt buộc
/**
 * [S2-T01] Cách tính số tiền của khoản thu bắt buộc: PER_M2 = diện tích x đơn giá (AC-US19), FIXED = số tiền cố định mỗi hộ.
 * Khoản thu tự nguyện không có cách tính (null).
 */
public enum FeeCalcBasis {
    PER_M2("Theo diện tích (đ/m²)"),
    FIXED("Cố định mỗi hộ (đ/hộ)");

    private final String label;

    FeeCalcBasis(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
// <<< [S2-T01] kết thúc
