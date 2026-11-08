package vn.bluemoon.service;

/**
 * [S1-T45][S1-T47] Các chức năng cần kiểm soát quyền. Ma trận vai trò - chức năng nằm ở {@link PermissionMatrix}.
 * Các quyền FEE_*, PRICE_EDIT, PAYMENT_RECORD thuộc Sprint 2 nhưng đã có trong ma trận để AC-US05 được kiểm thử đủ.
 */
public enum Permission {
    // >>> [S1-T45] bắt đầu: quyền khoản thu / đơn giá / thu phí (Sprint 2) đã đưa vào ma trận để kiểm thử AC-US05
    FEE_VIEW("Tra cứu khoản thu"),
    FEE_EDIT("Thêm / sửa khoản thu"),
    PRICE_EDIT("Thêm / sửa đơn giá"),
    PAYMENT_RECORD("Ghi nhận / in phiếu thu"),
    // <<< [S1-T45] kết thúc
    // >>> [S1-T46][S1-T47] bắt đầu: quyền quản lý tài khoản và phần nhãn của enum
    ACCOUNT_MANAGE("Quản lý tài khoản và vai trò");

    private final String label;

    Permission(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
    // <<< [S1-T46][S1-T47] kết thúc
}
