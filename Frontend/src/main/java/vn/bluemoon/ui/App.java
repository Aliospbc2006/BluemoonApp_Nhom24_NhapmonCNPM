package vn.bluemoon.ui;

import java.util.Arrays;
import java.util.List;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import vn.bluemoon.app.AppContext;
import vn.bluemoon.db.DataAccessException;
import vn.bluemoon.db.SchemaLoader;

/**
 * [S1-T02][S1-T04] Điểm vào của ứng dụng desktop: nạp cấu hình, tạo bảng, tạo quản trị ban đầu, rồi mở màn hình đăng nhập.
 * Tham số --demo nạp dữ liệu giả ([S1-T26]) khi cơ sở dữ liệu còn trống.
 */
public final class App {

    // >>> [S1-T02][S1-T04] bắt đầu: điểm vào ứng dụng: nạp cấu hình, tạo bảng, mở đăng nhập
    private static AppContext context;
    private static LoginFrame loginFrame;
    private static MainFrame mainFrame;

    private App() {
    }

    public static void main(String[] args) {
        // <<< [S1-T02][S1-T04] kết thúc
        // >>> [S3-T29] bắt đầu: đọc thêm cờ --demo-large (nạp bộ dữ liệu giả lớn để đo hiệu năng)
        List<String> flags = Arrays.asList(args);
        loadLargeDemo = flags.contains("--demo-large");
        SwingUtilities.invokeLater(() -> start(flags.contains("--demo")));
        // <<< [S3-T29] kết thúc
        // >>> [S1-T02][S1-T04] bắt đầu: đóng hàm main
    }

    private static void start(boolean loadDemo) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // dùng giao diện mặc định của Swing
        }
        // <<< [S1-T02][S1-T04] kết thúc
        // >>> [S3-T33] bắt đầu: chữ tiếng Việt cho nút và hộp chọn tệp chuẩn của Swing, đặt sau khi chọn giao diện (US-40, rà soát R-04)
        Ui.useVietnameseStandardTexts();
        // <<< [S3-T33] kết thúc
        // >>> [S1-T02][S1-T04] bắt đầu: nạp cấu hình và kết nối cơ sở dữ liệu
        try {
            context = AppContext.fromLocalConfig();
            context.initialiseDatabase();
            if (loadDemo) {
                SchemaLoader.loadDemoData(context.database);  // [S1-T26] nạp dữ liệu giả khi chạy với --demo
            }
            // <<< [S1-T02][S1-T04] kết thúc
            // >>> [S3-T29] bắt đầu: nạp dữ liệu giả lớn khi chạy với --demo-large (sau --demo nếu có cả hai)
            if (loadLargeDemo) {
                loadLargeDemoOrExplain();  // Rà soát S3-T41 (F-06): chạy lần hai không phải lỗi chết
            }
            // <<< [S3-T29] kết thúc
            // >>> [S1-T02][S1-T04] bắt đầu: bắt lỗi khởi động
        } catch (DataAccessException e) {
            fatal("Không kết nối được cơ sở dữ liệu MySQL.\n"
                    + "Hãy kiểm tra MySQL đã chạy, đã tạo database \"bluemoon\" và file bluemoon.local.properties đúng thông tin.\n\n"
                    + "Chi tiết kỹ thuật: " + rootMessage(e));
            return;
        } catch (RuntimeException e) {
            fatal(e.getMessage());
            return;
        }
        // <<< [S1-T02][S1-T04] kết thúc
        // >>> [S3-T24] bắt đầu: khởi chạy sao lưu theo lịch sau khi CSDL sẵn sàng
        startScheduledBackup();
        // <<< [S3-T24] kết thúc
        // >>> [S1-T02][S1-T04] bắt đầu: đăng ký chuyển về đăng nhập khi mất phiên và mở màn hình đăng nhập
        Ui.onSessionLost(App::showLogin);
        showLogin();
    }
    // <<< [S1-T02][S1-T04] kết thúc

    // >>> [S3-T24] bắt đầu: sao lưu theo lịch (US-38): khởi chạy bộ lập lịch nền và dừng nhẹ nhàng khi tắt ứng dụng
    /**
     * Bộ lập lịch là luồng nền kiểu daemon (không giữ ứng dụng sống); khi ứng dụng tắt (menu Thoát, đóng cửa sổ hay Ctrl+C) móc tắt gọi {@code stop()} để
     * lượt sao lưu đang chạy được hoàn tất. Lịch {@code off} (cấu hình {@code backup.schedule}) thì {@code start()} không làm gì.
     */
    private static void startScheduledBackup() {
        context.backupScheduler.start();
        Runtime.getRuntime().addShutdownHook(new Thread(context.backupScheduler::stop, "bluemoon-backup-stop"));
    }
    // <<< [S3-T24] kết thúc

    // >>> [S3-T29] bắt đầu: cờ --demo-large (US-39): nạp bộ dữ liệu giả lớn (500 hộ) để trình diễn và đo thời gian phản hồi
    /** Đặt trong {@link #main} khi có tham số {@code --demo-large}; {@link #start} nạp bằng {@code SchemaLoader.loadLargeDemoData} (từ chối nếu đã nạp). */
    private static boolean loadLargeDemo;

    /**
     * Rà soát S3-T41 (F-06): {@code SchemaLoader.loadLargeDemoData} từ chối ({@link IllegalStateException}) khi bộ lớn đã được nạp ở lần chạy trước. Với người dùng đó KHÔNG phải
     * lỗi nghiêm trọng: báo bằng hộp thoại thông tin rồi tiếp tục mở màn hình đăng nhập, không thoát ứng dụng. Lỗi khác (kết nối, SQL) vẫn đi theo đường báo lỗi khởi động.
     */
    private static void loadLargeDemoOrExplain() {
        try {
            SchemaLoader.loadLargeDemoData(context.database);
        } catch (IllegalStateException e) {
            JOptionPane.showMessageDialog(null, e.getMessage() + "\nỨng dụng vẫn tiếp tục với dữ liệu hiện có.", "BlueMoon - dữ liệu giả lớn",
                    JOptionPane.INFORMATION_MESSAGE);
        }
    }
    // <<< [S3-T29] kết thúc

    // >>> [S1-T09] bắt đầu: hiện màn hình đăng nhập
    /** [S1-T09] Hiện màn hình đăng nhập (đóng cửa sổ chính nếu đang mở). */
    static void showLogin() {
        context.auth.logout();
        if (mainFrame != null) {
            mainFrame.dispose();
            mainFrame = null;
        }
        if (loginFrame != null) {
            loginFrame.dispose();
        }
        loginFrame = new LoginFrame(context, App::showMain);
        loginFrame.setVisible(true);
    }
    // <<< [S1-T09] kết thúc

    // >>> [S1-T04] bắt đầu: mở cửa sổ chính sau đăng nhập
    /** [S1-T04] Sau đăng nhập đúng: mở cửa sổ chính với chức năng theo vai trò. */
    private static void showMain() {
        loginFrame.dispose();
        loginFrame = null;
        mainFrame = new MainFrame(context, App::showLogin);
        mainFrame.setVisible(true);
    }
    // <<< [S1-T04] kết thúc

    // >>> [S1-T02] bắt đầu: báo lỗi khởi động
    private static void fatal(String message) {
        JOptionPane.showMessageDialog(null, message, "BlueMoon - không khởi động được", JOptionPane.ERROR_MESSAGE);
        System.exit(1);
    }

    private static String rootMessage(Throwable error) {
        Throwable root = error;
        while (root.getCause() != null) {
            root = root.getCause();
        }
        return root.getMessage();
    }
    // <<< [S1-T02] kết thúc
}
