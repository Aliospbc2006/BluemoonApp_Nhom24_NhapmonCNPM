package vn.bluemoon.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.awt.print.PrinterException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

import vn.bluemoon.service.PaymentReceipt;

// >>> [S2-T35] bắt đầu: hộp thoại xem trước và in biên lai của một thanh toán (văn bản thuần, in bằng chức năng in chuẩn của Swing, không thêm thư viện)
/**
 * [S2-T35] Xem trước và in biên lai (US-25). Nội dung là {@link PaymentReceipt#text()} (cùng văn bản mà test kiểm tra), hiển thị trong ô văn bản
 * chỉ đọc, phông đơn cách; nút "In..." gọi {@link JTextArea#print()} (hộp thoại in chuẩn của hệ điều hành). Biên lai của thanh toán đã hủy
 * mang dòng "ĐÃ HỦY". Mẫu là ĐỀ XUẤT, chờ PO (OQ-06). Chưa thử in ra máy in thật (xem docs/Ghi_Chu_Ma_S2.md).
 */
final class PaymentReceiptDialog extends JDialog {

    PaymentReceiptDialog(Window owner, PaymentReceipt receipt) {
        super(owner, "Biên lai " + receipt.number() + (receipt.isCancelled() ? " - " + PaymentReceipt.CANCELLED_MARK : ""),
                ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JTextArea area = new JTextArea(receipt.text());
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        area.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        area.setCaretPosition(0);

        JButton print = new JButton("In...");
        print.addActionListener(e -> {
            try {
                area.print();
            } catch (PrinterException ex) {
// <<< [S2-T35] kết thúc
// >>> [S3-T33] bắt đầu: không đưa chữ tiếng Anh của trình điều khiển máy in ra người dùng; chi tiết ghi nhật ký (rà soát R-08)
                java.util.logging.Logger.getLogger(PaymentReceiptDialog.class.getName()).log(java.util.logging.Level.WARNING, "Không in được biên lai", ex);
                Ui.showInfo(this, "Không in được biên lai. Hãy kiểm tra máy in đã bật và đã chọn đúng, rồi thử lại.");
// <<< [S3-T33] kết thúc
// >>> [S2-T35] bắt đầu: tiếp tục hộp thoại biên lai
            }
        });
        JButton close = new JButton("Đóng");
        close.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(print);
        buttons.add(close);

        getContentPane().add(new JScrollPane(area), BorderLayout.CENTER);
        getContentPane().add(buttons, BorderLayout.SOUTH);
        setSize(520, 420);
        setLocationRelativeTo(owner);
    }
}
// <<< [S2-T35] kết thúc
