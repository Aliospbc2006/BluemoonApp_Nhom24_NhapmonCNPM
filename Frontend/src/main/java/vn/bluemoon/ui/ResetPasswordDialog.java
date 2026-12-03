package vn.bluemoon.ui;

import java.awt.Window;

import javax.swing.JPasswordField;

import vn.bluemoon.app.AppContext;
import vn.bluemoon.model.AccountSummary;

// >>> [S2-T39] bắt đầu: form quản trị viên đặt mật khẩu tạm thời mới cho người quên mật khẩu
/**
 * [S2-T39] Form đặt lại mật khẩu: mật khẩu tạm thời mới và xác nhận (không hỏi mật khẩu cũ, quản trị viên không biết mật khẩu cũ).
 * Kiểm tra độ mạnh và lỗi theo trường do {@code AccountService.resetPassword} thực hiện.
 */
final class ResetPasswordDialog extends FormDialog {

    private final AppContext context;
    private final AccountSummary account;
    private final JPasswordField next = new JPasswordField(20);
    private final JPasswordField confirm = new JPasswordField(20);

    ResetPasswordDialog(Window owner, AppContext context, AccountSummary account) {
        super(owner, "Đặt lại mật khẩu cho " + account.username());
        this.context = context;
        this.account = account;
        form.addField("password", "Mật khẩu tạm thời mới *", next);
        form.addField("confirmPassword", "Nhập lại mật khẩu *", confirm);
        build("Đặt mật khẩu");
    }

    @Override
    protected void save() {
        try {
            context.accounts.resetPassword(account.id(), new String(next.getPassword()), new String(confirm.getPassword()));
        } finally {
            next.setText("");
            confirm.setText("");
        }
    }
}
// <<< [S2-T39] kết thúc
