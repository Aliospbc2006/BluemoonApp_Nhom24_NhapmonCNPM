package vn.bluemoon.ui;

import java.awt.Window;

import javax.swing.JPasswordField;

import vn.bluemoon.app.AppContext;

/**
 * [S1-T15] Form đổi mật khẩu: mật khẩu hiện tại, mật khẩu mới, xác nhận.
 * Kiểm tra và lỗi theo trường do [S1-T16] AuthService.changePassword thực hiện (AC-US03).
 */
final class ChangePasswordDialog extends FormDialog {

    // >>> [S1-T15] bắt đầu: form đổi mật khẩu: hiện tại, mới, xác nhận
    private final AppContext context;
    private final JPasswordField current = new JPasswordField(20);
    private final JPasswordField next = new JPasswordField(20);
    private final JPasswordField confirm = new JPasswordField(20);

    ChangePasswordDialog(Window owner, AppContext context) {
        super(owner, "Đổi mật khẩu");
        this.context = context;
        form.addField("currentPassword", "Mật khẩu hiện tại", current);
        form.addField("newPassword", "Mật khẩu mới", next);
        form.addField("confirmPassword", "Nhập lại mật khẩu mới", confirm);
        build("Đổi mật khẩu");
    }
    // <<< [S1-T15] kết thúc

    // >>> [S1-T16] bắt đầu: gọi AuthService.changePassword rồi xóa chữ trong ô mật khẩu
    @Override
    protected void save() {
        try {
            context.auth.changePassword(new String(current.getPassword()), new String(next.getPassword()),
                    new String(confirm.getPassword()));
        } finally {
            current.setText("");
            next.setText("");
            confirm.setText("");
        }
    }
    // <<< [S1-T16] kết thúc
}
