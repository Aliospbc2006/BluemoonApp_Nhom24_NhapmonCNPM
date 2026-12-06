package vn.bluemoon.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Window;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;

import vn.bluemoon.app.AppContext;

/**
 * [S3-T06] Hộp thoại "Khoản thu và thanh toán của hộ" (US-29): thẻ "Khoản thu" là màn hình tổng quan khoản thu của hộ.
 * [S3-T07] Thẻ "Lịch sử thanh toán" là danh sách thanh toán của hộ (thanh toán đã hủy đánh dấu rõ). Mở từ màn hình Tìm kiếm hộ.
 * Mỗi lần chuyển thẻ, thẻ đó được tải lại để số liệu luôn mới.
 */
final class HouseholdFeeOverviewDialog extends JDialog {

    // >>> [S3-T06] bắt đầu: hộp thoại với thẻ "Khoản thu" (tổng quan khoản thu của hộ), tải lại thẻ khi chuyển thẻ, nút Đóng
    HouseholdFeeOverviewDialog(Window owner, AppContext context, long householdId) {
        super(owner, "Khoản thu và thanh toán của hộ", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JTabbedPane tabs = new JTabbedPane();
        HouseholdFeeOverviewPanel overview = new HouseholdFeeOverviewPanel(context, householdId);
        tabs.addTab("Khoản thu", overview);
        // <<< [S3-T06] kết thúc
        // >>> [S3-T07] bắt đầu: thẻ "Lịch sử thanh toán" của hộ
        tabs.addTab("Lịch sử thanh toán", new HouseholdPaymentHistoryPanel(context, householdId));
        // <<< [S3-T07] kết thúc
        // >>> [S3-T06] bắt đầu: tải lại thẻ vừa chọn, nút Đóng và lắp bố cục
        tabs.addChangeListener(e -> {
            if (tabs.getSelectedComponent() instanceof Reloadable reloadable) {
                reloadable.reload();
            }
        });
        overview.reload();

        JButton close = new JButton("Đóng");
        close.addActionListener(e -> dispose());
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.add(close);

        getContentPane().add(tabs, BorderLayout.CENTER);
        getContentPane().add(bottom, BorderLayout.SOUTH);
        setSize(960, 480);
        setLocationRelativeTo(owner);
    }
    // <<< [S3-T06] kết thúc
}
