package vn.bluemoon.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import vn.bluemoon.app.AppContext;
import vn.bluemoon.model.FeeStatus;
import vn.bluemoon.service.ContributionReport;
import vn.bluemoon.service.ContributionRow;
import vn.bluemoon.service.ContributionSummary;
import vn.bluemoon.service.InputParsers;
import vn.bluemoon.service.Money;

/**
 * [S3-T17] Màn hình Thống kê đợt đóng góp tự nguyện (US-33): chọn một đợt, thấy tổng số tiền đã đóng góp và danh sách các hộ đã đóng góp cùng số tiền và ngày (AC-US33-01).
 * Hộ chưa đóng góp không có trong danh sách và không bị đánh dấu còn nợ (AC-US33-02). Số liệu chỉ cộng thanh toán còn hiệu lực. Tiền hiển thị bằng {@link Money#format}.
 * Menu chỉ hiện với quyền REPORT_VIEW; việc chặn thật nằm ở {@code ContributionStatisticsService}.
 */
final class ContributionStatisticsPanel extends JPanel implements Reloadable {

    // >>> [S3-T17] bắt đầu: ô chọn đợt, bảng các hộ đã đóng góp, dòng tổng và thông báo; tải lại từ ContributionStatisticsService
    private static final String NOT_DEBT_NOTE = "Hộ không có trong danh sách là hộ chưa đóng góp; đóng góp tự nguyện không phải là khoản nợ.";

    private final AppContext context;
    private final JComboBox<ContributionSummary> periodBox = new JComboBox<>();
    private final JLabel totals = new JLabel(" ");
    private final JLabel message = new JLabel(" ");
    private final DefaultTableModel model = new DefaultTableModel(new String[] {"Căn hộ", "Chủ hộ", "Số tiền đóng góp", "Số lần", "Ngày đóng góp"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private boolean loading;

    ContributionStatisticsPanel(AppContext context) {
        super(new BorderLayout());
        this.context = context;

        periodBox.setRenderer(new PeriodRenderer());
        periodBox.addActionListener(e -> {
            if (!loading) {
                showSelected();
            }
        });
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Đợt đóng góp:"));
        top.add(periodBox);
        JButton refresh = new JButton("Tải lại");
        refresh.addActionListener(e -> reload());
        top.add(refresh);
        add(top, BorderLayout.NORTH);

        JTable table = new JTable(model);
        table.setRowHeight(24);
        DefaultTableCellRenderer right = new DefaultTableCellRenderer();
        right.setHorizontalAlignment(SwingConstants.RIGHT);
        table.getColumnModel().getColumn(2).setCellRenderer(right);
        table.getColumnModel().getColumn(3).setCellRenderer(right);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        totals.setBorder(BorderFactory.createEmptyBorder(6, 12, 2, 12));
        message.setBorder(BorderFactory.createEmptyBorder(2, 12, 6, 12));
        bottom.add(totals, BorderLayout.NORTH);
        bottom.add(message, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);
    }

    /** Tải lại danh sách đợt (giữ đợt đang chọn nếu còn) rồi hiển thị đợt đang chọn. */
    @Override
    public void reload() {
        ContributionSummary previous = (ContributionSummary) periodBox.getSelectedItem();
        List<ContributionSummary> periods;
        try {
            periods = context.contributions.periods();
        } catch (RuntimeException e) {
            periods = List.of();
            Ui.showError(this, e);
        }
        loading = true;
        try {
            DefaultComboBoxModel<ContributionSummary> items = new DefaultComboBoxModel<>();
            ContributionSummary keep = null;
            for (ContributionSummary p : periods) {
                items.addElement(p);
                if (previous != null && p.fee().id() == previous.fee().id()) {
                    keep = p;
                }
            }
            periodBox.setModel(items);
            if (keep != null) {
                periodBox.setSelectedItem(keep);
            }
        } finally {
            loading = false;
        }
        showSelected();
    }

    private void showSelected() {
        model.setRowCount(0);
        ContributionSummary selected = (ContributionSummary) periodBox.getSelectedItem();
        if (selected == null) {
            totals.setText(" ");
            message.setText("Chưa có đợt đóng góp tự nguyện nào. Hãy tạo khoản thu loại tự nguyện ở màn hình Khoản thu.");
            return;
        }
        try {
            ContributionReport report = context.contributions.forFee(selected.fee().id());
            for (ContributionRow row : report.contributors()) {
                model.addRow(new Object[] {row.apartmentNumber(), row.ownerName(), Money.format(row.total()), row.paymentCount(), dateText(row)});
            }
            totals.setText("<html>Tổng số tiền đã đóng góp: <b>" + Money.format(report.total()) + "</b> từ <b>" + report.contributorCount() + "</b> hộ.</html>");
            message.setText(report.isEmpty() ? report.emptyMessage() : NOT_DEBT_NOTE);
        } catch (RuntimeException e) {
            totals.setText(" ");
            message.setText(" ");
            Ui.showError(this, e);
        }
    }

    /** Một lần đóng góp: ngày đó; nhiều lần: ngày gần nhất kèm khoảng ngày đầu tiên. */
    private static String dateText(ContributionRow row) {
        if (!row.hasMultiplePayments()) {
            return InputParsers.format(row.lastPaidOn());
        }
        return InputParsers.format(row.lastPaidOn()) + " (gần nhất; lần đầu " + InputParsers.format(row.firstPaidOn()) + ")";
    }

    /** Dòng trong ô chọn đợt: tên đợt, kỳ, tổng đã đóng góp. */
    private static final class PeriodRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus) {
            String text = "";
            if (value instanceof ContributionSummary s) {
                text = s.fee().name() + " - " + s.fee().period() + (s.fee().status() == FeeStatus.ACTIVE ? "" : " (đã ngừng áp dụng)")
                        + " - " + Money.format(s.total());
            }
            return super.getListCellRendererComponent(list, text, index, selected, focus);
        }
    }
    // <<< [S3-T17] kết thúc
}
