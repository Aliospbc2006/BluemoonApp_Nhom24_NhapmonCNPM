package vn.bluemoon.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.Map;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;

import vn.bluemoon.service.ValidationException;

/**
 * [S1-T19][S1-T23][S1-T30][S1-T33][S1-T38][S1-T42] Khung hộp thoại nhập liệu dùng chung: nút Lưu/Hủy, lỗi theo trường.
 * Lớp con khai báo các trường trên {@link #form} rồi gọi {@link #build}, và cài {@link #save()} (gọi service).
 */
abstract class FormDialog extends JDialog {

    // >>> [S1-T19][S1-T23][S1-T30][S1-T33][S1-T38][S1-T42] bắt đầu: khung hộp thoại, nút Lưu / Hủy dùng chung cho mọi form
    protected final FormPanel form = new FormPanel();
    private boolean saved;

    FormDialog(Window owner, String title) {
        super(owner, title, ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
    }

    /** Gọi service để lưu. Ném ValidationException để hiển thị lỗi theo trường, các lỗi khác hiển thị hộp thoại. */
    protected abstract void save();

    protected final void build(String saveLabel) {
        JButton saveButton = new JButton(saveLabel);
        JButton cancelButton = new JButton("Hủy");
        saveButton.addActionListener(e -> onSave());
        cancelButton.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(cancelButton);
        buttons.add(saveButton);
        getRootPane().setDefaultButton(saveButton);
        getContentPane().add(form, BorderLayout.CENTER);
        getContentPane().add(buttons, BorderLayout.SOUTH);
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(getOwner());
    }
    // <<< [S1-T19][S1-T23][S1-T30][S1-T33][S1-T38][S1-T42] kết thúc

    // >>> [S1-T19][S1-T23][S1-T30][S1-T33][S1-T38][S1-T42] bắt đầu: xử lý Lưu: lỗi theo trường hiện cạnh ô, lỗi khác hiện hộp thoại
    private void onSave() {
        form.clearErrors();
        try {
            save();
            saved = true;
            dispose();
        } catch (ValidationException e) {
            Map<String, String> unmatched = form.showErrors(e.fieldErrors());
            if (!unmatched.isEmpty()) {
                Ui.showInfo(this, String.join("\n", unmatched.values()));
            }
        } catch (RuntimeException e) {
            Ui.showError(this, e);
        }
    }

    boolean wasSaved() {
        return saved;
    }
    // <<< [S1-T19][S1-T23][S1-T30][S1-T33][S1-T38][S1-T42] kết thúc
}
