package vn.bluemoon.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import vn.bluemoon.app.AppContext;
import vn.bluemoon.model.Payment;
import vn.bluemoon.service.HouseholdFeeOverviewService;
import vn.bluemoon.service.HouseholdPaymentRow;
import vn.bluemoon.service.InputParsers;
import vn.bluemoon.service.Money;

/**
 * [S3-T07] Danh sách lịch sử thanh toán của MỘT hộ (US-29, AC-US29-02, AC-US29-03): mỗi thanh toán hiển thị ngày nộp, số tiền và người thu;
 * thanh toán đã hủy vẫn có trong danh sách nhưng làm mờ, in nghiêng, cột Tình trạng "Đã hủy" và cột Ghi chú nêu lý do hủy. Chỉ xem, không sửa / hủy
 * ở đây (việc đó nằm ở màn hình Lịch sử thanh toán của Sprint 2). Quyền kiểm ở {@link HouseholdFeeOverviewService#paymentHistory}.
 */
final class HouseholdPaymentHistoryPanel extends JPanel implements Reloadable {

    // >>> [S3-T07] bắt đầu: bảng lịch sử thanh toán của hộ, thanh toán đã hủy làm mờ + nhãn "Đã hủy" + lý do hủy
    private static final Color CANCELLED_COLOR = new Color(0x888888);

    private final AppContext context;
    private final long householdId;
    private final JLabel message = new JLabel(" ");
    private final DefaultTableModel model;
    private final JTable table;
    private List<HouseholdPaymentRow> rows = List.of();

    HouseholdPaymentHistoryPanel(AppContext context, long householdId) {
        super(new BorderLayout());
        this.context = context;
        this.householdId = householdId;

        model = new DefaultTableModel(new String[] {"Ngày nộp", "Khoản thu", "Kỳ", "Số tiền", "Hình thức", "Người thu", "Tình trạng", "Ghi chú"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focus, int row, int column) {
                Component c = super.getTableCellRendererComponent(t, value, selected, focus, row, column);
                int index = row < 0 ? -1 : t.convertRowIndexToModel(row);
                boolean cancelled = index >= 0 && index < rows.size() && rows.get(index).cancelled();
                c.setForeground(selected ? t.getSelectionForeground() : cancelled ? CANCELLED_COLOR : t.getForeground());
                c.setFont(cancelled ? t.getFont().deriveFont(Font.ITALIC) : t.getFont());
                setHorizontalAlignment(column == 3 ? SwingConstants.RIGHT : SwingConstants.LEFT);
                return c;
            }
        });
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton refresh = new JButton("Tải lại");
        refresh.addActionListener(e -> reload());
        bottom.add(refresh);
        bottom.add(message);
        add(bottom, BorderLayout.SOUTH);
    }

    @Override
    public void reload() {
        model.setRowCount(0);
        rows = List.of();
        try {
            rows =context.householdFees.paymentHistory(householdId);
        } catch (RuntimeException e) {
            Ui.showError(this, e);
        }
        for (HouseholdPaymentRow row : rows) {
            Payment p = row.payment();
            model.addRow(new Object[] {InputParsers.format(p.paidOn()), p.feeName(), p.period(), Money.format(p.amount()),
                p.method().toString(), p.recordedBy(), row.statusLabel(), row.note()});
        }
        long cancelled = rows.stream().filter(HouseholdPaymentRow::cancelled).count();
        message.setText(rows.isEmpty() ? HouseholdFeeOverviewService.noPaymentMessage()
                : "Có " + rows.size() + " thanh toán" + (cancelled == 0 ? "." : ", trong đó " + cancelled + " đã hủy (không tính là đã đóng)."));
    }
    // <<< [S3-T07] kết thúc
}
