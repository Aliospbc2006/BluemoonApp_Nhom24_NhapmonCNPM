package vn.bluemoon.ui;

import java.awt.Component;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.JOptionPane;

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

}
