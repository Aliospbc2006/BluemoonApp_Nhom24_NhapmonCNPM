package vn.bluemoon.service;

/**
 * [S1-T45][S1-T47] Các chức năng cần kiểm soát quyền. Ma trận vai trò - chức năng nằm ở {@link PermissionMatrix}.
 * Các quyền FEE_*, PRICE_EDIT, PAYMENT_RECORD thuộc Sprint 2 nhưng đã có trong ma trận để AC-US05 được kiểm thử đủ.
 */
public enum Permission {
    // >>> [S1-T47] bắt đầu: quyền của các chức năng Sprint 1, kiểm tra ở tầng service
    HOUSEHOLD_VIEW("Xem / tìm hộ gia đình"),
    HOUSEHOLD_EDIT("Thêm / sửa hộ gia đình"),
    RESIDENT_VIEW("Xem nhân khẩu"),
    RESIDENT_EDIT("Thêm / sửa nhân khẩu"),
    MOVEMENT_RECORD("Ghi biến động nhân khẩu"),
    TEMP_PERIOD_RECORD("Ghi tạm trú / tạm vắng"),
    // <<< [S1-T47] kết thúc
    // >>> [S1-T45] bắt đầu: quyền khoản thu / đơn giá / thu phí (Sprint 2) đã đưa vào ma trận để kiểm thử AC-US05
    FEE_VIEW("Tra cứu khoản thu"),
    FEE_EDIT("Thêm / sửa khoản thu"),
    PRICE_EDIT("Thêm / sửa đơn giá"),
    PAYMENT_RECORD("Ghi nhận / in phiếu thu"),
    // <<< [S1-T45] kết thúc
    // >>> [S3-T12] bắt đầu: quyền xem thống kê thu phí (Quản trị và Thủ quỹ; ĐỀ XUẤT, chờ PO, xem docs/Luu_Y_Cho_PO_S3.md)
    REPORT_VIEW("Xem thống kê thu phí"),
    // <<< [S3-T12] kết thúc
    // >>> [S3-T22] bắt đầu: quyền sao lưu và khôi phục dữ liệu (chỉ Quản trị: ma trận cấp mọi quyền cho Quản trị và không cấp cho Thủ quỹ; ĐỀ XUẤT, chờ PO). Gắn T22 vì BackupService.backup là nơi đầu tiên cần quyền này
    BACKUP_RESTORE("Sao lưu và khôi phục dữ liệu"),
    // <<< [S3-T22] kết thúc
    // >>> [S3-T27] bắt đầu: quyền xem số giấy tờ tùy thân đầy đủ (chỉ Quản trị: ma trận cấp mọi quyền cho Quản trị và không cấp cho Thủ quỹ; ĐỀ XUẤT, chờ PO)
    ID_VIEW_FULL("Xem đầy đủ số giấy tờ tùy thân"),
    // <<< [S3-T27] kết thúc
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
