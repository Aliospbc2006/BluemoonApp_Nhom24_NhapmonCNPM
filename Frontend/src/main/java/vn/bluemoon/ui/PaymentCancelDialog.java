package vn.bluemoon.ui;

import java.awt.Window;

import javax.swing.JLabel;
import javax.swing.JTextField;

import vn.bluemoon.app.AppContext;
import vn.bluemoon.model.Payment;
import vn.bluemoon.service.InputParsers;
import vn.bluemoon.service.Money;
import vn.bluemoon.service.PaymentCorrection;

// >>> [S2-T31] bắt đầu: hộp thoại HỦY thanh toán: nhập lý do bắt buộc, bản ghi gốc được giữ lại và đánh dấu Đã hủy
/**
 * [S2-T31] Hộp thoại hủy một thanh toán (US-26). Chỉ có ô lý do (bắt buộc, AC-US26-03). Hủy KHÔNG xóa bản ghi: thanh toán chuyển sang Đã hủy,
 * không còn được tính vào tổng (AC-US26-01) và không khôi phục được. Khoá lỗi: reason (lỗi chung khoá payment).
 */
final class PaymentCancelDialog extends FormDialog {

    private final AppContext context;
    private final Payment payment;
    private final JTextField reason = new JTextField(24);
    private PaymentCorrection result;

    PaymentCancelDialog(Window owner, AppContext context, Payment payment) {
        super(owner, "Hủy thanh toán");
        this.context = context;
        this.payment = payment;
        form.addField("payment", "Thanh toán", new JLabel("<html>" + Ui.html(payment.apartmentNumber() + " - " + payment.feeName()
                + " kỳ " + payment.period() + ", " + Money.format(payment.amount()) + ", nộp ngày "
                + InputParsers.format(payment.paidOn())) + "</html>"));
        form.addField("reason", "Lý do hủy *", reason);
        form.addField("note", "Lưu ý", new JLabel("<html>Thanh toán được giữ lại và đánh dấu Đã hủy, không còn tính vào số đã nộp.</html>"));
        build("Hủy thanh toán");
    }

    @Override
    protected void save() {
        result = context.payments.cancel(payment.id(), reason.getText());
    }

    /** Kết quả lần hủy vừa thành công (null nếu chưa lưu). */
    PaymentCorrection result() {
        return result;
    }
}
// <<< [S2-T31] kết thúc
