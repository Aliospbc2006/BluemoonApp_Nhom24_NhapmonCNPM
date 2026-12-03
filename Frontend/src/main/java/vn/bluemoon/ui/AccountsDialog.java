package vn.bluemoon.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

import vn.bluemoon.app.AppContext;
import vn.bluemoon.model.AccountDetail;
import vn.bluemoon.model.AccountStatus;
import vn.bluemoon.model.AccountSummary;
import vn.bluemoon.model.Role;

/**
 * [S1-T46] Quản lý tài khoản: xem danh sách, thêm tài khoản, gán vai trò (AC-US05).
 * Vai trò mới có hiệu lực ở lần đăng nhập sau của tài khoản đó.
 */
final class AccountsDialog extends JDialog {

    private final AppContext context;
    private final DefaultTableModel model = new DefaultTableModel(new String[] {"Tên đăng nhập", "Họ tên", "Vai trò"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private List<AccountSummary> rows = List.of();

    AccountsDialog(Window owner, AppContext context) {
        super(owner, "Quản lý tài khoản", ModalityType.APPLICATION_MODAL);
        this.context = context;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        // >>> [S2-T37] bắt đầu: thêm cột Trạng thái vào bảng tài khoản (cột Sprint 1 giữ nguyên)
        model.addColumn("Trạng thái");
        // <<< [S2-T37] kết thúc

        JButton add = new JButton("Thêm tài khoản");
        add.addActionListener(e -> {
            CreateAccountDialog dialog = new CreateAccountDialog(this, context);
            dialog.setVisible(true);
            if (dialog.wasSaved()) {
                reload();
            }
        });
        JButton changeRole = new JButton("Đổi vai trò");
        changeRole.addActionListener(e -> changeRole());
        JButton close = new JButton("Đóng");
        close.addActionListener(e -> dispose());
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bottom.add(add);
        bottom.add(changeRole);
        // >>> [S2-T38][S2-T39] bắt đầu: nút Vô hiệu hóa, Kích hoạt lại, Đặt lại mật khẩu
        JButton deactivate = new JButton("Vô hiệu hóa");
        deactivate.addActionListener(e -> deactivateSelected());
        JButton reactivate = new JButton("Kích hoạt lại");
        reactivate.addActionListener(e -> reactivateSelected());
        JButton resetPassword = new JButton("Đặt lại mật khẩu...");
        resetPassword.addActionListener(e -> resetPasswordOfSelected());
        bottom.add(deactivate);
        bottom.add(reactivate);
        bottom.add(resetPassword);
        // <<< [S2-T38][S2-T39] kết thúc
        bottom.add(close);

        getContentPane().add(new JScrollPane(table), BorderLayout.CENTER);
        getContentPane().add(bottom, BorderLayout.SOUTH);
        setSize(560, 360);
        setLocationRelativeTo(owner);
        reload();
    }

    private void reload() {
        try {
            rows = context.accounts.list();
        } catch (RuntimeException e) {
            rows = List.of();
            Ui.showError(this, e);
        }
        model.setRowCount(0);
        for (AccountSummary a : rows) {
            model.addRow(new Object[] {a.username(), a.fullName(), a.role().label()});
        }
        // >>> [S2-T37] bắt đầu: điền cột Trạng thái từ danh sách có trạng thái (khớp theo tên đăng nhập)
        try {
            Map<String, AccountStatus> status = context.accounts.listDetailed().stream()
                    .collect(Collectors.toMap(AccountDetail::username, AccountDetail::status));
            for (int i = 0; i < rows.size(); i++) {
                model.setValueAt(status.getOrDefault(rows.get(i).username(), AccountStatus.ACTIVE).label(), i, 3);
            }
        } catch (RuntimeException e) {
            Ui.showError(this, e);
        }
        // <<< [S2-T37] kết thúc
    }

    private void changeRole() {
        int index = table.getSelectedRow();
        if (index < 0) {
            Ui.showInfo(this, "Vui lòng chọn một tài khoản.");
            return;
        }
        AccountSummary account = rows.get(index);
        JComboBox<Role> choice = new JComboBox<>(Role.values());
        choice.setSelectedItem(account.role());
        int answer = JOptionPane.showConfirmDialog(this, choice, "Vai trò mới cho " + account.username(),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            context.accounts.assignRole(account.id(), (Role) choice.getSelectedItem());
            Ui.showInfo(this, "Đã đổi vai trò. Vai trò mới có hiệu lực ở lần đăng nhập sau của tài khoản này.");
            reload();
        } catch (RuntimeException e) {
            Ui.showError(this, e);
        }
    }

    // >>> [S2-T38][S2-T39] bắt đầu: vô hiệu hóa (không xóa), kích hoạt lại, đặt lại mật khẩu cho tài khoản đang chọn
    private AccountSummary selectedAccount() {
        int index = table.getSelectedRow();
        if (index < 0) {
            Ui.showInfo(this, "Vui lòng chọn một tài khoản.");
            return null;
        }
        return rows.get(index);
    }

    private void deactivateSelected() {
        AccountSummary account = selectedAccount();
        if (account == null) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "Vô hiệu hóa tài khoản " + account.username() + "?\nNgười này sẽ không đăng nhập được nữa; tài khoản và lịch sử vẫn được giữ lại và có thể kích hoạt lại.",
                "Vô hiệu hóa tài khoản", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            context.accounts.deactivate(account.id());
            reload();
        } catch (RuntimeException e) {
            Ui.showError(this, e);
        }
    }

    private void reactivateSelected() {
        AccountSummary account = selectedAccount();
        if (account == null) {
            return;
        }
        try {
            context.accounts.reactivate(account.id());
            reload();
        } catch (RuntimeException e) {
            Ui.showError(this, e);
        }
    }

    private void resetPasswordOfSelected() {
        AccountSummary account = selectedAccount();
        if (account == null) {
            return;
        }
        ResetPasswordDialog dialog = new ResetPasswordDialog(this, context, account);
        dialog.setVisible(true);
        if (dialog.wasSaved()) {
            Ui.showInfo(this, "Đã đặt mật khẩu mới cho " + account.username() + ". Hãy báo mật khẩu tạm thời này cho người dùng qua kênh an toàn "
                    + "và nhắc họ đổi lại ở menu Hệ thống > Đổi mật khẩu. Mật khẩu cũ không còn dùng được.");
        }
    }
    // <<< [S2-T38][S2-T39] kết thúc
}
