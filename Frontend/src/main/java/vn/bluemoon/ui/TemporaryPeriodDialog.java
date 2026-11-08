package vn.bluemoon.ui;

import java.awt.Window;

import javax.swing.JComboBox;
import javax.swing.JTextField;

import vn.bluemoon.app.AppContext;
import vn.bluemoon.model.PeriodType;
import vn.bluemoon.model.Resident;
import vn.bluemoon.service.TemporaryPeriodForm;

/**
 * [S1-T42] Form tạm trú / tạm vắng: loại, ngày bắt đầu, ngày kết thúc, lý do.
 * Kiểm tra (ngày kết thúc không trước ngày bắt đầu) và lưu do TemporaryPeriodService thực hiện ([S1-T43], AC-US14).
 */
final class TemporaryPeriodDialog extends FormDialog {

    // >>> [S1-T42] bắt đầu: form tạm trú / tạm vắng: loại, ngày bắt đầu, ngày kết thúc, lý do
    private final AppContext context;
    private final Resident resident;
    private final JComboBox<PeriodType> type = new JComboBox<>(PeriodType.values());
    private final JTextField start = new JTextField(24);
    private final JTextField end = new JTextField(24);
    private final JTextField reason = new JTextField(24);

    TemporaryPeriodDialog(Window owner, AppContext context, Resident resident) {
        super(owner, "Tạm trú / tạm vắng: " + resident.fullName());
        this.context = context;
        this.resident = resident;
        type.setSelectedIndex(-1);
        form.addField("type", "Loại *", type);
        form.addField("startDate", "Từ ngày (dd/MM/yyyy) *", start);
        form.addField("endDate", "Đến ngày (dd/MM/yyyy) *", end);
        form.addField("reason", "Lý do *", reason);
        build("Lưu");
    }
    // <<< [S1-T42] kết thúc

    // >>> [S1-T43] bắt đầu: gọi service lưu đợt tạm trú / tạm vắng
    @Override
    protected void save() {
        context.periods.record(resident.id(),
                new TemporaryPeriodForm((PeriodType) type.getSelectedItem(), start.getText(), end.getText(), reason.getText()));
    }
    // <<< [S1-T43] kết thúc
}
