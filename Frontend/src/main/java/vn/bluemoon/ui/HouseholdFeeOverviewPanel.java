package vn.bluemoon.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.List;

import javax.swing.BorderFactory;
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
import vn.bluemoon.model.CollectionStatus;
import vn.bluemoon.service.HouseholdFeeLine;
import vn.bluemoon.service.HouseholdFeeOverview;
import vn.bluemoon.service.HouseholdFeeOverviewService;
import vn.bluemoon.service.Money;

/**
 * [S3-T06] Màn hình tổng quan khoản thu của MỘT hộ (US-29, AC-US29-01): mỗi khoản thu và kỳ hiển thị số tiền phải đóng, đã nộp, còn lại và
 * trạng thái (Đã đóng, Đóng một phần, Chưa đóng); khoản tự nguyện chỉ có số đã đóng góp. Thanh toán đã hủy không được tính là đã đóng:
 * cột Ghi chú nêu rõ (AC-US29-03). Tiền hiển thị bằng {@link Money#format}. Việc chặn quyền nằm ở {@link HouseholdFeeOverviewService}.
 */
final class HouseholdFeeOverviewPanel extends JPanel implements Reloadable {

    // >>> [S3-T06] bắt đầu: bảng tổng quan khoản thu của hộ, dòng tổng, tải lại từ HouseholdFeeOverviewService.overview
    private static final String NOT_APPLICABLE = "-";
    private static final Color PAID_COLOR = new Color(0x1B7A3A);
    private static final Color PARTIAL_COLOR = new Color(0xB36B00);
    private static final Color UNPAID_COLOR = new Color(0xB00020);

    private final AppContext context;
    private final long householdId;
    private final JLabel header = new JLabel(" ");
    private final JLabel totals = new JLabel(" ");
    private final JLabel message = new JLabel(" ");
    private final DefaultTableModel model;
    private final JTable table;
    private List<HouseholdFeeLine> lines = List.of();

    HouseholdFeeOverviewPanel(AppContext context, long householdId) {
        super(new BorderLayout());
        this.context = context;
        this.householdId = householdId;

        header.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        add(header, BorderLayout.NORTH);

        model = new DefaultTableModel(new String[] {"Khoản thu", "Kỳ", "Phải đóng", "Đã nộp", "Còn lại", "Trạng thái", "Ghi chú"}, 0) {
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
                if (!selected && index >= 0 && index < lines.size()) {
                    c.setForeground(statusColor(lines.get(index), t.getForeground()));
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

    private static Color statusColor(HouseholdFeeLine line, Color normal) {
        if (line.voluntary()) {
            return normal;
        }
        CollectionStatus status = line.balance().status();
        return status == CollectionStatus.PAID ? PAID_COLOR : status == CollectionStatus.PARTIAL ? PARTIAL_COLOR : UNPAID_COLOR;
    }

    @Override
    public void reload() {
        model.setRowCount(0);
        lines = List.of();
        try {
            HouseholdFeeOverview overview = context.householdFees.overview(householdId);
            lines = overview.lines();
            String apartment = overview.household().apartmentNumber();
            header.setText("<html><b>Căn hộ " + Ui.html(apartment) + "</b> &nbsp;|&nbsp; Chủ hộ: "
                    + Ui.html(overview.household().ownerName()) + "</html>");
            for (HouseholdFeeLine line : lines) {
                model.addRow(new Object[] {line.feeName(), line.period(),
                    line.voluntary() ? NOT_APPLICABLE : Money.format(line.amountDue()), Money.format(line.paid()),
                    line.voluntary() ? NOT_APPLICABLE : Money.format(line.remaining()), line.statusLabel(), line.cancelledNote()});
            }
            totals.setText("<html>Các khoản bắt buộc: phải đóng <b>" + Money.format(overview.totalDue()) + "</b>, đã nộp <b>"
                    + Money.format(overview.totalPaid()) + "</b>, còn lại <b>" + Money.format(overview.totalRemaining())
                    + "</b>. Đã đóng góp tự nguyện: " + Money.format(overview.totalVoluntary()) + ".</html>");
            message.setText(overview.isEmpty() ? HouseholdFeeOverviewService.noFeeMessage(apartment) : "Có " + lines.size() + " khoản thu.");
        } catch (RuntimeException e) {
            header.setText(" ");
            totals.setText(" ");
            message.setText(" ");
            Ui.showError(this, e);
        }
    }
    // <<< [S3-T06] kết thúc
}
