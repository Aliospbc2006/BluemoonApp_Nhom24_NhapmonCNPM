package vn.bluemoon.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Component;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

import vn.bluemoon.app.AppContext;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeBalance;
import vn.bluemoon.model.FeeType;
import vn.bluemoon.model.Receivable;
import vn.bluemoon.service.Money;
import vn.bluemoon.service.Permission;
import vn.bluemoon.service.Session;

// >>> [S2-T13][S2-T15] bắt đầu: màn hình Khoản phải thu: danh sách theo khoản thu, nút Sinh khoản phải thu (T13), nút Xem cách tính (T15)
/**
 * [S2-T13] Màn hình Khoản phải thu: chọn một khoản thu bắt buộc để xem số tiền phải đóng của từng hộ (diện tích và đơn giá ĐÃ LƯU lúc sinh,
 * quy tắc làm tròn, số tiền). Nút "Sinh khoản phải thu..." chỉ hiện với vai trò có quyền FEE_EDIT (việc chặn thật nằm ở ReceivableService).
 * [S2-T15] Nút "Xem cách tính" (hoặc bấm đúp một dòng) mở hộp thoại diễn giải; Thủ quỹ có quyền này để giải thích số tiền cho hộ.
 */
final class ReceivablePanel extends JPanel implements Reloadable {

    private final AppContext context;
    private final JComboBox<Fee> feeBox = new JComboBox<>();
    private final DefaultTableModel model;
    private final JTable table;
    private List<Receivable> rows = List.of();
    private boolean loading;

    ReceivablePanel(AppContext context) {
        super(new BorderLayout());
        this.context = context;

        feeBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected,
                                                          boolean focus) {
                String text = value instanceof Fee f ? f.name() + " - kỳ " + f.period() + (f.isActive() ? "" : " (đã ngừng áp dụng)") : "";
                return super.getListCellRendererComponent(list, text, index, selected, focus);
            }
        });
        feeBox.addActionListener(e -> {
            if (!loading) {
                loadRows();
            }
        });
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Khoản thu:"));
        top.add(feeBox);
        add(top, BorderLayout.NORTH);

        model = new DefaultTableModel(new String[] {"Căn hộ", "Chủ hộ", "Diện tích đã lưu", "Đơn giá đã lưu", "Cách làm tròn",
            "Số tiền phải đóng"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        // <<< [S2-T13][S2-T15] kết thúc
        // >>> [S2-T24] bắt đầu: ba cột đã nộp, còn lại và trạng thái đóng phí (Chưa đóng / Đóng một phần / Đã đóng) bên cạnh số tiền phải đóng
        for (String column : new String[] {"Đã nộp", "Còn lại", "Trạng thái"}) {
            model.addColumn(column);
        }
        // <<< [S2-T24] kết thúc
        // >>> [S2-T13][S2-T15] bắt đầu: tiếp tục dựng bảng, nút Sinh khoản phải thu và Xem cách tính
        table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    explain();
                }
            }
        });
        add(new JScrollPane(table), BorderLayout.CENTER);

        Session session = context.session.requireLogin();
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        if (session.can(Permission.FEE_EDIT)) {
            JButton generate = new JButton("Sinh khoản phải thu...");
            generate.addActionListener(e -> generate());
            bottom.add(generate);
        }
        JButton explain = new JButton("Xem cách tính");
        explain.addActionListener(e -> explain());
        bottom.add(explain);
        JButton refresh = new JButton("Tải lại");
        refresh.addActionListener(e -> reload());
        bottom.add(refresh);
        add(bottom, BorderLayout.SOUTH);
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
            List<Fee> fees = context.fees.list(FeeType.MANDATORY, null);
            for (Fee fee : fees) {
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
        loadRows();
    }

    private void loadRows() {
        model.setRowCount(0);
        rows = List.of();
        if (!(feeBox.getSelectedItem() instanceof Fee fee)) {
            return;
        }
        try {
            rows = context.receivables.listByFee(fee.id());
        } catch (RuntimeException e) {
            Ui.showError(this, e);
        }
        for (Receivable r : rows) {
        // <<< [S2-T13][S2-T15] kết thúc
        // >>> [S3-T33] bắt đầu: cột "Cách làm tròn" hiện mô tả tiếng Việt thay cho mã nội bộ VND_HALF_UP (rà soát R-01)
            model.addRow(new Object[] {r.apartmentNumber(), r.ownerName(),
                r.areaM2() == null ? "-" : Money.formatNumber(r.areaM2()) + " m²", Money.format(r.unitPrice()),
                r.roundingRule().description(), Money.format(r.amountDue())});
        // <<< [S3-T33] kết thúc
        // >>> [S2-T13][S2-T15] bắt đầu: đóng vòng lặp điền bảng
        }
        // <<< [S2-T13][S2-T15] kết thúc
        // >>> [S2-T24] bắt đầu: điền số đã nộp, số còn lại và trạng thái của từng khoản phải thu (cùng nguồn tính với màn hình Thanh toán)
        try {
            Map<Long, FeeBalance> balances = context.payments.balancesOfFee(fee.id()).stream()
                    .filter(b -> b.receivableId() != null).collect(Collectors.toMap(FeeBalance::receivableId, b -> b));
            for (int i = 0; i < rows.size(); i++) {
                FeeBalance b = balances.get(rows.get(i).id());
                if (b != null) {
                    model.setValueAt(Money.format(b.paid()), i, 6);
                    model.setValueAt(Money.format(b.remaining()), i, 7);
                    model.setValueAt(b.status().toString(), i, 8);
                }
            }
        } catch (RuntimeException e) {
            Ui.showError(this, e);
        }
        // <<< [S2-T24] kết thúc
        // >>> [S2-T13][S2-T15] bắt đầu: tiếp tục (tạo khoản phải thu và diễn giải cách tính)
    }

    private void generate() {
        Long current = feeBox.getSelectedItem() instanceof Fee f ? f.id() : null;
        ReceivableGenerateDialog dialog = new ReceivableGenerateDialog(SwingUtilities.getWindowAncestor(this), context, current);
        dialog.setVisible(true);
        if (dialog.wasGenerated()) {
            reloadFees(dialog.selectedFeeId());
        }
    }

    private void explain() {
        int index = table.getSelectedRow();
        if (index < 0) {
            Ui.showInfo(this, "Vui lòng chọn một hộ trong danh sách.");
            return;
        }
        try {
            Receivable receivable = rows.get(table.convertRowIndexToModel(index));
            new ReceivableExplainDialog(SwingUtilities.getWindowAncestor(this), context.receivables.explain(receivable.id()))
                    .setVisible(true);
        } catch (RuntimeException e) {
            Ui.showError(this, e);
        }
    }
}
// <<< [S2-T13][S2-T15] kết thúc
