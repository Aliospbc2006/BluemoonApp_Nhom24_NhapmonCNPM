package vn.bluemoon.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import vn.bluemoon.app.AppContext;

/**
 * [S1-T48] Màn hình Nhân khẩu: danh sách toàn bộ nhân khẩu, tìm theo họ tên hoặc số căn hộ.
 * Các nút thêm/sửa/biến động/tạm trú chỉ hiện với vai trò có quyền (xem {@link ResidentTablePanel}).
 */
final class ResidentPanel extends JPanel implements Reloadable {

    private final JTextField search = new JTextField(24);
    private final ResidentTablePanel table;

    ResidentPanel(AppContext context) {
        super(new BorderLayout());
        table = new ResidentTablePanel(context, () -> context.residents.listAll(search.getText()), null);
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Tìm theo họ tên / căn hộ:"));
        top.add(search);
        JButton searchButton = new JButton("Tìm");
        searchButton.addActionListener(e -> table.reload());
        search.addActionListener(e -> table.reload());
        top.add(searchButton);
        add(top, BorderLayout.NORTH);
        add(table, BorderLayout.CENTER);
    }

    @Override
    public void reload() {
        table.reload();
    }
}
