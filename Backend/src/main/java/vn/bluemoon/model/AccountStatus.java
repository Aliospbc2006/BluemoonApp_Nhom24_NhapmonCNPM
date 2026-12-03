package vn.bluemoon.model;

// >>> [S2-T37][S2-T38] bắt đầu: trạng thái tài khoản (đang hoạt động / đã vô hiệu hóa)
/**
 * [S2-T37][S2-T38] Trạng thái của tài khoản đăng nhập (US-41). Lưu trong bảng {@code account_status} bằng {@code name()}; tài khoản không có
 * dòng nào ở bảng đó là {@link #ACTIVE}. Tài khoản {@link #DISABLED} không đăng nhập được nhưng dữ liệu và lịch sử được giữ lại (AC-US41-03).
 */
public enum AccountStatus {
    ACTIVE("Đang hoạt động"),
    DISABLED("Đã vô hiệu hóa");

    private final String label;

    AccountStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
// <<< [S2-T37][S2-T38] kết thúc
