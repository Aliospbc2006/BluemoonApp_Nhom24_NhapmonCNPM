package vn.bluemoon.ui;

import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.FlowLayout;
import java.awt.Window;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

import vn.bluemoon.service.ReceivableExplanation;

// >>> [S2-T15] bắt đầu: màn hình diễn giải cách tính khoản phải thu (diện tích x đơn giá = số tiền phải đóng)
/**
 * [S2-T15] Hộp thoại diễn giải cách tính của một khoản phải thu cho Thủ quỹ giải thích với hộ dân (US-20). Chỉ hiển thị chuỗi do
 * {@link ReceivableExplanation} sinh ra từ giá trị ĐÃ LƯU lúc sinh khoản phải thu, nên đổi đơn giá hay diện tích sau đó không làm đổi
 * nội dung hiển thị (AC-US20-02).
 */
final class ReceivableExplainDialog extends JDialog {

    ReceivableExplainDialog(Window owner, ReceivableExplanation explanation) {
        super(owner, "Cách tính số tiền phải đóng", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JLabel title = new JLabel(explanation.title());
        title.setFont(title.getFont().deriveFont(Font.BOLD, 16f));
        JLabel formula = new JLabel(explanation.formula());
        formula.setFont(formula.getFont().deriveFont(Font.BOLD, 14f));
        JPanel header = new JPanel(new BorderLayout(0, 6));
        header.setBorder(BorderFactory.createEmptyBorder(12, 12, 6, 12));
        header.add(title, BorderLayout.NORTH);
        header.add(formula, BorderLayout.CENTER);

        JTextArea details = new JTextArea(explanation.text());
        details.setEditable(false);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        details.setRows(9);
        details.setColumns(52);
        details.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));

        JButton close = new JButton("Đóng");
        close.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(close);

        getContentPane().add(header, BorderLayout.NORTH);
        getContentPane().add(new JScrollPane(details), BorderLayout.CENTER);
        getContentPane().add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(close);
        pack();
        setLocationRelativeTo(owner);
    }
}
// <<< [S2-T15] kết thúc
