package vn.bluemoon.ui;

import java.awt.Window;

import javax.swing.JComboBox;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import vn.bluemoon.app.AppContext;
import vn.bluemoon.model.Role;

/** [S1-T46] Form tạo tài khoản và gán vai trò (chỉ Quản trị hệ thống). Kiểm tra do AccountService thực hiện. */
final class CreateAccountDialog extends FormDialog {

    private final AppContext context;
    private final JTextField username = new JTextField(24);
    private final JTextField fullName = new JTextField(24);
    private final JComboBox<Role> role = new JComboBox<>(Role.values());
    private final JPasswordField password = new JPasswordField(24);

    CreateAccountDialog(Window owner, AppContext context) {
        super(owner, "Thêm tài khoản");
        this.context = context;
        role.setSelectedIndex(-1);
        form.addField("username", "Tên đăng nhập *", username);
        form.addField("fullName", "Họ tên *", fullName);
        form.addField("role", "Vai trò *", role);
        form.addField("password", "Mật khẩu *", password);
        build("Tạo");
    }

    @Override
    protected void save() {
        try {
            context.accounts.create(username.getText(), fullName.getText(), (Role) role.getSelectedItem(),
                    new String(password.getPassword()));
        } finally {
            password.setText("");
        }
    }
}
