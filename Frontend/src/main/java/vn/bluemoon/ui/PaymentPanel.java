package vn.bluemoon.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.List;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

import vn.bluemoon.app.AppContext;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeBalance;
import vn.bluemoon.model.Payment;
import vn.bluemoon.service.InputParsers;
import vn.bluemoon.service.Money;
import vn.bluemoon.service.Permission;
import vn.bluemoon.service.RecordedPayment;
import vn.bluemoon.service.Session;

// >>> [S2-T18][S2-T24][S2-T26] bắt đầu: màn hình Thanh toán: số dư và trạng thái đóng phí từng hộ (Chưa đóng / Đóng một phần / Đã đóng), lịch sử thanh toán, nút Ghi nhận thanh toán
/**
 * [S2-T18] Màn hình Thanh toán: chọn một khoản thu để xem tình trạng đóng phí của từng hộ (phải đóng, đã nộp, còn lại, trạng thái) và lịch sử
 * thanh toán của hộ đang chọn (hoặc cả khoản thu nếu chưa chọn hộ). Nút "Ghi nhận thanh toán..." chỉ hiện với vai trò có PAYMENT_RECORD
 * (việc chặn thật nằm ở PaymentService); mở form chọn sẵn hộ / khoản thu đang chọn.
 * [S2-T24] Cột "Trạng thái" hiển thị "Đóng một phần" cùng số còn lại. [S2-T26] Khoản tự nguyện: chỉ liệt kê hộ đã đóng góp, không có số
 * phải đóng / còn lại / trạng thái ("Tự nguyện, không phải nợ").
 */
final class PaymentPanel extends JPanel implements Reloadable {

    private final AppContext context;
    private final JComboBox<Fee> feeBox = new JComboBox<>();
    private final DefaultTableModel balanceModel;
    private final JTable balanceTable;
    private final DefaultTableModel historyModel;
    private List<FeeBalance> balances = List.of();
    private boolean loading;

    PaymentPanel(AppContext context) {
        super(new BorderLayout());
        this.context = context;

        feeBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus) {
                String text = value instanceof Fee f ? f.name() + " - kỳ " + f.period() + " (" + f.type() + ")"
                        + (f.isActive() ? "" : " (đã ngừng áp dụng)") : "";
                return super.getListCellRendererComponent(list, text, index, selected, focus);
            }
        });
        feeBox.addActionListener(e -> {
            if (!loading) {
                loadBalances();
            }
        });
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Khoản thu:"));
        top.add(feeBox);
        add(top, BorderLayout.NORTH);

        balanceModel = readOnlyModel("Căn hộ", "Chủ hộ", "Phải đóng", "Đã nộp", "Còn lại", "Trạng thái");
        balanceTable = new JTable(balanceModel);
        balanceTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        balanceTable.setRowHeight(24);
        balanceTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadHistory();
            }
        });
// <<< [S2-T18][S2-T24][S2-T26] kết thúc
// >>> [S3-T33] bắt đầu: thống nhất tên cột "Người thu" (rà soát R-11)
        historyModel = readOnlyModel("Ngày nộp", "Căn hộ", "Số tiền", "Hình thức", "Người thu", "Tình trạng bản ghi");
// <<< [S3-T33] kết thúc
// >>> [S2-T18][S2-T24][S2-T26] bắt đầu: tiếp tục màn hình Thanh toán
        JTable historyTable = new JTable(historyModel);
        historyTable.setRowHeight(22);
        JPanel history = new JPanel(new BorderLayout());
        history.add(new JLabel("  Lịch sử thanh toán (của hộ đang chọn, hoặc cả khoản thu nếu chưa chọn hộ)"), BorderLayout.NORTH);
        history.add(new JScrollPane(historyTable), BorderLayout.CENTER);
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(balanceTable), history);
        split.setResizeWeight(0.55);
        add(split, BorderLayout.CENTER);

        Session session = context.session.requireLogin();
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        if (session.can(Permission.PAYMENT_RECORD)) {
            JButton record = new JButton("Ghi nhận thanh toán...");
            record.addActionListener(e -> record());
            bottom.add(record);
        }
        JButton refresh = new JButton("Tải lại");
        refresh.addActionListener(e -> reload());
        bottom.add(refresh);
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

    @Override
    public void reload() {
        Long keep = feeBox.getSelectedItem() instanceof Fee f ? f.id() : null;
        reloadFees(keep);
    }

    private void reloadFees(Long selectFeeId) {
        loading = true;
        try {
            feeBox.removeAllItems();
            for (Fee fee : context.fees.list(null, null)) {
                feeBox.addItem(fee);
                if (selectFeeId != null && fee.id() == selectFeeId) {
                    feeBox.setSelectedItem(fee);
                }
            }
        } catch (RuntimeException e) {
            Ui.showError(this, e);
        } finally {
            loading = false;
        }
        loadBalances();
    }

    private void loadBalances() {
        balanceModel.setRowCount(0);
        balances = List.of();
        if (feeBox.getSelectedItem() instanceof Fee fee) {
            try {
                balances = context.payments.balancesOfFee(fee.id());
            } catch (RuntimeException e) {
                Ui.showError(this, e);
            }
        }
        for (FeeBalance b : balances) {
            if (b.voluntary()) {
                balanceModel.addRow(new Object[] {b.apartmentNumber(), b.ownerName(), "-", Money.format(b.paid()), "-",
                    "Tự nguyện, không phải nợ"});
            } else {
                balanceModel.addRow(new Object[] {b.apartmentNumber(), b.ownerName(), Money.format(b.amountDue()),
                    Money.format(b.paid()), Money.format(b.remaining()), b.status().toString()});
            }
        }
        loadHistory();
    }

    private void loadHistory() {
        historyModel.setRowCount(0);
        if (!(feeBox.getSelectedItem() instanceof Fee fee)) {
            return;
        }
        FeeBalance selected = selectedBalance();
        try {
            List<Payment> payments = context.payments.history(selected == null ? null : selected.householdId(), fee.id());
            for (Payment p : payments) {
                historyModel.addRow(new Object[] {InputParsers.format(p.paidOn()), p.apartmentNumber(), Money.format(p.amount()),
                    p.method().toString(), p.recordedBy(), p.status().toString()});
            }
        } catch (RuntimeException e) {
            Ui.showError(this, e);
        }
    }

    private FeeBalance selectedBalance() {
        int index = balanceTable.getSelectedRow();
        return index < 0 ? null : balances.get(balanceTable.convertRowIndexToModel(index));
    }

    private void record() {
        FeeBalance selected = selectedBalance();
        Long feeId = feeBox.getSelectedItem() instanceof Fee f ? f.id() : null;
        PaymentFormDialog dialog = new PaymentFormDialog(SwingUtilities.getWindowAncestor(this), context,
                selected == null ? null : selected.householdId(), feeId);
        dialog.setVisible(true);
        if (dialog.wasSaved()) {
            RecordedPayment result = dialog.result();
            Ui.showInfo(this, summary(result));
            reloadFees(result.payment().feeId());
        }
    }

    /** Thông báo sau khi lưu: số tiền vừa ghi và số dư / trạng thái mới (khoản tự nguyện chỉ có tổng đã đóng góp). */
    private static String summary(RecordedPayment result) {
        FeeBalance b = result.balanceAfter();
        String head = "Đã ghi nhận " + Money.format(result.payment().amount()) + " của hộ " + result.payment().apartmentNumber()
                + " cho \"" + result.payment().feeName() + "\" kỳ " + result.payment().period() + ".";
        if (b.voluntary()) {
            return head + "\nĐây là đóng góp tự nguyện (không phải nợ). Tổng hộ đã đóng góp: " + Money.format(b.paid()) + ".";
        }
        return head + "\nPhải đóng " + Money.format(b.amountDue()) + ", đã nộp " + Money.format(b.paid()) + ", còn lại "
                + Money.format(b.remaining()) + ". Trạng thái: " + b.status() + ".";
    }
}
// <<< [S2-T18][S2-T24][S2-T26] kết thúc
