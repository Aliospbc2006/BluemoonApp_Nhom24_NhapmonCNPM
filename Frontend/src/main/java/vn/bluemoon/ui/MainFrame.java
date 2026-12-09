package vn.bluemoon.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.WindowConstants;

import vn.bluemoon.app.AppContext;
import vn.bluemoon.service.Permission;
import vn.bluemoon.service.Session;

/**
 * [S1-T04] Cửa sổ chính: thanh menu và các màn hình Hộ gia đình / Nhân khẩu / Khoản thu / Tìm kiếm / Thống kê
 * (Khoản thu, Tìm kiếm, Thống kê là chỗ giữ chỗ cho sprint sau).
 * [S1-T48] Menu chỉ hiện chức năng mà vai trò được phép (AC-US05). Đây chỉ là lớp tiện dụng: việc chặn thật nằm ở tầng service.
 * [S1-T15] Menu Đổi mật khẩu. [S1-T46] Menu Quản lý tài khoản (chỉ Quản trị hệ thống).
 */
final class MainFrame extends JFrame {

    // >>> [S1-T04] bắt đầu: cửa sổ chính, thanh menu
    private final AppContext context;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final Map<String, Reloadable> reloadables = new HashMap<>();

    MainFrame(AppContext context, Runnable onLogout) {
        super("BlueMoon - Quản lý chung cư");
        this.context = context;
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        Session session = context.session.requireLogin();

        JMenuBar bar = new JMenuBar();
        bar.add(systemMenu(session, onLogout));
        JMenu functions = new JMenu("Chức năng");
        // <<< [S1-T04] kết thúc

        // >>> [S1-T48] bắt đầu: menu chỉ hiện màn hình mà vai trò được phép
        if (session.can(Permission.HOUSEHOLD_VIEW)) {
            HouseholdPanel households = new HouseholdPanel(context);
            addScreen(functions, "households", "Hộ gia đình", households, households);
        }
        if (session.can(Permission.RESIDENT_VIEW)) {
            ResidentPanel residents = new ResidentPanel(context);
            addScreen(functions, "residents", "Nhân khẩu", residents, residents);
        }
        // <<< [S1-T48] kết thúc
        // >>> [S2-T02][S2-T06] bắt đầu: màn hình Khoản thu thật thay cho chỗ giữ chỗ (menu vẫn chỉ hiện với quyền xem khoản thu)
        if (session.can(Permission.FEE_VIEW)) {
            FeePanel fees = new FeePanel(context);
            addScreen(functions, "fees", "Khoản thu", fees, fees);
        }
        // <<< [S2-T02][S2-T06] kết thúc
        // >>> [S2-T13][S2-T15] bắt đầu: màn hình Khoản phải thu (sinh khoản phải thu, xem, diễn giải cách tính); màn hình Thanh toán ở vùng riêng ngay dưới
        if (session.can(Permission.FEE_VIEW)) {
            ReceivablePanel receivables = new ReceivablePanel(context);
            addScreen(functions, "receivables", "Khoản phải thu", receivables, receivables);
        }
        // <<< [S2-T13][S2-T15] kết thúc
        // >>> [S2-T18][S2-T24] bắt đầu: màn hình Thanh toán (ghi nhận thanh toán, số dư và trạng thái đóng phí); màn hình Lịch sử thanh toán ở vùng riêng ngay dưới
        if (session.can(Permission.FEE_VIEW)) {
            PaymentPanel payments = new PaymentPanel(context);
            addScreen(functions, "payments", "Thanh toán", payments, payments);
        }
        // <<< [S2-T18][S2-T24] kết thúc
        // >>> [S2-T31][S2-T35] bắt đầu: màn hình Lịch sử thanh toán (sửa, hủy kèm lý do, biên lai); menu hiện với quyền xem khoản thu, nút sửa / hủy / biên lai chỉ hiện với PAYMENT_RECORD
        if (session.can(Permission.FEE_VIEW)) {
            PaymentHistoryPanel paymentHistory = new PaymentHistoryPanel(context);
            addScreen(functions, "paymentHistory", "Lịch sử thanh toán", paymentHistory, paymentHistory);
        }
        // <<< [S2-T31][S2-T35] kết thúc
        // >>> [S3-T01] bắt đầu: màn hình Tìm kiếm hộ gia đình thật thay cho chỗ giữ chỗ (menu vẫn chỉ hiện với quyền xem hộ); các màn hình tìm kiếm khác của Sprint 3 thêm vùng riêng ngay dưới
        if (session.can(Permission.HOUSEHOLD_VIEW)) {
            HouseholdSearchPanel householdSearch = new HouseholdSearchPanel(context);
            addScreen(functions, "search", "Tìm kiếm", householdSearch, householdSearch);
        }
        // <<< [S3-T01] kết thúc
        // >>> [S3-T10] bắt đầu: màn hình Hộ chưa đóng (US-31): menu hiện với người xem được hộ và khoản thu; việc chặn thật nằm ở UnpaidHouseholdService
        if (session.can(Permission.HOUSEHOLD_VIEW) && session.can(Permission.FEE_VIEW)) {
            UnpaidHouseholdPanel unpaid = new UnpaidHouseholdPanel(context);
            addScreen(functions, "unpaid", "Hộ chưa đóng", unpaid, unpaid);
        }
        // <<< [S3-T10] kết thúc
        // >>> [S3-T13] bắt đầu: màn hình Thống kê thu phí thật thay cho chỗ giữ chỗ (cùng khóa "stats"); menu chỉ hiện với quyền xem thống kê, việc chặn thật nằm ở FeeStatisticsService
        if (session.can(Permission.REPORT_VIEW) && session.can(Permission.FEE_VIEW)) {  // Rà soát S3-T38: FeeStatisticsService cần cả REPORT_VIEW và FEE_VIEW
            FeeStatisticsPanel statistics = new FeeStatisticsPanel(context);
            addScreen(functions, "stats", "Thống kê", statistics, statistics);
        }
        // <<< [S3-T13] kết thúc
        // >>> [S3-T17] bắt đầu: màn hình Thống kê đợt đóng góp tự nguyện (US-33): menu chỉ hiện với quyền xem thống kê (cùng quyền với màn hình Thống kê), việc chặn thật nằm ở ContributionStatisticsService
        if (session.can(Permission.REPORT_VIEW) && session.can(Permission.FEE_VIEW)) {  // Rà soát S3-T38: ContributionStatisticsService cần cả REPORT_VIEW và FEE_VIEW
            ContributionStatisticsPanel contributions = new ContributionStatisticsPanel(context);
            addScreen(functions, "contributions", "Đóng góp tự nguyện", contributions, contributions);
        }
        // <<< [S3-T17] kết thúc
        // >>> [S3-T20] bắt đầu: màn hình Tìm nhân khẩu (US-28): menu chỉ hiện với quyền xem nhân khẩu, việc chặn thật nằm ở ResidentSearchService
        if (session.can(Permission.RESIDENT_VIEW)) {
            ResidentSearchPanel residentSearch = new ResidentSearchPanel(context);
            addScreen(functions, "residentSearch", "Tìm nhân khẩu", residentSearch, residentSearch);
        }
        // <<< [S3-T20] kết thúc
        // >>> [S1-T04] bắt đầu: thanh trạng thái và màn hình đầu tiên khi mở
        bar.add(functions);
        setJMenuBar(bar);

        JLabel status = new JLabel("  Xin chào, " + session.fullName() + " (" + session.role().label() + ")");
        getContentPane().add(content, BorderLayout.CENTER);
        getContentPane().add(status, BorderLayout.SOUTH);
        // <<< [S1-T04] kết thúc
        // >>> [S3-T41] bắt đầu: cảnh báo sao lưu tự động cho Quản trị (Rà soát F-01): thanh trạng thái đổi màu và một hộp thoại khi mở cửa sổ chính
        watchBackupWarning(session, status);
        // <<< [S3-T41] kết thúc
        // >>> [S1-T04] bắt đầu: kích thước cửa sổ và màn hình đầu tiên khi mở
        setSize(960, 600);
        setLocationRelativeTo(null);
        if (session.can(Permission.HOUSEHOLD_VIEW)) {
            show("households");
        } else {
            show("stats");
        }
    }
    // <<< [S1-T04] kết thúc

    // >>> [S3-T41] bắt đầu: cảnh báo sao lưu tự động chỉ hiện với người có quyền sao lưu / khôi phục (Quản trị)
    /** Chu kỳ kiểm tra lại cảnh báo trong lúc cửa sổ chính còn mở. */
    private static final int WARNING_REFRESH_MILLIS = 5 * 60 * 1000;

    /**
     * Người có {@code BACKUP_RESTORE}: nếu sao lưu tự động lỗi hoặc đã hơn một ngày chưa có bản mới ({@code BackupScheduler.warning}), thanh trạng thái hiện chữ đỏ ngắn (chữ đầy đủ
     * ở gợi ý khi rê chuột) và MỘT hộp thoại cảnh báo khi cửa sổ vừa mở; kiểm tra lại mỗi 5 phút. Không hiện chi tiết kỹ thuật (chi tiết nằm ở nhật ký). Người khác không thấy gì.
     */
    private void watchBackupWarning(Session session, JLabel status) {
        if (!session.can(Permission.BACKUP_RESTORE)) {
            return;
        }
        String greeting = status.getText();
        Runnable refresh = () -> {
            Optional<String> warning = context.backupScheduler.warning();
            status.setText(warning.isPresent() ? "<html>" + Ui.html(greeting.strip()) + " &nbsp;&nbsp;<font color='#b00020'><b>Cảnh báo: sao lưu tự động chưa ổn (rê chuột vào đây để xem)</b></font></html>" : greeting);
            status.setToolTipText(warning.map(w -> "<html><body style='width:380px'>" + Ui.html(w) + "</body></html>").orElse(null));
        };
        refresh.run();
        Timer timer = new Timer(WARNING_REFRESH_MILLIS, null);
        timer.addActionListener(e -> {
            if (isDisplayable()) {
                refresh.run();
            } else {
                timer.stop();  // cửa sổ đã đóng (đăng xuất): không giữ bộ đếm thừa
            }
        });
        timer.start();
        context.backupScheduler.warning().ifPresent(message -> SwingUtilities.invokeLater(
                () -> JOptionPane.showMessageDialog(this, message, "Cảnh báo sao lưu", JOptionPane.WARNING_MESSAGE)));
    }
    // <<< [S3-T41] kết thúc

    // >>> [S1-T15] bắt đầu: menu Hệ thống: Đổi mật khẩu
    private JMenu systemMenu(Session session, Runnable onLogout) {
        JMenu menu = new JMenu("Hệ thống");
        JMenuItem changePassword = new JMenuItem("Đổi mật khẩu...");
        changePassword.addActionListener(e -> {
            ChangePasswordDialog dialog = new ChangePasswordDialog(this, context);
            dialog.setVisible(true);
            if (dialog.wasSaved()) {
                Ui.showInfo(this, "Đổi mật khẩu thành công.");
            }
        });
        menu.add(changePassword);
        // <<< [S1-T15] kết thúc
        // >>> [S1-T46] bắt đầu: menu Quản lý tài khoản (chỉ Quản trị hệ thống)
        if (session.can(Permission.ACCOUNT_MANAGE)) {
            JMenuItem accounts = new JMenuItem("Quản lý tài khoản...");
            accounts.addActionListener(e -> new AccountsDialog(this, context).setVisible(true));
            menu.add(accounts);
        }
        // <<< [S1-T46] kết thúc
        // >>> [S3-T22] bắt đầu: mục Sao lưu dữ liệu... (US-38): chỉ hiện với quyền BACKUP_RESTORE (Quản trị); việc chặn thật nằm ở BackupService
        if (session.can(Permission.BACKUP_RESTORE)) {
            JMenuItem backup = new JMenuItem("Sao lưu dữ liệu...");
            backup.addActionListener(e -> BackupActions.backup(this, context));
            menu.add(backup);
        }
        // <<< [S3-T22] kết thúc
        // >>> [S3-T23] bắt đầu: mục Khôi phục dữ liệu... (US-38): chỉ hiện với quyền BACKUP_RESTORE; khôi phục xong thì về màn hình đăng nhập
        if (session.can(Permission.BACKUP_RESTORE)) {
            JMenuItem restore = new JMenuItem("Khôi phục dữ liệu...");
            restore.addActionListener(e -> BackupActions.restore(this, context, onLogout));
            menu.add(restore);
        }
        // <<< [S3-T23] kết thúc
        // >>> [S1-T04] bắt đầu: đăng xuất, thoát và chuyển màn hình
        menu.addSeparator();
        JMenuItem logout = new JMenuItem("Đăng xuất");
        logout.addActionListener(e -> onLogout.run());
        menu.add(logout);
        JMenuItem exit = new JMenuItem("Thoát");
        exit.addActionListener(e -> {
            context.auth.logout();
            dispose();
            System.exit(0);
        });
        menu.add(exit);
        return menu;
    }

    private void addScreen(JMenu menu, String key, String title, JPanel panel, Reloadable reloadable) {
        content.add(panel, key);
        if (reloadable != null) {
            reloadables.put(key, reloadable);
        }
        JMenuItem item = new JMenuItem(title);
        item.addActionListener(e -> show(key));
        menu.add(item);
    }

    private void show(String key) {
        Reloadable reloadable = reloadables.get(key);
        if (reloadable != null) {
            reloadable.reload();
        }
        cards.show(content, key);
    }
    // <<< [S1-T04] kết thúc
}
