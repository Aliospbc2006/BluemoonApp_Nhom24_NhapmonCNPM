package vn.bluemoon.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import vn.bluemoon.app.AppContext;
import vn.bluemoon.model.FeeStatus;
import vn.bluemoon.service.CollectionFigures;
import vn.bluemoon.service.FeeCollectionStat;
import vn.bluemoon.service.FeeStatisticsService;
import vn.bluemoon.service.MonthCollectionStat;
import vn.bluemoon.service.Money;

/**
 * [S3-T13] Màn hình Thống kê thu phí dạng bảng (US-32, không biểu đồ): thẻ "Theo khoản thu và kỳ" và thẻ "Theo tháng", mỗi dòng có tổng phải thu, đã thu, còn lại và
 * số hộ đã đóng / đóng một phần / chưa đóng (AC-US32-01). Số đã thu chỉ cộng thanh toán còn hiệu lực (AC-US32-02). Kỳ chưa có dữ liệu hiện 0 đ, không báo lỗi
 * (AC-US32-03). Khoản tự nguyện chỉ có số đã thu. Tiền hiển thị bằng {@link Money#format}. Việc chặn quyền nằm ở {@code FeeStatisticsService}.
 */
final class FeeStatisticsPanel extends JPanel implements Reloadable {

    // >>> [S3-T13] bắt đầu: hai bảng thống kê (theo khoản thu và kỳ, theo tháng), dòng tổng, tải lại từ FeeStatisticsService
    private static final String NOT_APPLICABLE = "-";

    private final AppContext context;
    private final JLabel totals = new JLabel(" ");
    private final JLabel message = new JLabel(" ");
    private final DefaultTableModel feeModel = readOnlyModel("Khoản thu", "Kỳ", "Loại", "Phải thu", "Đã thu", "Còn lại", "Số hộ", "Đã đóng",
            "Đóng một phần", "Chưa đóng");
    private final DefaultTableModel monthModel = readOnlyModel("Tháng (kỳ)", "Số khoản thu", "Phải thu", "Đã thu", "Còn lại", "Số khoản phải thu",
            "Đã đóng", "Đóng một phần", "Chưa đóng");

    FeeStatisticsPanel(AppContext context) {
        super(new BorderLayout());
        this.context = context;

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Theo khoản thu và kỳ", new JScrollPane(table(feeModel, 3)));
        tabs.addTab("Theo tháng", new JScrollPane(table(monthModel, 1)));
        add(tabs, BorderLayout.CENTER);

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

    private static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    /** Bảng chỉ đọc; các cột từ {@code firstRight} đến cuối căn phải (số tiền và số đếm). */
    private static JTable table(DefaultTableModel model, int firstRight) {
        JTable table = new JTable(model);
        table.setRowHeight(24);
        DefaultTableCellRenderer right = new DefaultTableCellRenderer();
        right.setHorizontalAlignment(SwingConstants.RIGHT);
        for (int column = firstRight; column < model.getColumnCount(); column++) {
            table.getColumnModel().getColumn(column).setCellRenderer(right);
        }
        return table;
    }

    @Override
    public void reload() {
        feeModel.setRowCount(0);
        monthModel.setRowCount(0);
        totals.setText(" ");
        message.setText(" ");
        try {
            List<FeeCollectionStat> byFee = context.feeStatistics.byFee();
            for (FeeCollectionStat s : byFee) {
                CollectionFigures f = s.figures();
                String name = s.fee().name() + (s.fee().status() == FeeStatus.ACTIVE ? "" : " (đã ngừng áp dụng)");
                if (s.voluntary()) {
                    feeModel.addRow(new Object[] {name, s.fee().period(), "Tự nguyện", NOT_APPLICABLE, Money.format(f.totalCollected()),
                        NOT_APPLICABLE, f.contributionCount() + " hộ đóng góp", NOT_APPLICABLE, NOT_APPLICABLE, NOT_APPLICABLE});
                } else {
                    feeModel.addRow(new Object[] {name, s.fee().period(), "Bắt buộc", Money.format(f.totalDue()), Money.format(f.totalCollected()),
                        Money.format(f.totalRemaining()), f.receivableCount(), f.paidCount(), f.partialCount(), f.unpaidCount()});
                }
            }
            for (MonthCollectionStat m : FeeStatisticsService.monthsOf(byFee)) {  // Rà soát S3-T41 (O-7): bảng theo tháng và dòng tổng tính từ CÙNG danh sách byFee (một lần chụp số liệu)
                CollectionFigures f = m.figures();
                monthModel.addRow(new Object[] {m.label(), m.feeCount(), Money.format(f.totalDue()), Money.format(f.totalCollected()),
                    Money.format(f.totalRemaining()), f.receivableCount(), f.paidCount(), f.partialCount(), f.unpaidCount()});
            }
            CollectionFigures total = FeeStatisticsService.totalOf(byFee);
            totals.setText("<html>Tổng cộng: phải thu <b>" + Money.format(total.totalDue()) + "</b>, đã thu <b>" + Money.format(total.totalCollected())
                    + "</b> (trong đó đóng góp tự nguyện " + Money.format(total.voluntaryCollected()) + "), còn lại <b>"
                    + Money.format(total.totalRemaining()) + "</b>. Khoản phải thu: " + total.paidCount() + " đã đóng, " + total.partialCount()
                    + " đóng một phần, " + total.unpaidCount() + " chưa đóng.</html>");
            message.setText(byFee.isEmpty() ? "Chưa có khoản thu nào, mọi số liệu là 0 đ." : "Có " + byFee.size() + " khoản thu.");
        } catch (RuntimeException e) {
            Ui.showError(this, e);
        }
    }
    // <<< [S3-T13] kết thúc
}
