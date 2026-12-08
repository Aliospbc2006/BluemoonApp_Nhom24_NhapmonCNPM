package vn.bluemoon.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import vn.bluemoon.app.AppContext;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeBalance;
import vn.bluemoon.model.Payment;
import vn.bluemoon.model.PaymentRevision;
import vn.bluemoon.model.PaymentRevisionType;
import vn.bluemoon.service.InputParsers;
import vn.bluemoon.service.Money;
import vn.bluemoon.service.PaymentCorrection;
import vn.bluemoon.service.PaymentReceipt;
import vn.bluemoon.service.PaymentService;
import vn.bluemoon.service.Permission;
import vn.bluemoon.service.Session;

// >>> [S2-T31][S2-T35] bắt đầu: màn hình Lịch sử thanh toán: sửa, hủy (kèm lý do), xem lịch sử thay đổi, xem / in biên lai; thanh toán đã hủy hiển thị rõ
/**
 * [S2-T31] Màn hình Lịch sử thanh toán (US-26): liệt kê MỌI thanh toán kể cả đã hủy (làm mờ, cột Tình trạng "Đã hủy", cột Ghi chú nêu lý do hủy).
 * Các nút "Sửa...", "Hủy thanh toán...", "Biên lai..." chỉ hiện với vai trò có PAYMENT_RECORD (việc chặn thật nằm ở PaymentService); "Lịch sử thay
 * đổi..." cho thấy giá trị cũ, lý do, người thao tác, thời điểm (AC-US26-02). Sau mỗi thao tác báo trạng thái đóng phí được tính lại
 * (AC-US26-04). [S2-T35] "Biên lai..." mở hộp thoại xem trước và in; biên lai thanh toán đã hủy mang dấu ĐÃ HỦY.
 */
final class PaymentHistoryPanel extends JPanel implements Reloadable {

    private static final String ALL_FEES = "Tất cả khoản thu";
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm");
    private static final Color CANCELLED_COLOR = new Color(0x888888);

    private final AppContext context;
    private final JComboBox<Object> feeBox = new JComboBox<>();
    private final JTextField apartmentFilter = new JTextField(8);
    private final DefaultTableModel model;
    private final JTable table;
    private List<Payment> shown = List.of();
    private Map<Long, List<PaymentRevision>> revisionsByPayment = Map.of();
    private boolean loading;

    PaymentHistoryPanel(AppContext context) {
        super(new BorderLayout());
        this.context = context;

        feeBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus) {
                String text = value instanceof Fee f ? f.name() + " - kỳ " + f.period() : String.valueOf(value);
                return super.getListCellRendererComponent(list, text, index, selected, focus);
            }
        });
        feeBox.addActionListener(e -> {
            if (!loading) {
                loadPayments();
            }
        });
        JButton search = new JButton("Tìm");
        search.addActionListener(e -> loadPayments());
        apartmentFilter.addActionListener(e -> loadPayments());
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Khoản thu:"));
        top.add(feeBox);
        top.add(new JLabel("Căn hộ:"));
        top.add(apartmentFilter);
        top.add(search);
        add(top, BorderLayout.NORTH);

// <<< [S2-T31][S2-T35] kết thúc
// >>> [S3-T33] bắt đầu: thống nhất tên cột "Người thu" (rà soát R-11)
        model = new DefaultTableModel(new String[] {"Mã", "Ngày nộp", "Căn hộ", "Khoản thu", "Kỳ", "Số tiền", "Hình thức", "Người thu",
            "Tình trạng", "Ghi chú sửa / hủy"}, 0) {
// <<< [S3-T33] kết thúc
// >>> [S2-T31][S2-T35] bắt đầu: tiếp tục màn hình Lịch sử thanh toán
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
                boolean cancelled = index >= 0 && index < shown.size() && !shown.get(index).isActive();
                c.setForeground(selected ? t.getSelectionForeground() : cancelled ? CANCELLED_COLOR : t.getForeground());
                c.setFont(cancelled ? t.getFont().deriveFont(Font.ITALIC) : t.getFont());
                return c;
            }
        });
        add(new JScrollPane(table), BorderLayout.CENTER);

        Session session = context.session.requireLogin();
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        if (session.can(Permission.PAYMENT_RECORD)) {
            JButton edit = new JButton("Sửa...");
            edit.addActionListener(e -> edit());
            bottom.add(edit);
            JButton cancel = new JButton("Hủy thanh toán...");
            cancel.addActionListener(e -> cancel());
            bottom.add(cancel);
            JButton receipt = new JButton("Biên lai...");
            receipt.addActionListener(e -> receipt());
            bottom.add(receipt);
        }
        JButton revisions = new JButton("Lịch sử thay đổi...");
        revisions.addActionListener(e -> showRevisions());
        bottom.add(revisions);
        JButton refresh = new JButton("Tải lại");
        refresh.addActionListener(e -> reload());
        bottom.add(refresh);
        add(bottom, BorderLayout.SOUTH);
    }

    @Override
    public void reload() {
        Long keep = feeBox.getSelectedItem() instanceof Fee f ? f.id() : null;
        loading = true;
        try {
            feeBox.removeAllItems();
            feeBox.addItem(ALL_FEES);
            for (Fee fee : context.fees.list(null, null)) {
                feeBox.addItem(fee);
                if (keep != null && fee.id() == keep) {
                    feeBox.setSelectedItem(fee);
                }
            }
        } catch (RuntimeException e) {
            Ui.showError(this, e);
        } finally {
            loading = false;
        }
        loadPayments();
    }

    private void loadPayments() {
        model.setRowCount(0);
        shown = List.of();
        Long feeId = feeBox.getSelectedItem() instanceof Fee f ? f.id() : null;
        String apartment = apartmentFilter.getText().trim().toLowerCase(Locale.ROOT);
        try {
            Map<Long, List<PaymentRevision>> grouped = new LinkedHashMap<>();
            for (PaymentRevision r : context.payments.revisions(null, feeId)) {
                grouped.computeIfAbsent(r.paymentId(), k -> new ArrayList<>()).add(r);
            }
            revisionsByPayment = grouped;
            List<Payment> rows = new ArrayList<>();
            for (Payment p : context.payments.history(null, feeId)) {
                if (apartment.isEmpty() || p.apartmentNumber().toLowerCase(Locale.ROOT).contains(apartment)) {
                    rows.add(p);
                }
            }
            shown = rows;
        } catch (RuntimeException e) {
            Ui.showError(this, e);
        }
        for (Payment p : shown) {
            model.addRow(new Object[] {p.id(), InputParsers.format(p.paidOn()), p.apartmentNumber(), p.feeName(), p.period(),
                Money.format(p.amount()), p.method().toString(), p.recordedBy(), p.status().toString(), note(p)});
        }
    }

    /** Ghi chú cạnh mỗi dòng: lý do hủy (nếu đã hủy) hoặc số lần đã sửa. */
    private String note(Payment p) {
        List<PaymentRevision> list = revisionsByPayment.getOrDefault(p.id(), List.of());
        if (!p.isActive()) {
            return list.stream().filter(r -> r.type() == PaymentRevisionType.CANCEL).reduce((a, b) -> b)
                    .map(r -> "Hủy: " + r.reason() + " (" + r.changedBy() + ", " + TIME.format(r.changedAt()) + ")").orElse("Đã hủy");
        }
        long edits = list.stream().filter(r -> r.type() == PaymentRevisionType.EDIT).count();
        return edits == 0 ? "" : "Đã sửa " + edits + " lần";
    }

    private Payment selected() {
        int index = table.getSelectedRow();
        if (index < 0) {
            Ui.showInfo(this, "Hãy chọn một thanh toán trong danh sách.");
            return null;
        }
        return shown.get(table.convertRowIndexToModel(index));
    }

    private void edit() {
        Payment payment = selected();
        if (payment == null) {
            return;
        }
        if (!payment.isActive()) {
            Ui.showInfo(this, "Thanh toán này đã bị hủy nên không sửa được. Hãy ghi nhận thanh toán mới nếu cần.");
            return;
        }
        PaymentEditDialog dialog = new PaymentEditDialog(SwingUtilities.getWindowAncestor(this), context, payment);
        dialog.setVisible(true);
        if (dialog.wasSaved()) {
            Ui.showInfo(this, "Đã sửa thanh toán của hộ " + payment.apartmentNumber() + ". " + statusChange(dialog.result()));
            loadPayments();
        }
    }

    private void cancel() {
        Payment payment = selected();
        if (payment == null) {
            return;
        }
        if (!payment.isActive()) {
            Ui.showInfo(this, "Thanh toán này đã bị hủy từ trước.");
            return;
        }
        PaymentCancelDialog dialog = new PaymentCancelDialog(SwingUtilities.getWindowAncestor(this), context, payment);
        dialog.setVisible(true);
        if (dialog.wasSaved()) {
            Ui.showInfo(this, "Đã hủy thanh toán " + Money.format(payment.amount()) + " của hộ " + payment.apartmentNumber() + ". "
                    + statusChange(dialog.result()));
            loadPayments();
        }
    }

    /** Báo trạng thái đóng phí được tính lại (AC-US26-04); khoản tự nguyện chỉ có tổng đã đóng góp. */
    private static String statusChange(PaymentCorrection result) {
        FeeBalance before = result.balanceBefore();
        FeeBalance after = result.balanceAfter();
        if (after.voluntary()) {
            return "Tổng hộ đã đóng góp (không phải nợ): " + Money.format(before.paid()) + " -> " + Money.format(after.paid()) + ".";
        }
        return "Trạng thái đóng phí được tính lại: " + before.status() + " -> " + after.status() + " (đã nộp " + Money.format(after.paid())
                + ", còn lại " + Money.format(after.remaining()) + ").";
    }

    private void receipt() {
        Payment payment = selected();
        if (payment == null) {
            return;
        }
        try {
            PaymentReceipt receipt = context.payments.receipt(payment.id());
            new PaymentReceiptDialog(SwingUtilities.getWindowAncestor(this), receipt).setVisible(true);
        } catch (RuntimeException e) {
            Ui.showError(this, e);
        }
    }

    private void showRevisions() {
        Payment payment = selected();
        if (payment == null) {
            return;
        }
        try {
            List<PaymentRevision> list = context.payments.revisionsOf(payment.id());
            StringBuilder text = new StringBuilder("Thanh toán " + payment.apartmentNumber() + " - " + payment.feeName() + " kỳ "
                    + payment.period() + " (hiện: " + Money.format(payment.amount()) + ", " + payment.status() + ")\n\n");
            if (list.isEmpty()) {
                text.append("Chưa có lần sửa hoặc hủy nào.");
            }
            for (PaymentRevision r : list) {
                text.append(TIME.format(r.changedAt())).append(" - ").append(r.changedBy()).append(": ")
                        .append(PaymentService.describeRevision(r)).append("\n    Lý do: ").append(r.reason()).append('\n');
            }
            JTextArea area = new JTextArea(text.toString(), 14, 56);
            area.setEditable(false);
            area.setLineWrap(true);
            area.setWrapStyleWord(true);
            JScrollPane pane = new JScrollPane(area);
            pane.setPreferredSize(new Dimension(560, 300));
            JOptionPane.showMessageDialog(this, pane, "Lịch sử thay đổi", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException e) {
            Ui.showError(this, e);
        }
    }
}
// <<< [S2-T31][S2-T35] kết thúc
