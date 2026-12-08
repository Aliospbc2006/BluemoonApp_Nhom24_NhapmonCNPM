package vn.bluemoon.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Window;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;

import vn.bluemoon.app.AppContext;
import vn.bluemoon.service.HouseholdDetail;
import vn.bluemoon.service.Money;
import vn.bluemoon.service.ResidentRow;

/**
 * [S1-T27] Màn hình chi tiết hộ: thông tin hộ và danh sách nhân khẩu với trạng thái (AC-US07-01).
 * Hộ chưa có nhân khẩu hiển thị thông báo "Chưa có nhân khẩu nào." thay vì lỗi (AC-US07-02).
 * Dữ liệu lấy từ HouseholdService.getDetail ([S1-T28]).
 */
final class HouseholdDetailDialog extends JDialog {

    // >>> [S1-T27] bắt đầu: hộp thoại chi tiết hộ, bố cục
    HouseholdDetailDialog(Window owner, AppContext context, long householdId) {
        super(owner, "Chi tiết hộ gia đình", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JLabel info = new JLabel(" ");
        info.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 12, 10, 12));
        // <<< [S1-T27] kết thúc
        // >>> [S1-T28] bắt đầu: tải chi tiết hộ từ service và danh sách nhân khẩu
        try {
            HouseholdDetail detail = context.households.getDetail(householdId);
            info.setText("<html><b>Căn hộ " + Ui.html(detail.household().apartmentNumber()) + "</b> &nbsp;|&nbsp; Chủ hộ: "
                    + Ui.html(detail.household().ownerName()) + " &nbsp;|&nbsp; Diện tích: "
        // <<< [S1-T28] kết thúc
        // >>> [S3-T33] bắt đầu: diện tích viết dấu phẩy thập phân như các màn hình khác (rà soát R-09)
                    + Money.formatNumber(detail.household().areaM2()) + " m² &nbsp;|&nbsp; Liên hệ: "
        // <<< [S3-T33] kết thúc
        // >>> [S1-T28] bắt đầu: tiếp tục dựng nhãn thông tin hộ
                    + Ui.html(detail.household().contact()) + "</html>");
        } catch (RuntimeException e) {
            Ui.showError(owner, e);
        }

        ResidentTablePanel residents = new ResidentTablePanel(context, () -> {
            HouseholdDetail detail = context.households.getDetail(householdId);
            String apartment = detail.household().apartmentNumber();
            return detail.residents().stream().map(v -> new ResidentRow(v, apartment)).toList();
        }, householdId);
        // <<< [S1-T28] kết thúc

        // >>> [S1-T27] bắt đầu: nút Đóng và lắp bố cục
        JButton close = new JButton("Đóng");
        close.addActionListener(e -> dispose());
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.add(close);

        getContentPane().add(info, BorderLayout.NORTH);
        getContentPane().add(residents, BorderLayout.CENTER);
        getContentPane().add(bottom, BorderLayout.SOUTH);
        setSize(900, 480);
        setLocationRelativeTo(owner);
    }
    // <<< [S1-T27] kết thúc
}
