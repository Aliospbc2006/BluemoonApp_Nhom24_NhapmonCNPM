package vn.bluemoon.service;

import java.time.format.DateTimeFormatter;

import vn.bluemoon.model.Payment;
import vn.bluemoon.model.PaymentRevision;

/**
 * [S3-T05] Một dòng lịch sử thanh toán của hộ (US-29): thanh toán, kèm bản ghi hủy (nếu đã hủy) và số lần đã sửa. Thanh toán đã hủy vẫn có
 * trong lịch sử và được đánh dấu rõ ({@link #cancelled}, {@link #statusLabel}), nhưng không được tính vào số đã đóng (AC-US29-03).
 */
public record HouseholdPaymentRow(Payment payment, PaymentRevision cancellation, int editCount) {

    // >>> [S3-T05] bắt đầu: trạng thái, ghi chú hủy / sửa để hiển thị
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm");

    public boolean cancelled() {
        return !payment.isActive();
    }

    /** "Còn hiệu lực" hoặc "Đã hủy". */
    public String statusLabel() {
        return payment.status().toString();
    }

    /** Ghi chú: lý do, người và thời điểm hủy nếu đã hủy; "Đã sửa n lần" nếu có sửa; ngược lại rỗng. */
    public String note() {
        if (cancelled()) {
            return cancellation == null ? "Đã hủy"
                    : "Hủy: " + cancellation.reason() + " (" + cancellation.changedBy() + ", " + TIME.format(cancellation.changedAt()) + ")";
        }
        return editCount == 0 ? "" : "Đã sửa " + editCount + " lần";
    }
    // <<< [S3-T05] kết thúc
}
