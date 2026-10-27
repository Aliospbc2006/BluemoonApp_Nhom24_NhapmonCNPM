package vn.bluemoon.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * [S1-T19][S1-T23] Bố cục form: nhãn - ô nhập - dòng lỗi đỏ ngay dưới ô nhập.
 * Thông báo lỗi theo từng trường (AC-US06-03, AC-US10, AC-US03) được hiển thị bằng {@link #showErrors}.
 */
final class FormPanel extends JPanel {

    // >>> [S1-T19][S1-T23] bắt đầu: bố cục form: nhãn - ô nhập - dòng lỗi đỏ
    private final Map<String, JLabel> errorLabels = new HashMap<>();
    private int row;

    FormPanel() {
        super(new GridBagLayout());
        setBorder(BorderFactory.createEmptyBorder(12, 12, 4, 12));
    }

    <C extends JComponent> C addField(String key, String label, C field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.gridx = 0;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.insets = new Insets(8, 0, 0, 10);
        add(new JLabel(label), c);

        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(8, 0, 0, 0);
        add(field, c);

        JLabel error = new JLabel(" ");
        error.setForeground(new Color(0xB00020));
        error.setFont(error.getFont().deriveFont(Font.PLAIN, 11f));
        c.gridy = row + 1;
        c.insets = new Insets(0, 0, 0, 0);
        add(error, c);
        errorLabels.put(key, error);

        row += 2;
        return field;
    }
    // <<< [S1-T19][S1-T23] kết thúc

    // >>> [S1-T19][S1-T23] bắt đầu: xóa và hiện lỗi theo từng trường
    void clearErrors() {
        errorLabels.values().forEach(label -> label.setText(" "));
    }

    /** Hiển thị lỗi cạnh trường tương ứng; trả về các lỗi không có trường nào trên form để hiển thị chỗ khác. */
    Map<String, String> showErrors(Map<String, String> errors) {
        Map<String, String> unmatched = new LinkedHashMap<>();
        errors.forEach((key, message) -> {
            JLabel label = errorLabels.get(key);
            if (label == null) {
                unmatched.put(key, message);
            } else {
                label.setText("<html>" + Ui.html(message) + "</html>");
            }
        });
        return unmatched;
    }
    // <<< [S1-T19][S1-T23] kết thúc
}
