package vn.bluemoon.ui;

import java.awt.Window;
import java.time.LocalDate;

import javax.swing.JComboBox;
import javax.swing.JTextField;

import vn.bluemoon.app.AppContext;
import vn.bluemoon.model.MovementType;
import vn.bluemoon.model.Resident;
import vn.bluemoon.service.InputParsers;
import vn.bluemoon.service.MovementForm;

/**
 * [S1-T38] Form ghi biến động cho nhân khẩu đã có: loại, ngày hiệu lực (bắt buộc), ghi chú.
 * Lưu và cập nhật trạng thái theo ngày hiệu lực do MovementService thực hiện ([S1-T39], AC-US12).
 */
final class MovementDialog extends FormDialog {

    // >>> [S1-T38] bắt đầu: form ghi biến động: loại, ngày hiệu lực, ghi chú
    private final AppContext context;
    private final Resident resident;
    private final JComboBox<MovementType> type = new JComboBox<>(MovementType.values());
    private final JTextField effectiveDate = new JTextField(24);
    private final JTextField note = new JTextField(24);

    MovementDialog(Window owner, AppContext context, Resident resident) {
        super(owner, "Ghi biến động: " + resident.fullName());
        this.context = context;
        this.resident = resident;
        type.setSelectedIndex(-1);
        form.addField("type", "Loại biến động *", type);
        form.addField("effectiveDate", "Ngày hiệu lực (dd/MM/yyyy) *", effectiveDate);
        form.addField("note", "Ghi chú", note);
        effectiveDate.setText(InputParsers.format(LocalDate.now(context.clock)));
        build("Lưu");
    }
    // <<< [S1-T38] kết thúc

    // >>> [S1-T39] bắt đầu: gọi service ghi biến động
    @Override
    protected void save() {
        context.movements.record(resident.id(),
                new MovementForm((MovementType) type.getSelectedItem(), effectiveDate.getText(), note.getText()));
    }
    // <<< [S1-T39] kết thúc
}
