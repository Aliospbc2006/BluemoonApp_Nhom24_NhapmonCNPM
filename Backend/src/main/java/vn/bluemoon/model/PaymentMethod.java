package vn.bluemoon.model;

// >>> [S2-T17] bắt đầu: hình thức thanh toán (ĐỀ XUẤT, chờ PO)
/** [S2-T17] Hình thức thanh toán. Lưu trong DB bằng name(). Danh sách là ĐỀ XUẤT, chờ PO xác nhận. */
public enum PaymentMethod {
    CASH("Tiền mặt"),
    BANK_TRANSFER("Chuyển khoản"),
    OTHER("Khác");

    private final String label;

    PaymentMethod(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
// <<< [S2-T17] kết thúc
