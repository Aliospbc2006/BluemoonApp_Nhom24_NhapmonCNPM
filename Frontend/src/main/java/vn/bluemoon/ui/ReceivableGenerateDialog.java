package vn.bluemoon.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

import vn.bluemoon.app.AppContext;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeCalcBasis;
import vn.bluemoon.model.FeeType;
import vn.bluemoon.service.InputParsers;
import vn.bluemoon.service.Money;
import vn.bluemoon.service.ReceivableCalculator;
import vn.bluemoon.service.ReceivableGeneration;

// >>> [S2-T13] bắt đầu: màn hình sinh khoản phải thu cho một khoản thu, liệt kê các hộ có diện tích không hợp lệ
/**
 * [S2-T13] Hộp thoại sinh khoản phải thu: chọn một khoản thu đang áp dụng (kỳ lấy từ chính khoản thu, chỉ hiển thị, không nhập riêng),
 * bấm "Sinh khoản phải thu". Kết quả hiện ngay trong hộp thoại: số khoản tạo mới, số hộ đã tồn tại (không tạo trùng) và CẢNH BÁO liệt kê
 * các hộ bị bỏ qua vì diện tích thiếu / bằng 0 để sửa lại. Tính toán, chống trùng và quyền (FEE_EDIT) do ReceivableService thực hiện.
 */
final class ReceivableGenerateDialog extends JDialog {

    private final AppContext context;
    private final JComboBox<Fee> feeBox = new JComboBox<>();
    private final JLabel periodLabel = new JLabel();
    private final JLabel priceLabel = new JLabel();
    private final JTextArea result = new JTextArea(10, 54);
    private final JButton generate = new JButton("Sinh khoản phải thu");
    private boolean generated;

    ReceivableGenerateDialog(Window owner, AppContext context, Long preselectedFeeId) {
        super(owner, "Sinh khoản phải thu", ModalityType.APPLICATION_MODAL);
        this.context = context;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        List<Fee> fees = List.of();
        try {
            fees = context.fees.listSelectable().stream().filter(f -> f.type() == FeeType.MANDATORY).toList();
        } catch (RuntimeException e) {
            Ui.showError(this, e);
        }
        for (Fee fee : fees) {
            feeBox.addItem(fee);
            if (preselectedFeeId != null && fee.id() == preselectedFeeId) {
                feeBox.setSelectedItem(fee);
            }
        }
        feeBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list, Object value, int index,
                                                                   boolean selected, boolean focus) {
                String text = value instanceof Fee f ? f.name() + " - kỳ " + f.period() : "";
                return super.getListCellRendererComponent(list, text, index, selected, focus);
            }
        });
        feeBox.addActionListener(e -> showSelectedFee());

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 6));
        form.setBorder(BorderFactory.createEmptyBorder(12, 12, 6, 12));
        form.add(new JLabel("Khoản thu *"));
        form.add(feeBox);
        form.add(new JLabel("Kỳ / đợt thu (lấy từ khoản thu)"));
        form.add(periodLabel);
        form.add(new JLabel("Đơn giá hiện hành"));
        form.add(priceLabel);
// <<< [S2-T13] kết thúc
// >>> [S3-T33] bắt đầu: nhãn không còn chữ nội bộ "chờ PO chốt" (rà soát R-03)
        form.add(new JLabel("Quy tắc làm tròn (mặc định)"));
// <<< [S3-T33] kết thúc
// >>> [S2-T13] bắt đầu: tiếp tục dựng hộp thoại sinh khoản phải thu
        form.add(new JLabel(ReceivableCalculator.DEFAULT_ROUNDING.description()));

        result.setEditable(false);
        result.setLineWrap(true);
        result.setWrapStyleWord(true);
        result.setText("Chọn khoản thu rồi bấm \"Sinh khoản phải thu\". Hộ đã có khoản phải thu của khoản thu và kỳ này sẽ được giữ nguyên;"
                + " hộ chưa có diện tích hoặc diện tích bằng 0 sẽ bị bỏ qua và liệt kê ở đây để sửa lại.");

        JButton close = new JButton("Đóng");
        close.addActionListener(e -> dispose());
        generate.addActionListener(e -> doGenerate());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(close);
        buttons.add(generate);

        getContentPane().add(form, BorderLayout.NORTH);
        getContentPane().add(new JScrollPane(result), BorderLayout.CENTER);
        getContentPane().add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(generate);
        showSelectedFee();
        generate.setEnabled(feeBox.getItemCount() > 0);
        if (feeBox.getItemCount() == 0) {
            result.setText("Chưa có khoản thu bắt buộc nào đang áp dụng. Hãy tạo khoản thu ở màn hình Khoản thu trước.");
        }
        pack();
        setLocationRelativeTo(owner);
    }

    private void showSelectedFee() {
        if (feeBox.getSelectedItem() instanceof Fee fee) {
            periodLabel.setText(fee.period() + " (hạn nộp " + InputParsers.format(fee.dueDate()) + ")");
            priceLabel.setText(Money.format(fee.unitPrice()) + (fee.calcBasis() == FeeCalcBasis.PER_M2 ? " / m²" : " / hộ"));
        } else {
            periodLabel.setText("");
            priceLabel.setText("");
        }
    }

    private void doGenerate() {
        if (!(feeBox.getSelectedItem() instanceof Fee fee)) {
            return;
        }
        try {
            ReceivableGeneration generation = context.receivables.generate(fee.id());
            generated = true;
            result.setText(generation.message());
            result.setCaretPosition(0);
        } catch (RuntimeException e) {
            Ui.showError(this, e);
        }
    }

    /** Đã có ít nhất một lần sinh thành công (để màn hình danh sách tải lại). */
    boolean wasGenerated() {
        return generated;
    }

    /** Mã khoản thu đang chọn (để màn hình danh sách hiển thị đúng khoản vừa sinh), null nếu chưa chọn. */
    Long selectedFeeId() {
        return feeBox.getSelectedItem() instanceof Fee fee ? fee.id() : null;
    }
}
// <<< [S2-T13] kết thúc
