package vn.bluemoon.ui;

import java.awt.Window;

import javax.swing.JComboBox;
import javax.swing.JTextField;

import vn.bluemoon.app.AppContext;
import vn.bluemoon.model.FeeCalcBasis;
import vn.bluemoon.model.FeeType;
import vn.bluemoon.service.FeeForm;

// >>> [S2-T02] bắt đầu: form tạo khoản thu, các trường đổi theo loại bắt buộc / tự nguyện
/**
 * [S2-T02] Form tạo khoản thu. Chọn loại "Tự nguyện" thì ô cách tính và đơn giá bị khóa và xóa trắng (không có số tiền cố định);
 * chọn "Bắt buộc" thì hai ô này bắt buộc nhập. Kiểm tra, chặn trùng và lỗi theo từng trường do FeeService thực hiện ([S2-T03]).
 * Khoá lỗi khớp tên trường của FeeService: name, type, period, calcBasis, unitPrice, dueDate.
 */
final class FeeFormDialog extends FormDialog {

    private final AppContext context;
    private final JTextField name = new JTextField(24);
    private final JComboBox<FeeType> type = new JComboBox<>(FeeType.values());
    private final JTextField period = new JTextField(24);
    private final JComboBox<FeeCalcBasis> basis = new JComboBox<>(FeeCalcBasis.values());
    private final JTextField unitPrice = new JTextField(24);
    private final JTextField dueDate = new JTextField(24);

    FeeFormDialog(Window owner, AppContext context) {
        super(owner, "Thêm khoản thu");
        this.context = context;
        form.addField("name", "Tên khoản thu *", name);
        form.addField("type", "Loại khoản thu *", type);
        form.addField("period", "Kỳ / đợt thu * (ví dụ 11/2026)", period);
        form.addField("calcBasis", "Cách tính *", basis);
        form.addField("unitPrice", "Đơn giá (đ) * (ví dụ 7.000)", unitPrice);
        form.addField("dueDate", "Hạn nộp * (dd/MM/yyyy)", dueDate);
        type.addActionListener(e -> applyType());
        applyType();
        build("Lưu");
    }

    /** Khoản tự nguyện không có số tiền cố định: khóa và xóa trắng cách tính, đơn giá. */
    private void applyType() {
        boolean mandatory = type.getSelectedItem() == FeeType.MANDATORY;
        basis.setEnabled(mandatory);
        unitPrice.setEnabled(mandatory);
        if (!mandatory) {
            unitPrice.setText("");
        }
    }

    @Override
    protected void save() {
        boolean mandatory = type.getSelectedItem() == FeeType.MANDATORY;
        context.fees.create(new FeeForm(name.getText(), (FeeType) type.getSelectedItem(), period.getText(),
                mandatory ? (FeeCalcBasis) basis.getSelectedItem() : null,
                mandatory ? unitPrice.getText() : "", dueDate.getText()));
    }
}
// <<< [S2-T02] kết thúc
