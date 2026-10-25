package vn.bluemoon.ui;

import java.awt.BorderLayout;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** [S1-T04] Màn hình chỗ giữ chỗ cho chức năng của sprint sau (Khoản thu, Tìm kiếm, Thống kê). */
final class PlaceholderPanel extends JPanel {

    PlaceholderPanel(String title, String note) {
        super(new BorderLayout());
        JLabel label = new JLabel("<html><div style='text-align:center'><h2>" + title + "</h2>" + note + "</div></html>",
                SwingConstants.CENTER);
        add(label, BorderLayout.CENTER);
    }
}
