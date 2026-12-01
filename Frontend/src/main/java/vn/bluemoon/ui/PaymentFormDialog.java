package vn.bluemoon.ui;

import java.awt.Component;
import java.awt.Window;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JTextField;

import vn.bluemoon.app.AppContext;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeBalance;
import vn.bluemoon.model.Household;
import vn.bluemoon.model.PaymentMethod;
import vn.bluemoon.service.InputParsers;
import vn.bluemoon.service.Money;
import vn.bluemoon.service.PaymentForm;
import vn.bluemoon.service.RecordedPayment;

// >>> [S2-T18][S2-T24][S2-T26] bắt đầu: form ghi nhận thanh toán: chọn hộ, chọn khoản thu (có số còn lại), số tiền điền sẵn, ngày hôm nay, tiền mặt; khoản tự nguyện hiển thị là không phải nợ
/**
 * [S2-T18] Form ghi nhận thanh toán, thiết kế ÍT BƯỚC NHẤT (mục tiêu NFR-007.4 là không quá 5 bước, ĐỀ XUẤT chưa chốt):
 * <ol>
 * <li>Chọn hộ.</li>
 * <li>Chọn khoản thu (chỉ liệt kê khoản đang áp dụng mà hộ còn phải đóng, và các khoản tự nguyện đang áp dụng).</li>
 * <li>Số tiền được ĐIỀN SẴN bằng số còn lại; nhập lại nếu nộp một phần hoặc đóng góp tự nguyện.</li>
 * <li>Bấm Lưu. Ngày nộp điền sẵn là hôm nay, hình thức điền sẵn là tiền mặt, chỉ sửa khi khác.</li>
 * </ol>
 * (Chưa ai đo bước thật bằng người dùng; xem Luu_Y_Cho_PO_S2.md mục C.) Kiểm tra, chặn nộp vượt số còn lại và khóa chống ghi chồng do
 * PaymentService thực hiện; khoá lỗi khớp tên trường: household, fee, amount, paidOn, method.
 * [S2-T24] Dòng "Tình trạng" cho thấy phải đóng / đã nộp / còn lại / trạng thái (Đóng một phần...). [S2-T26] Khoản tự nguyện hiện
 * "đóng góp tự nguyện, không phải khoản nợ" và không có số còn lại.
 */
final class PaymentFormDialog extends FormDialog {

    private final AppContext context;
    private final JComboBox<Household> household = new JComboBox<>();
    private final JComboBox<FeeBalance> fee = new JComboBox<>();
    private final JLabel info = new JLabel(" ");
    private final JTextField amount = new JTextField(24);
    private final JTextField paidOn = new JTextField(24);
    private final JComboBox<PaymentMethod> method = new JComboBox<>(PaymentMethod.values());
    private boolean loading;
    private RecordedPayment result;

    /** @param householdId hộ chọn sẵn (null = chưa chọn); @param feeId khoản thu chọn sẵn (null = khoản đầu tiên) */
    PaymentFormDialog(Window owner, AppContext context, Long householdId, Long feeId) {
        super(owner, "Ghi nhận thanh toán");
        this.context = context;

        household.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus) {
                String text = value instanceof Household h ? h.apartmentNumber() + " - " + h.ownerName() : "";
                return super.getListCellRendererComponent(list, text, index, selected, focus);
            }
        });
        fee.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus) {
                return super.getListCellRendererComponent(list, value instanceof FeeBalance b ? describe(b) : "", index, selected, focus);
            }
        });
        paidOn.setText(InputParsers.format(LocalDate.now(context.clock)));

        form.addField("household", "Hộ gia đình *", household);
        form.addField("fee", "Khoản thu *", fee);
        form.addField("info", "Tình trạng", info);
        form.addField("amount", "Số tiền (đ) * (ví dụ 362.500)", amount);
        form.addField("paidOn", "Ngày nộp * (dd/MM/yyyy)", paidOn);
        form.addField("method", "Hình thức *", method);

        loadHouseholds(householdId);
        household.addActionListener(e -> {
            if (!loading) {
                loadFees(null);
            }
        });
        fee.addActionListener(e -> {
            if (!loading) {
                applySuggestion();
            }
        });
        loadFees(feeId);
        build("Lưu thanh toán");
    }

    private static String describe(FeeBalance b) {
        String name = b.feeName() + " - kỳ " + b.period();
        if (b.voluntary()) {
            return name + " (tự nguyện, không phải nợ)";
        }
        return name + " - còn " + Money.format(b.remaining());
    }

    private void loadHouseholds(Long selectId) {
        loading = true;
        try {
            for (Household h : context.households.search("")) {
                household.addItem(h);
                if (selectId != null && h.id() == selectId) {
                    household.setSelectedItem(h);
                }
            }
            if (selectId == null) {
                household.setSelectedItem(null);  // chưa chọn hộ: bắt buộc chọn (AC-US22-03)
            }
        } catch (RuntimeException e) {
            Ui.showError(this, e);
        } finally {
            loading = false;
        }
    }

    /** Liệt kê khoản thu chọn được cho hộ: khoản bắt buộc đang áp dụng còn phải đóng, khoản tự nguyện đang áp dụng. */
    private void loadFees(Long selectFeeId) {
        loading = true;
        try {
            fee.removeAllItems();
            if (household.getSelectedItem() instanceof Household h) {
                Set<Long> selectable = context.fees.listSelectable().stream().map(Fee::id).collect(Collectors.toSet());
                List<FeeBalance> options = context.payments.balancesOfHousehold(h.id()).stream()
                        .filter(b -> selectable.contains(b.feeId()))
                        .filter(b -> b.voluntary() || b.isOutstanding())
                        .toList();
                for (FeeBalance b : options) {
                    fee.addItem(b);
                    if (selectFeeId != null && b.feeId() == selectFeeId) {
                        fee.setSelectedItem(b);
                    }
                }
                if (options.isEmpty()) {
                    info.setText("Hộ này không còn khoản thu nào phải đóng.");
                }
            }
        } catch (RuntimeException e) {
            Ui.showError(this, e);
        } finally {
            loading = false;
        }
        applySuggestion();
    }

    /** Điền sẵn số tiền bằng số còn lại và cập nhật dòng "Tình trạng" khi đổi hộ / khoản thu. */
    private void applySuggestion() {
        amount.setText("");
        if (!(household.getSelectedItem() instanceof Household h) || !(fee.getSelectedItem() instanceof FeeBalance b)) {
            if (fee.getItemCount() > 0 || household.getSelectedItem() == null) {
                info.setText(" ");
            }
            return;
        }
        info.setText(b.voluntary()
                ? "Đóng góp tự nguyện, không phải khoản nợ. Hộ đã đóng góp: " + Money.format(b.paid())
                : "Phải đóng " + Money.format(b.amountDue()) + " | đã nộp " + Money.format(b.paid()) + " | còn lại "
                        + Money.format(b.remaining()) + " | " + b.status());
        try {
            amount.setText(context.payments.suggestForm(h.id(), b.feeId()).amountText());
        } catch (RuntimeException e) {
            Ui.showError(this, e);
        }
    }

    @Override
    protected void save() {
        Household h = household.getSelectedItem() instanceof Household x ? x : null;
        FeeBalance b = fee.getSelectedItem() instanceof FeeBalance y ? y : null;
        result = context.payments.record(new PaymentForm(h == null ? null : h.id(), b == null ? null : b.feeId(), amount.getText(),
                paidOn.getText(), (PaymentMethod) method.getSelectedItem()));
    }

    /** Kết quả lần ghi nhận vừa thành công (null nếu chưa lưu). */
    RecordedPayment result() {
        return result;
    }
}
// <<< [S2-T18][S2-T24][S2-T26] kết thúc
