package vn.bluemoon.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

import vn.bluemoon.app.AppContext;
import vn.bluemoon.model.Household;
import vn.bluemoon.service.Money;
import vn.bluemoon.service.Permission;
import vn.bluemoon.service.Session;

/**
 * [S1-T04] Màn hình Hộ gia đình: tìm kiếm và danh sách hộ.
 * [S1-T19][S1-T30] Nút Thêm / Sửa mở form hộ gia đình. [S1-T27] Nút Chi tiết mở chi tiết hộ.
 * [S1-T48] Nút Thêm / Sửa chỉ hiện với vai trò có quyền HOUSEHOLD_EDIT (Thủ quỹ chỉ tìm và xem) (AC-US05).
 */
final class HouseholdPanel extends JPanel implements Reloadable {

    // >>> [S1-T04] bắt đầu: màn hình Hộ gia đình: ô tìm kiếm và bảng danh sách
    private final AppContext context;
    private final JTextField search = new JTextField(24);
    private final DefaultTableModel model;
    private final JTable table;
    private List<Household> rows = List.of();

    HouseholdPanel(AppContext context) {
        super(new BorderLayout());
        this.context = context;

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Tìm theo số căn hộ / chủ hộ:"));
        top.add(search);
        JButton searchButton = new JButton("Tìm");
        searchButton.addActionListener(e -> reload());
        search.addActionListener(e -> reload());
        top.add(searchButton);
        add(top, BorderLayout.NORTH);

        model = new DefaultTableModel(new String[] {"Số căn hộ", "Chủ hộ", "Diện tích (m²)", "Liên hệ"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        add(new JScrollPane(table), BorderLayout.CENTER);
        // <<< [S1-T04] kết thúc

        // >>> [S1-T48] bắt đầu: nút Thêm / Sửa chỉ hiện với quyền HOUSEHOLD_EDIT
        Session session = context.session.requireLogin();
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        if (session.can(Permission.HOUSEHOLD_EDIT)) {
            bottom.add(button("Thêm hộ", this::addHousehold));
            bottom.add(button("Sửa", this::editHousehold));
        }
        bottom.add(button("Chi tiết", this::showDetail));
        bottom.add(button("Tải lại", this::reload));
        add(bottom, BorderLayout.SOUTH);
    }
    // <<< [S1-T48] kết thúc

    // >>> [S1-T04] bắt đầu: tạo nút, tải lại danh sách theo từ khóa, lấy dòng đang chọn
    private static JButton button(String text, Runnable action) {
        JButton button = new JButton(text);
        button.addActionListener(e -> action.run());
        return button;
    }

    @Override
    public void reload() {
        try {
            rows = context.households.search(search.getText());
        } catch (RuntimeException e) {
            rows = List.of();
            Ui.showError(this, e);
        }
        model.setRowCount(0);
        for (Household h : rows) {
    // <<< [S1-T04] kết thúc
    // >>> [S3-T33] bắt đầu: diện tích viết dấu phẩy thập phân như các màn hình khác (rà soát R-09)
            model.addRow(new Object[] {h.apartmentNumber(), h.ownerName(), Money.formatNumber(h.areaM2()), h.contact()});
    // <<< [S3-T33] kết thúc
    // >>> [S1-T04] bắt đầu: tiếp tục tải lại danh sách
        }
    }

    private Household selected() {
        int index = table.getSelectedRow();
        if (index < 0) {
            Ui.showInfo(this, "Vui lòng chọn một hộ trong danh sách.");
            return null;
        }
        return rows.get(table.convertRowIndexToModel(index));
    }
    // <<< [S1-T04] kết thúc

    // >>> [S1-T19] bắt đầu: nút Thêm hộ mở form
    private void addHousehold() {
        FormDialog dialog = new HouseholdFormDialog(SwingUtilities.getWindowAncestor(this), context, null);
        dialog.setVisible(true);
        if (dialog.wasSaved()) {
            reload();
        }
    }
    // <<< [S1-T19] kết thúc

    // >>> [S1-T30] bắt đầu: nút Sửa mở form với hộ đã chọn
    private void editHousehold() {
        Household household = selected();
        if (household == null) {
            return;
        }
        FormDialog dialog = new HouseholdFormDialog(SwingUtilities.getWindowAncestor(this), context, household);
        dialog.setVisible(true);
        if (dialog.wasSaved()) {
            reload();
        }
    }
    // <<< [S1-T30] kết thúc

    // >>> [S1-T27] bắt đầu: nút Chi tiết mở màn hình chi tiết hộ
    private void showDetail() {
        Household household = selected();
        if (household == null) {
            return;
        }
        new HouseholdDetailDialog(SwingUtilities.getWindowAncestor(this), context, household.id()).setVisible(true);
        reload();
    }
    // <<< [S1-T27] kết thúc
}
