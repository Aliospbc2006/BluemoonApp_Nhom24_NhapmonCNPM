package vn.bluemoon.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import vn.bluemoon.model.Payment;
import vn.bluemoon.model.PaymentRevision;
import vn.bluemoon.model.PaymentRevisionType;
import vn.bluemoon.model.Receivable;

// >>> [S2-T35] bắt đầu: biên lai của MỘT thanh toán dưới dạng văn bản thuần (kiểm thử được, in được), đánh dấu rõ thanh toán đã hủy
/**
 * [S2-T35] Biên lai của một thanh toán (US-25). Lớp thuần túy, không đụng CSDL: dựng nội dung từ thanh toán, khoản phải thu của nó (null với
 * khoản tự nguyện) và lịch sử sửa / hủy, để kiểm thử chuỗi biên lai và để giao diện in cùng một văn bản (xem {@code PaymentReceiptDialog}).
 *
 * <p>MẪU BIÊN LAI LÀ ĐỀ XUẤT, CHỜ PO CHỐT (OQ-06, S2-T34 chưa thực hiện): các trường và bố cục ở {@link #lines()} sẽ đổi theo mẫu chính thức;
 * xem {@code docs/Luu_Y_Cho_PO_S2.md} mục D2. Số tiền luôn qua {@link Money#format} (hàm định dạng VND chung).
 * Thanh toán gộp nhiều khoản (AC-US25-02) CHƯA có vì chưa có thanh toán gộp trong Sprint 2 (US-24 không nằm trong danh sách task).
 */
public record PaymentReceipt(Payment payment, Receivable receivable, List<PaymentRevision> revisions) {

    /** Dòng đánh dấu thanh toán đã hủy; kiểm thử và giao diện dựa vào đúng chữ này. */
    public static final String CANCELLED_MARK = "ĐÃ HỦY";

// <<< [S2-T35] kết thúc
// >>> [S3-T33] bắt đầu: thời điểm trên biên lai viết ngày trước giờ như mọi màn hình khác (rà soát R-10)
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm");
// <<< [S3-T33] kết thúc
// >>> [S2-T35] bắt đầu: tiếp tục biên lai
    private static final String RULE = "=".repeat(52);

    /** Số biên lai ĐỀ XUẤT: tiền tố BL- và mã thanh toán đệm 6 chữ số, duy nhất và không đổi sau khi sửa, ví dụ BL-000012. */
    public String number() {
        return String.format("BL-%06d", payment.id());
    }

    public boolean isCancelled() {
        return !payment.isActive();
    }

    /** Cơ sở tính: diễn giải của khoản phải thu (khoản bắt buộc) hoặc ghi chú khoản tự nguyện. */
    public String basis() {
        if (payment.receivableId() == null) {
            return "Đóng góp tự nguyện (không có số tiền phải đóng)";
        }
        if (receivable == null) {
            return "Không tra được khoản phải thu";
        }
        return new ReceivableExplanation(receivable).formula();
    }

    /** Lần hủy (nếu có), lấy từ lịch sử. */
    private PaymentRevision cancellation() {
        return revisions.stream().filter(r -> r.type() == PaymentRevisionType.CANCEL).reduce((first, second) -> second).orElse(null);
    }

    /** Các dòng của biên lai theo thứ tự hiển thị. */
    public List<String> lines() {
        List<String> lines = new ArrayList<>();
        lines.add(RULE);
        lines.add("BLUEMOON - BIÊN LAI THU TIỀN");
        lines.add(RULE);
        if (isCancelled()) {
            lines.add("*** " + CANCELLED_MARK + " - BIÊN LAI NÀY KHÔNG CÒN GIÁ TRỊ ***");
        }
        lines.add("Số biên lai : " + number());
        lines.add("Căn hộ      : " + payment.apartmentNumber() + " - " + payment.ownerName());
        lines.add("Khoản thu   : " + payment.feeName());
        lines.add("Kỳ          : " + payment.period());
        lines.add("Số tiền     : " + Money.format(payment.amount()));
        lines.add("Ngày nộp    : " + InputParsers.format(payment.paidOn()));
        lines.add("Hình thức   : " + payment.method());
        lines.add("Người thu   : " + payment.recordedBy() + " (ghi nhận lúc " + TIME.format(payment.recordedAt()) + ")");
        lines.add("Cơ sở tính  : " + basis());
        PaymentRevision cancel = cancellation();
        if (isCancelled()) {
            lines.add(RULE);
            lines.add("Trạng thái  : " + CANCELLED_MARK);
            if (cancel != null) {
                lines.add("Lý do hủy   : " + cancel.reason());
                lines.add("Hủy bởi     : " + cancel.changedBy() + " lúc " + stamp(cancel.changedAt()));
            }
        }
        long edits = revisions.stream().filter(r -> r.type() == PaymentRevisionType.EDIT).count();
        if (edits > 0) {
            lines.add(RULE);
            lines.add("Ghi chú     : thanh toán này đã được sửa " + edits + " lần; các giá trị trên là giá trị hiện hành.");
        }
        lines.add(RULE);
        if (isCancelled()) {
            lines.add("*** " + CANCELLED_MARK + " ***");
        }
        return lines;
    }

    /** Toàn bộ biên lai thành một chuỗi nhiều dòng (văn bản thuần, đưa thẳng vào ô văn bản hoặc máy in). */
    public String text() {
        return String.join("\n", lines());
    }

    private static String stamp(LocalDateTime time) {
        return TIME.format(time);
    }
}
// <<< [S2-T35] kết thúc
