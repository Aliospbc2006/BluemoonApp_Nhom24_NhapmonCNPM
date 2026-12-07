package vn.bluemoon.ui;

import java.awt.Window;
import java.time.LocalDate;

import javax.swing.JComboBox;
import javax.swing.JTextField;

import vn.bluemoon.app.AppContext;
import vn.bluemoon.model.Gender;
import vn.bluemoon.model.MovementType;
import vn.bluemoon.model.Resident;
import vn.bluemoon.service.InputParsers;
import vn.bluemoon.service.MovementForm;
import vn.bluemoon.service.Permission;
import vn.bluemoon.service.ResidentForm;

/**
 * [S1-T23] Form thêm nhân khẩu (họ tên, ngày sinh, giới tính, quan hệ với chủ hộ, số CCCD tùy chọn).
 * [S1-T33] Cùng form dùng để sửa nhân khẩu.
 * [S1-T38] Chế độ "chuyển đến / sinh": thêm người mới kèm loại biến động, ngày hiệu lực, ghi chú.
 * Kiểm tra và lỗi theo trường do ResidentService / MovementService thực hiện ([S1-T24][S1-T34][S1-T39]).
 */
final class ResidentFormDialog extends FormDialog {

    // >>> [S1-T23][S1-T33][S1-T38] bắt đầu: các ô nhập nhân khẩu và khung form
    private final AppContext context;
    private final long householdId;
    private final Resident existing;
    private final boolean arrival;
    private final JTextField fullName = new JTextField(24);
    private final JTextField dateOfBirth = new JTextField(24);
    private final JComboBox<Gender> gender = new JComboBox<>(Gender.values());
    private final JTextField relation = new JTextField(24);
    private final JTextField idNumber = new JTextField(24);
    private JComboBox<MovementType> movementType;
    private JTextField effectiveDate;
    private JTextField note;

    /**
     * @param existing nhân khẩu cần sửa, hoặc null để thêm mới
     * @param arrival  true để thêm người mới bằng biến động chuyển đến / sinh
     */
    ResidentFormDialog(Window owner, AppContext context, long householdId, Resident existing, boolean arrival) {
        super(owner, existing != null ? "Sửa nhân khẩu" : arrival ? "Chuyển đến / sinh (thêm người mới)" : "Thêm nhân khẩu");
        this.context = context;
        this.householdId = householdId;
        this.existing = existing;
        this.arrival = arrival;

        form.addField("fullName", "Họ tên *", fullName);
        form.addField("dateOfBirth", "Ngày sinh (dd/MM/yyyy) *", dateOfBirth);
        gender.setSelectedIndex(-1);
        form.addField("gender", "Giới tính *", gender);
        form.addField("relationToOwner", "Quan hệ với chủ hộ *", relation);
        form.addField("idNumber", "Số CCCD/CMND (tùy chọn)", idNumber);
        // <<< [S1-T23][S1-T33][S1-T38] kết thúc
        // >>> [S1-T38] bắt đầu: thêm trường biến động khi chuyển đến / sinh
        if (arrival) {
            movementType = new JComboBox<>(new MovementType[] {MovementType.ARRIVE, MovementType.BIRTH});
            movementType.setSelectedIndex(-1);
            effectiveDate = new JTextField(24);
            note = new JTextField(24);
            form.addField("type", "Loại biến động *", movementType);
            form.addField("effectiveDate", "Ngày hiệu lực (dd/MM/yyyy) *", effectiveDate);
            form.addField("note", "Ghi chú", note);
            effectiveDate.setText(InputParsers.format(LocalDate.now(context.clock)));
        }
        // <<< [S1-T38] kết thúc
        // >>> [S1-T33] bắt đầu: điền sẵn dữ liệu khi sửa nhân khẩu
        if (existing != null) {
            fullName.setText(existing.fullName());
            dateOfBirth.setText(InputParsers.format(existing.dateOfBirth()));
            gender.setSelectedItem(existing.gender());
            relation.setText(existing.relationToOwner());
            // <<< [S1-T33] kết thúc
            // >>> [S3-T26] bắt đầu: dòng trong danh sách chỉ có số giấy tờ đã che, nên số lưu trữ lấy từ hồ sơ nhân khẩu (ResidentService.get), không từ dòng danh sách
            Resident profile = context.residents.get(existing.id());
            idNumber.setText(profile.idNumber() == null ? "" : profile.idNumber());
            // <<< [S3-T26] kết thúc
            // >>> [S3-T27] bắt đầu: người không có quyền xem đầy đủ chỉ thấy bản che nên không sửa được ô số giấy tờ (service giữ nguyên số đang lưu)
            if (!context.session.requireLogin().can(Permission.ID_VIEW_FULL)) {
                idNumber.setEditable(false);
            }
            // <<< [S3-T27] kết thúc
            // >>> [S1-T33] bắt đầu: hết khối điền sẵn dữ liệu khi sửa
        }
        // <<< [S1-T33] kết thúc
        // >>> [S1-T23][S1-T33][S1-T38] bắt đầu: dựng nút Lưu / Hủy
        build("Lưu");
    }
    // <<< [S1-T23][S1-T33][S1-T38] kết thúc

    // >>> [S1-T24][S1-T34][S1-T39] bắt đầu: gọi service thêm, sửa hoặc chuyển đến / sinh
    @Override
    protected void save() {
        ResidentForm data = new ResidentForm(fullName.getText(), dateOfBirth.getText(), (Gender) gender.getSelectedItem(),
                relation.getText(), idNumber.getText());
        if (existing != null) {
            context.residents.update(existing.id(), data);  // [S1-T34] sửa
        } else if (arrival) {
            context.movements.recordArrival(householdId, data,  // [S1-T39] chuyển đến / sinh
                    new MovementForm((MovementType) movementType.getSelectedItem(), effectiveDate.getText(), note.getText()));
        } else {
            context.residents.add(householdId, data);  // [S1-T24] thêm
        }
    }
    // <<< [S1-T24][S1-T34][S1-T39] kết thúc
}
