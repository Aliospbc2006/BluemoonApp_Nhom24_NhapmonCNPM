package vn.bluemoon.ui;

import java.awt.Window;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTextField;

import vn.bluemoon.app.AppContext;
import vn.bluemoon.model.Payment;
import vn.bluemoon.model.PaymentMethod;
import vn.bluemoon.service.InputParsers;
import vn.bluemoon.service.Money;
import vn.bluemoon.service.PaymentCorrection;
import vn.bluemoon.service.PaymentEditForm;

// >>> [S2-T31] bắt đầu: hộp thoại SỬA thanh toán: số tiền, ngày, hình thức mới và lý do bắt buộc; giá trị cũ được giữ trong lịch sử
/**
 * [S2-T31] Hộp thoại sửa một thanh toán (US-26). Điền sẵn giá trị hiện tại; người dùng đổi số tiền / ngày nộp / hình thức và PHẢI nhập lý do
 * (AC-US26-03: để trống thì lỗi hiện ngay dưới ô lý do). Giá trị cũ được lưu ở lịch sử, không mất. Kiểm tra và tính lại trạng thái khoản
 * thu do {@code PaymentService.edit} thực hiện; khoá lỗi khớp tên trường: amount, paidOn, method, reason (lỗi chung khoá payment).
 */
final class PaymentEditDialog extends FormDialog {

    private final AppContext context;
    private final Payment payment;
    private final JTextField amount = new JTextField(24);
    private final JTextField paidOn = new JTextField(24);
    private final JComboBox<PaymentMethod> method = new JComboBox<>(PaymentMethod.values());
    private final JTextField reason = new JTextField(24);
    private PaymentCorrection result;

    PaymentEditDialog(Window owner, AppContext context, Payment payment) {
        super(owner, "Sửa thanh toán");
        this.context = context;
        this.payment = payment;
        amount.setText(Money.formatNumber(payment.amount()));
        paidOn.setText(InputParsers.format(payment.paidOn()));
        method.setSelectedItem(payment.method());

        form.addField("payment", "Thanh toán", new JLabel("<html>" + Ui.html(payment.apartmentNumber() + " - " + payment.feeName()
                + " kỳ " + payment.period() + " (giá trị cũ: " + Money.format(payment.amount()) + ", "
                + InputParsers.format(payment.paidOn()) + ")") + "</html>"));
        form.addField("amount", "Số tiền mới (đ) *", amount);
        form.addField("paidOn", "Ngày nộp * (dd/MM/yyyy)", paidOn);
        form.addField("method", "Hình thức *", method);
        form.addField("reason", "Lý do sửa *", reason);
        build("Lưu thay đổi");
    }

    @Override
    protected void save() {
        result = context.payments.edit(payment.id(), new PaymentEditForm(amount.getText(), paidOn.getText(),
                (PaymentMethod) method.getSelectedItem(), reason.getText()));
    }

    /** Kết quả lần sửa vừa thành công (null nếu chưa lưu). */
    PaymentCorrection result() {
        return result;
    }
}
// <<< [S2-T31] kết thúc
