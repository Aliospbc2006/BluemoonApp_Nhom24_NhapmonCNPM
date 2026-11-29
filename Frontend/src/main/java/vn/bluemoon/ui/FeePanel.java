package vn.bluemoon.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

import vn.bluemoon.app.AppContext;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeCalcBasis;
import vn.bluemoon.model.FeeStatus;
import vn.bluemoon.model.FeeType;
import vn.bluemoon.service.InputParsers;
import vn.bluemoon.service.Money;
import vn.bluemoon.service.Permission;
import vn.bluemoon.service.Session;

// >>> [S2-T02][S2-T06] bắt đầu: màn hình Khoản thu: danh sách, tạo (T02), sửa / ngừng áp dụng / áp dụng lại / xóa (T06)
/**
 * [S2-T02] Màn hình Khoản thu thay cho chỗ giữ chỗ của Sprint 1: danh sách khoản thu (có lọc theo loại và trạng thái) và nút Thêm.
 * [S2-T06] Nút Sửa, Ngừng áp dụng, Áp dụng lại, Xóa. Các nút thay đổi chỉ hiện với vai trò có quyền FEE_EDIT (Thủ quỹ chỉ xem);
 * việc chặn thật nằm ở FeeService. Khoản thu đã ngừng áp dụng vẫn hiện trong danh sách (lịch sử) nhưng không được đưa ra để chọn.
 */
final class FeePanel extends JPanel implements Reloadable {

    private static final String ALL = "Tất cả";

    private final AppContext context;
    private final JComboBox<Object> typeFilter = new JComboBox<>();
    private final JComboBox<Object> statusFilter = new JComboBox<>();
    private final DefaultTableModel model;
    private final JTable table;
    private List<Fee> rows = List.of();

    FeePanel(AppContext context) {
        super(new BorderLayout());
        this.context = context;

        typeFilter.addItem(ALL);
        for (FeeType t : FeeType.values()) {
            typeFilter.addItem(t);
        }
        statusFilter.addItem(ALL);
        for (FeeStatus s : FeeStatus.values()) {
            statusFilter.addItem(s);
        }
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Loại:"));
        top.add(typeFilter);
        top.add(new JLabel("Trạng thái:"));
        top.add(statusFilter);
        typeFilter.addActionListener(e -> reload());
        statusFilter.addActionListener(e -> reload());
        add(top, BorderLayout.NORTH);

        model = new DefaultTableModel(new String[] {"Tên khoản thu", "Loại", "Kỳ / đợt thu", "Đơn giá / số tiền", "Hạn nộp",
            "Trạng thái"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        add(new JScrollPane(table), BorderLayout.CENTER);

        Session session = context.session.requireLogin();
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        if (session.can(Permission.FEE_EDIT)) {
            bottom.add(button("Thêm khoản thu", this::addFee));
            bottom.add(button("Sửa", this::editFee));
            bottom.add(button("Ngừng áp dụng", this::deactivateFee));
            bottom.add(button("Áp dụng lại", this::reactivateFee));
            bottom.add(button("Xóa", this::deleteFee));
        }
        bottom.add(button("Tải lại", this::reload));
        add(bottom, BorderLayout.SOUTH);
    }

    private static JButton button(String text, Runnable action) {
        JButton button = new JButton(text);
        button.addActionListener(e -> action.run());
        return button;
    }

    @Override
    public void reload() {
        FeeType type = typeFilter.getSelectedItem() instanceof FeeType t ? t : null;
        FeeStatus status = statusFilter.getSelectedItem() instanceof FeeStatus s ? s : null;
        try {
            rows = context.fees.list(type, status);
        } catch (RuntimeException e) {
            rows = List.of();
            Ui.showError(this, e);
        }
        model.setRowCount(0);
        for (Fee fee : rows) {
            model.addRow(new Object[] {fee.name(), fee.type(), fee.period(), amount(fee),
                InputParsers.format(fee.dueDate()), fee.status()});
        }
    }

    /** Khoản bắt buộc: đơn giá kèm đơn vị tính; khoản tự nguyện không có số tiền cố định. */
    private static String amount(Fee fee) {
        if (fee.unitPrice() == null) {
            return "Không cố định";
        }
        return Money.format(fee.unitPrice()) + (fee.calcBasis() == FeeCalcBasis.PER_M2 ? " / m²" : " / hộ");
    }

    private Fee selected() {
        int index = table.getSelectedRow();
        if (index < 0) {
            Ui.showInfo(this, "Vui lòng chọn một khoản thu trong danh sách.");
            return null;
        }
        return rows.get(table.convertRowIndexToModel(index));
    }

    private void addFee() {
        FormDialog dialog = new FeeFormDialog(SwingUtilities.getWindowAncestor(this), context);
        dialog.setVisible(true);
        if (dialog.wasSaved()) {
            reload();
        }
    }

    private void editFee() {
        Fee fee = selected();
        if (fee == null) {
            return;
        }
        FormDialog dialog = new FeeEditDialog(SwingUtilities.getWindowAncestor(this), context, fee);
        dialog.setVisible(true);
        if (dialog.wasSaved()) {
            reload();
        }
    }

    private void deactivateFee() {
        Fee fee = selected();
        if (fee == null) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "Ngừng áp dụng khoản thu \"" + fee.name() + "\" (" + fee.period() + ")?\n"
                        + "Khoản thu sẽ không còn được đưa ra để chọn nhưng vẫn nằm trong lịch sử và báo cáo.",
                "Ngừng áp dụng", JOptionPane.OK_CANCEL_OPTION);
        if (answer == JOptionPane.OK_OPTION) {
            run(() -> context.fees.deactivate(fee.id()));
        }
    }

    private void reactivateFee() {
        Fee fee = selected();
        if (fee != null) {
            run(() -> context.fees.reactivate(fee.id()));
        }
    }

    private void deleteFee() {
        Fee fee = selected();
        if (fee == null) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "Xóa khoản thu \"" + fee.name() + "\" (" + fee.period() + ")?\n"
                        + "Chỉ xóa được khoản thu chưa được sử dụng; khoản đã được sử dụng chỉ có thể ngừng áp dụng.",
                "Xóa khoản thu", JOptionPane.OK_CANCEL_OPTION);
        if (answer == JOptionPane.OK_OPTION) {
            run(() -> context.fees.delete(fee.id()));
        }
    }

    /** Chạy một thao tác thay đổi; lỗi (kể cả từ chối xóa khoản đã sử dụng) hiện hộp thoại bằng tiếng Việt. */
    private void run(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            Ui.showError(this, e);
        }
        reload();
    }
}
// <<< [S2-T02][S2-T06] kết thúc
