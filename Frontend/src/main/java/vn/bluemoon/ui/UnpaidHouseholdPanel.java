package vn.bluemoon.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import vn.bluemoon.app.AppContext;
import vn.bluemoon.model.CollectionStatus;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeStatus;
import vn.bluemoon.model.FeeType;
import vn.bluemoon.service.Money;
import vn.bluemoon.service.UnpaidHouseholdList;
import vn.bluemoon.service.UnpaidHouseholdRow;

/**
 * [S3-T10] Màn hình "Hộ chưa đóng" (US-31): chọn khoản thu và kỳ rồi xem các hộ còn số tiền lớn hơn 0 kèm số tiền đó (AC-US31-01); hộ đã đóng đủ không có mặt
 * (AC-US31-02); khoản thu tự nguyện không có hộ nào, màn hình hiện thông báo (AC-US31-03). Tiền hiển thị bằng {@link Money#format}. Việc chặn quyền nằm ở
 * {@code UnpaidHouseholdService}; menu chỉ hiện với người có quyền xem hộ và khoản thu.
 */
final class UnpaidHouseholdPanel extends JPanel implements Reloadable {

    // >>> [S3-T10] bắt đầu: bộ lọc khoản thu và kỳ, bảng hộ chưa đóng, dòng tổng, tải lại từ UnpaidHouseholdService.list
    private static final Color PARTIAL_COLOR = new Color(0xB36B00);
    private static final Color UNPAID_COLOR = new Color(0xB00020);

    private final AppContext context;
    private final JComboBox<String> nameBox = new JComboBox<>();
    private final JComboBox<Fee> periodBox = new JComboBox<>();
    private final JLabel totals = new JLabel(" ");
    private final JLabel message = new JLabel(" ");
    private final DefaultTableModel model;
    private final JTable table;
    private List<Fee> allFees = List.of();
    private List<UnpaidHouseholdRow> rows = List.of();
    private boolean loading;

    UnpaidHouseholdPanel(AppContext context) {
        super(new BorderLayout());
        this.context = context;

        periodBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus) {
                String text = value instanceof Fee f ? f.period() + (f.type() == FeeType.VOLUNTARY ? " (tự nguyện)" : "")
                        + (f.status() == FeeStatus.ACTIVE ? "" : " (đã ngừng áp dụng)") : "";
                return super.getListCellRendererComponent(list, text, index, selected, focus);
            }
        });
        nameBox.addActionListener(e -> {
            if (!loading) {
                fillPeriods();
                loadList();
            }
        });
        periodBox.addActionListener(e -> {
            if (!loading) {
                loadList();
            }
        });
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Khoản thu:"));
        top.add(nameBox);
        top.add(new JLabel("Kỳ:"));
        top.add(periodBox);
        add(top, BorderLayout.NORTH);

        model = new DefaultTableModel(new String[] {"Căn hộ", "Chủ hộ", "Phải đóng", "Đã nộp", "Còn lại", "Trạng thái"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        DefaultTableCellRenderer right = new DefaultTableCellRenderer();
        right.setHorizontalAlignment(SwingConstants.RIGHT);
        for (int column = 2; column <= 4; column++) {
            table.getColumnModel().getColumn(column).setCellRenderer(right);
        }
        table.getColumnModel().getColumn(5).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focus, int row, int column) {
                Component c = super.getTableCellRendererComponent(t, value, selected, focus, row, column);
                int index = row < 0 ? -1 : t.convertRowIndexToModel(row);
                if (!selected && index >= 0 && index < rows.size()) {
                    c.setForeground(rows.get(index).status() == CollectionStatus.PARTIAL ? PARTIAL_COLOR : UNPAID_COLOR);
                }
                return c;
            }
        });
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        totals.setBorder(BorderFactory.createEmptyBorder(6, 12, 2, 12));
        bottom.add(totals, BorderLayout.NORTH);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton refresh = new JButton("Tải lại");
        refresh.addActionListener(e -> reload());
        actions.add(refresh);
        actions.add(message);
        bottom.add(actions, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);
    }

    @Override
    public void reload() {
        Fee keep = periodBox.getSelectedItem() instanceof Fee f ? f : null;
        loading = true;
        try {
            allFees = context.fees.list(null, null);
            Set<String> names = new LinkedHashSet<>();
            for (Fee fee : allFees) {
                names.add(fee.name());
            }
            nameBox.removeAllItems();
            for (String name : names) {
                nameBox.addItem(name);
            }
            if (keep != null) {
                nameBox.setSelectedItem(keep.name());
            }
            fillPeriods();
            if (keep != null) {
                for (int i = 0; i < periodBox.getItemCount(); i++) {
                    if (periodBox.getItemAt(i).id() == keep.id()) {
                        periodBox.setSelectedIndex(i);
                    }
                }
            }
        } catch (RuntimeException e) {
            allFees = List.of();
            Ui.showError(this, e);
        } finally {
            loading = false;
        }
        loadList();
    }

    /** Các kỳ của khoản thu đang chọn (mỗi kỳ là một khoản thu riêng), kỳ nhập sau trước. */
    private void fillPeriods() {
        periodBox.removeAllItems();
        if (nameBox.getSelectedItem() instanceof String name) {
            List<Fee> sameName = new ArrayList<>(allFees.stream().filter(f -> f.name().equals(name)).toList());
            sameName.sort((a, b) -> Long.compare(b.id(), a.id()));
            for (Fee fee : sameName) {
                periodBox.addItem(fee);
            }
        }
    }

    private void loadList() {
        model.setRowCount(0);
        rows = List.of();
        totals.setText(" ");
        message.setText(" ");
        if (!(periodBox.getSelectedItem() instanceof Fee fee)) {
            message.setText("Chưa có khoản thu nào. Hãy tạo khoản thu ở màn hình Khoản thu.");
            return;
        }
        try {
            UnpaidHouseholdList list = context.unpaidHouseholds.list(fee.id());
            rows = list.rows();
            for (UnpaidHouseholdRow row : rows) {
                model.addRow(new Object[] {row.apartmentNumber(), row.ownerName(), Money.format(row.amountDue()), Money.format(row.paid()),
                    Money.format(row.remaining()), row.status().toString()});
            }
            totals.setText("<html>" + Ui.html(fee.name()) + " - kỳ " + Ui.html(fee.period()) + ": <b>" + rows.size() + "</b> hộ chưa đóng đủ, tổng còn lại <b>"
                    + Money.format(list.totalRemaining()) + "</b>.</html>");
            message.setText(list.isEmpty() ? list.emptyMessage() : "Có " + rows.size() + " hộ chưa đóng đủ.");
        } catch (RuntimeException e) {
            Ui.showError(this, e);
        }
    }
    // <<< [S3-T10] kết thúc
}
