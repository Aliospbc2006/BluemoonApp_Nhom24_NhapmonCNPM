package vn.bluemoon.model;

// >>> [S2-T29] bắt đầu: quy tắc "sửa / hủy thanh toán làm thay đổi trạng thái khoản thu thế nào" (OQ-14) - ĐỀ XUẤT, chờ PO chốt
/**
 * [S2-T29] Quy tắc tính lại trạng thái khoản thu khi một thanh toán bị sửa hoặc hủy (OQ-14). <b>ĐỀ XUẤT, chờ PO chốt</b>: việc thống nhất
 * với PO <b>chưa thực hiện</b>. MỘT chỗ đổi duy nhất: hằng số {@code PaymentService.DEFAULT_RECALCULATION_RULE}; đường sửa / hủy trong
 * {@code PaymentService} đọc quy tắc này mỗi lần chạy. Xem {@code docs/Luu_Y_Cho_PO_S2.md} mục D1.
 */
public enum StatusRecalculationRule {

    /**
     * MẶC ĐỊNH ĐỀ XUẤT (khớp AC-US26-04). Trạng thái luôn được tính lại từ tổng các thanh toán CÒN HIỆU LỰC: hủy một thanh toán thì khoản thu
     * có thể quay về Chưa đóng / Đóng một phần; sửa số tiền thì trạng thái đi theo tổng mới. Số phải đóng ({@code amount_due}) KHÔNG đổi.
     */
    RECOMPUTE_FROM_ACTIVE("Tính lại từ các thanh toán còn hiệu lực"),

    /**
     * Phương án THẬN TRỌNG hơn để PO cân nhắc: như trên, nhưng KHÔNG cho sửa / hủy thanh toán của khoản thu đã ở trạng thái Đã đóng
     * (khoản đã đóng đủ coi như đã chốt sổ; muốn xử lý phải do cấp có thẩm quyền ngoài hệ thống). Không phải mặc định.
     */
    BLOCK_WHEN_SETTLED("Tính lại từ các thanh toán còn hiệu lực, nhưng chặn sửa / hủy khoản đã đóng đủ");

    private final String description;

    StatusRecalculationRule(String description) {
        this.description = description;
    }

    public String description() {
        return description;
    }
}
// <<< [S2-T29] kết thúc
