package vn.bluemoon.model;

// >>> [S2-T17] bắt đầu: trạng thái của một dòng thanh toán (còn hiệu lực / đã hủy), chỗ sẵn cho khối D
/**
 * [S2-T17] Trạng thái của MỘT dòng thanh toán (cột {@code payment_status}), KHÔNG phải trạng thái đóng phí của khoản thu
 * (xem {@link CollectionStatus}). Khối C chỉ ghi {@link #ACTIVE}; {@link #CANCELLED} có sẵn cho khối D (hủy thanh toán, S2-T30).
 * Mọi phép tính tổng đã nộp chỉ cộng các dòng {@link #ACTIVE}.
 */
public enum PaymentRecordStatus {
    ACTIVE("Còn hiệu lực"),
    CANCELLED("Đã hủy");

    private final String label;

    PaymentRecordStatus(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
// <<< [S2-T17] kết thúc
