package vn.bluemoon.ui;

import java.awt.Component;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.JOptionPane;
import javax.swing.UIManager;

import vn.bluemoon.db.DataAccessException;
import vn.bluemoon.service.AccessDeniedException;
import vn.bluemoon.service.AuthenticationRequiredException;
import vn.bluemoon.service.LoginFailedException;
import vn.bluemoon.service.NotFoundException;
import vn.bluemoon.service.ValidationException;

/**
 * [S1-T04] Tiện ích dùng chung cho giao diện: hiển thị lỗi, chuyển về màn hình đăng nhập khi mất phiên.
 * [S1-T10] AC-US01-03: khi service báo chưa đăng nhập thì quay về màn hình đăng nhập.
 */
final class Ui {

    // >>> [S1-T04] bắt đầu: bộ ghi log, hàm tiện ích giao diện
    private static final Logger LOG = Logger.getLogger(Ui.class.getName());
    private static Runnable loginRedirect = () -> { };  // [S1-T10] nơi chuyển về đăng nhập khi mất phiên

    private Ui() {
    }
    // <<< [S1-T04] kết thúc

    // >>> [S1-T10] bắt đầu: đăng ký nơi chuyển về khi mất phiên
    static void onSessionLost(Runnable redirect) {
        loginRedirect = redirect;
    }
    // <<< [S1-T10] kết thúc

    // >>> [S1-T04] bắt đầu: chuyển lỗi thành câu tiếng Việt, hiện hộp thoại lỗi / thông tin, thoát ký tự HTML
    /** Chuyển lỗi kỹ thuật thành câu tiếng Việt cho người dùng; chi tiết kỹ thuật chỉ ghi log. */
    static String describe(Throwable error) {
        if (error instanceof ValidationException
                || error instanceof AccessDeniedException
                || error instanceof AuthenticationRequiredException
                || error instanceof NotFoundException
                || error instanceof LoginFailedException) {
            return error.getMessage();
        }
        LOG.log(Level.WARNING, "Lỗi không lường trước", error);
        if (error instanceof DataAccessException) {
            return "Không truy cập được cơ sở dữ liệu. Hãy kiểm tra MySQL đã chạy và cấu hình kết nối.";
        }
        return "Đã xảy ra lỗi không mong muốn. Vui lòng thử lại hoặc liên hệ quản trị viên.";
    }

    static void showError(Component parent, Throwable error) {
        JOptionPane.showMessageDialog(parent, describe(error), "Thông báo", JOptionPane.WARNING_MESSAGE);
        if (error instanceof AuthenticationRequiredException) {
            loginRedirect.run();  // [S1-T10] chưa đăng nhập thì về màn hình đăng nhập
        }
    }

    /** Thoát ký tự HTML trước khi đưa chữ người dùng nhập vào nhãn Swing dạng &lt;html&gt; (tránh vỡ bố cục và tải ảnh từ URL). */
    static String html(String text) {
        return text == null ? "" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    static void showInfo(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Thông báo", JOptionPane.INFORMATION_MESSAGE);
    }
    // <<< [S1-T04] kết thúc

    // >>> [S3-T33] bắt đầu: chữ tiếng Việt cho các nút và hộp chọn tệp chuẩn của Swing (OK, Cancel, Look in...) mà JOptionPane và JFileChooser tự sinh theo ngôn ngữ máy (US-40, rà soát R-04)
    /**
     * Swing không có gói chữ tiếng Việt nên các hộp thoại chuẩn hiện "OK", "Cancel", "File name"... bằng tiếng Anh. Gọi MỘT lần lúc khởi động, SAU
     * {@code UIManager.setLookAndFeel} (đổi giao diện sẽ nạp lại các giá trị mặc định). Không đổi lời gọi ở từng hộp thoại.
     */
    static void useVietnameseStandardTexts() {
        for (String[] entry : STANDARD_TEXTS) {
            UIManager.put(entry[0], entry[1]);
        }
    }

    /** Các khóa chuẩn của UIManager và chữ tiếng Việt tương ứng (khóa không dùng ở một giao diện cụ thể thì vô hại). */
    static final String[][] STANDARD_TEXTS = {
        {"OptionPane.okButtonText", "Đồng ý"},
        {"OptionPane.cancelButtonText", "Hủy"},
        {"OptionPane.yesButtonText", "Có"},
        {"OptionPane.noButtonText", "Không"},
        {"OptionPane.titleText", "Chọn một mục"},
        {"OptionPane.inputDialogTitle", "Nhập thông tin"},
        {"OptionPane.messageDialogTitle", "Thông báo"},
        {"FileChooser.openButtonText", "Mở"},
        {"FileChooser.saveButtonText", "Lưu"},
        {"FileChooser.cancelButtonText", "Hủy"},
        {"FileChooser.openDialogTitleText", "Mở"},
        {"FileChooser.saveDialogTitleText", "Lưu"},
        {"FileChooser.lookInLabelText", "Tìm trong:"},
        {"FileChooser.saveInLabelText", "Lưu trong:"},
        {"FileChooser.fileNameLabelText", "Tên tệp:"},
        {"FileChooser.folderNameLabelText", "Tên thư mục:"},
        {"FileChooser.filesOfTypeLabelText", "Loại tệp:"},
        {"FileChooser.upFolderToolTipText", "Lên một cấp"},
        {"FileChooser.homeFolderToolTipText", "Thư mục cá nhân"},
        {"FileChooser.newFolderToolTipText", "Tạo thư mục mới"},
        {"FileChooser.listViewButtonToolTipText", "Danh sách"},
        {"FileChooser.detailsViewButtonToolTipText", "Chi tiết"},
        {"FileChooser.acceptAllFileFilterText", "Tất cả các tệp"},
    };
    // <<< [S3-T33] kết thúc
}
