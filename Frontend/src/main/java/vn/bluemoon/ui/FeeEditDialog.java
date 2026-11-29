package vn.bluemoon.ui;

import java.awt.Window;

import javax.swing.JTextField;

import vn.bluemoon.app.AppContext;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeType;
import vn.bluemoon.service.FeeUpdateForm;
import vn.bluemoon.service.Money;
import vn.bluemoon.service.Permission;
import vn.bluemoon.service.InputParsers;

// >>> [S2-T06] bắt đầu: form sửa khoản thu (đổi đơn giá, hạn nộp); tên, loại, kỳ chỉ xem
/**
 * [S2-T06] Form sửa khoản thu: chỉ đổi được đơn giá (khoản bắt buộc, cần quyền PRICE_EDIT) và hạn nộp; tên, loại, kỳ, cách tính
 * hiển thị để tham chiếu nhưng không sửa được. Đổi đơn giá chỉ ghi thêm một phiên bản đơn giá mới, các khoản phải thu đã có không đổi
 * (AC-US17-01). Kiểm tra và lưu do FeeService.update thực hiện ([S2-T07]). Thao tác ngừng áp dụng nằm ở màn hình danh sách ({@link FeePanel}).
 */
final class FeeEditDialog extends FormDialog {

    private final AppContext context;
    private final Fee fee;
    private final JTextField unitPrice = new JTextField(24);
    private final JTextField dueDate = new JTextField(24);

    FeeEditDialog(Window owner, AppContext context, Fee fee) {
        super(owner, "Sửa khoản thu");
        this.context = context;
        this.fee = fee;
        form.addField("fee", "Khoản thu", readOnly(fee.name()));
        form.addField("type", "Loại", readOnly(fee.type().toString()));
        form.addField("period", "Kỳ / đợt thu", readOnly(fee.period()));
        boolean mandatory = fee.type() == FeeType.MANDATORY;
        form.addField("calcBasis", "Cách tính", readOnly(mandatory ? fee.calcBasis().toString() : "Không có số tiền cố định"));
        form.addField("unitPrice", mandatory ? "Đơn giá (đ) *" : "Đơn giá", unitPrice);
        form.addField("dueDate", "Hạn nộp * (dd/MM/yyyy)", dueDate);
        unitPrice.setText(Money.formatNumber(fee.unitPrice()));
        // Khoản tự nguyện không có đơn giá; người không có quyền đổi giá chỉ xem được đơn giá hiện hành.
        unitPrice.setEnabled(mandatory && context.session.requireLogin().can(Permission.PRICE_EDIT));
        dueDate.setText(InputParsers.format(fee.dueDate()));
        build("Lưu");
    }

    private static JTextField readOnly(String text) {
        JTextField field = new JTextField(text, 24);
        field.setEditable(false);
        return field;
    }

    @Override
    protected void save() {
        context.fees.update(fee.id(), new FeeUpdateForm(unitPrice.getText(), dueDate.getText()));
    }
}
// <<< [S2-T06] kết thúc
