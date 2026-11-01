package vn.bluemoon.ui;

import java.awt.Window;

import javax.swing.JTextField;

import vn.bluemoon.app.AppContext;
import vn.bluemoon.model.Household;
import vn.bluemoon.service.HouseholdForm;

/**
 * [S1-T19] Form thêm hộ gia đình (số căn hộ, chủ hộ, diện tích, liên hệ).
 * [S1-T30] Cùng form dùng để sửa hộ (truyền hộ hiện có để điền sẵn).
 * Kiểm tra, trùng căn hộ và lỗi theo trường do HouseholdService thực hiện ([S1-T20][S1-T31]).
 */
final class HouseholdFormDialog extends FormDialog {

    // >>> [S1-T19][S1-T30] bắt đầu: các ô nhập và khung form hộ gia đình
    private final AppContext context;
    private final Household existing;
    private final JTextField apartment = new JTextField(24);
    private final JTextField owner = new JTextField(24);
    private final JTextField area = new JTextField(24);
    private final JTextField contact = new JTextField(24);

    /** @param existing hộ cần sửa, hoặc null để thêm mới */
    HouseholdFormDialog(Window owner, AppContext context, Household existing) {
        super(owner, existing == null ? "Thêm hộ gia đình" : "Sửa hộ gia đình");
        this.context = context;
        this.existing = existing;
        form.addField("apartmentNumber", "Số căn hộ *", apartment);
        form.addField("ownerName", "Tên chủ hộ *", this.owner);
        form.addField("area", "Diện tích (m²) *", area);
        form.addField("contact", "Liên hệ (điện thoại) *", contact);
        // <<< [S1-T19][S1-T30] kết thúc
        // >>> [S1-T30] bắt đầu: điền sẵn dữ liệu khi sửa hộ
        if (existing != null) {
            apartment.setText(existing.apartmentNumber());
            this.owner.setText(existing.ownerName());
            area.setText(existing.areaM2().toPlainString());
            contact.setText(existing.contact());
        }
        // <<< [S1-T30] kết thúc
        // >>> [S1-T19][S1-T30] bắt đầu: dựng nút Lưu / Hủy
        build("Lưu");
    }
    // <<< [S1-T19][S1-T30] kết thúc

    // >>> [S1-T20][S1-T31] bắt đầu: gọi service thêm hoặc sửa hộ, lỗi hiện theo từng trường
    @Override
    protected void save() {
        HouseholdForm data = new HouseholdForm(apartment.getText(), owner.getText(), area.getText(), contact.getText());
        if (existing == null) {
            context.households.create(data);  // [S1-T20] thêm mới
        } else {
            context.households.update(existing.id(), data);  // [S1-T31] sửa
        }
    }
    // <<< [S1-T20][S1-T31] kết thúc
}
