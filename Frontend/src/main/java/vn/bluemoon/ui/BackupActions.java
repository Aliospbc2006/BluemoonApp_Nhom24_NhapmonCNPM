package vn.bluemoon.ui;

import java.awt.Component;
import java.awt.Cursor;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;

import vn.bluemoon.app.AppContext;
import vn.bluemoon.service.BackupPreview;
import vn.bluemoon.service.BackupResult;
import vn.bluemoon.service.BackupService;

/**
 * [S3-T22] Thao tác sao lưu từ menu Hệ thống (US-38): chọn thư mục, MỘT lần bấm tạo MỘT tệp có dấu thời gian.
 * [S3-T23] Thao tác khôi phục: chọn tệp, xem trước nội dung, hộp thoại cảnh báo rõ ràng (mặc định "Hủy"), rồi buộc đăng nhập lại.
 * Việc kiểm tra quyền thật nằm ở {@link BackupService}; menu chỉ ẩn / hiện mục.
 */
final class BackupActions {

    // >>> [S3-T22] bắt đầu: sao lưu dữ liệu: chọn thư mục rồi tạo tệp sao lưu có dấu thời gian
    private BackupActions() {
    }

    /** Hộp chọn thư mục bắt đầu ở thư mục sao lưu cấu hình ({@code backup.dir}) nếu đã tồn tại. */
    private static JFileChooser chooser(AppContext context, String title, int mode) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(title);
        chooser.setFileSelectionMode(mode);
        Path configured = context.config.backupDir().toAbsolutePath();
        if (Files.isDirectory(configured)) {
            chooser.setCurrentDirectory(configured.toFile());
        }
        return chooser;
    }

    /** Sao lưu toàn bộ dữ liệu vào thư mục người dùng chọn, rồi báo tên tệp, số bản ghi và tổng số tiền đã thu. */
    static void backup(Component parent, AppContext context) {
        JFileChooser chooser = chooser(context, "Chọn thư mục lưu tệp sao lưu", JFileChooser.DIRECTORIES_ONLY);
        if (chooser.showDialog(parent, "Sao lưu vào thư mục này") != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File folder = chooser.getSelectedFile();
        parent.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        try {
            BackupResult result = context.backups.backup(folder.toPath());
            Ui.showInfo(parent, "Đã sao lưu toàn bộ dữ liệu.\nTệp: " + result.file().toAbsolutePath() + "\n\n" + result.summary().describe()
                    + "\n\nTệp chứa mã băm mật khẩu và dữ liệu cá nhân: hãy cất ở nơi an toàn.");
        } catch (RuntimeException e) {
            Ui.showError(parent, e);
        } finally {
            parent.setCursor(Cursor.getDefaultCursor());
        }
    }
    // <<< [S3-T22] kết thúc

    // >>> [S3-T23] bắt đầu: khôi phục dữ liệu: chọn tệp, xem trước, cảnh báo và xác nhận, khôi phục trong một giao dịch rồi đăng nhập lại
    /** Khôi phục từ tệp sao lưu; {@code afterRestore} chạy sau khi khôi phục xong (chuyển về màn hình đăng nhập vì phiên đã kết thúc). */
    static void restore(Component parent, AppContext context, Runnable afterRestore) {
        JFileChooser chooser = chooser(context, "Chọn tệp sao lưu để khôi phục", JFileChooser.FILES_ONLY);
        chooser.setFileFilter(new FileNameExtensionFilter("Tệp sao lưu BlueMoon (*" + BackupService.FILE_EXTENSION + ")",
                BackupService.FILE_EXTENSION.substring(1)));
        if (chooser.showDialog(parent, "Chọn tệp") != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path file = chooser.getSelectedFile().toPath();
        BackupPreview preview;  // Rà soát S3-T41 (F-03): xem trước kèm danh sách tài khoản trong tệp (mã băm của tệp không chống sửa có chủ đích)
        try {
            preview = context.backups.previewDetails(file);
        } catch (RuntimeException e) {
            Ui.showError(parent, e);
            return;
        }
        String message = "Tệp: " + file.toAbsolutePath() + "\n\n" + preview.describe() + "\n\n" + BackupService.RESTORE_WARNING
                + "\nChỉ khôi phục tệp do chính bạn sao lưu hoặc từ nguồn tin cậy: sau khi khôi phục, những tài khoản ở trên sẽ là tài khoản đăng nhập được."
                + "\n\nBạn có chắc chắn muốn khôi phục không?";
        String[] options = {"Khôi phục", "Hủy"};
        int choice = JOptionPane.showOptionDialog(parent, message, "Xác nhận khôi phục dữ liệu", JOptionPane.DEFAULT_OPTION,
                JOptionPane.WARNING_MESSAGE, null, options, options[1]);
        if (choice != 0) {
            return;
        }
        parent.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        try {
            context.backups.restore(file, true);
        } catch (RuntimeException e) {
            Ui.showError(parent, e);
            return;
        } finally {
            parent.setCursor(Cursor.getDefaultCursor());
        }
        Ui.showInfo(parent, "Đã khôi phục dữ liệu thành công.\nPhiên đăng nhập đã kết thúc; hãy đăng nhập lại bằng tài khoản có trong bản sao lưu.");
        afterRestore.run();
    }
    // <<< [S3-T23] kết thúc
}
