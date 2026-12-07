package vn.bluemoon.app;

import java.time.Clock;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import vn.bluemoon.config.AppConfig;
import vn.bluemoon.config.AuthPolicy;
import vn.bluemoon.dao.AccountDao;
import vn.bluemoon.dao.FeeDao;
import vn.bluemoon.dao.FeePriceVersionDao;
import vn.bluemoon.dao.HouseholdDao;
import vn.bluemoon.dao.MovementDao;
import vn.bluemoon.dao.PaymentDao;
import vn.bluemoon.dao.ReceivableDao;
import vn.bluemoon.dao.ResidentDao;
import vn.bluemoon.dao.TemporaryPeriodDao;
import vn.bluemoon.db.Database;
import vn.bluemoon.db.SchemaLoader;
import vn.bluemoon.service.AccountService;
import vn.bluemoon.service.AdminSeeder;
import vn.bluemoon.service.AuthService;
import vn.bluemoon.service.BackupScheduler;
import vn.bluemoon.service.BackupService;
import vn.bluemoon.service.ContributionStatisticsService;
import vn.bluemoon.service.FeeService;
import vn.bluemoon.service.FeeStatisticsService;
import vn.bluemoon.service.FeeUsageGate;
import vn.bluemoon.service.HouseholdFeeOverviewService;
import vn.bluemoon.service.HouseholdSearchService;
import vn.bluemoon.service.HouseholdService;
import vn.bluemoon.service.MovementService;
import vn.bluemoon.service.PasswordHasher;
import vn.bluemoon.service.PaymentService;
import vn.bluemoon.service.ReceivableService;
import vn.bluemoon.service.ResidentSearchService;
import vn.bluemoon.service.ResidentService;
import vn.bluemoon.service.SessionContext;
import vn.bluemoon.service.TemporaryPeriodService;
import vn.bluemoon.service.UnpaidHouseholdService;

/**
 * [S1-T02] Nơi lắp ráp các tầng: Database -> DAO -> Service. Giao diện chỉ làm việc với các service ở đây.
 * [S1-T03] initialiseDatabase tạo bảng từ thư mục Database.
 * [S1-T08] initialiseDatabase tạo tài khoản quản trị ban đầu từ cấu hình cục bộ nếu chưa có tài khoản.
 */
public final class AppContext {

    // >>> [S1-T02] bắt đầu: khung lắp ráp các tầng: cấu hình, CSDL, đồng hồ, phiên và các service
    public final AppConfig config;
    public final Database database;
    /** Đồng hồ dùng chung; giao diện lấy "hôm nay" từ đây thay vì LocalDate.now(). */
    public final Clock clock;
    public final SessionContext session = new SessionContext();
    public final AuthService auth;  // [S1-T10][S1-T12][S1-T16] đăng nhập, khóa, đổi mật khẩu
    public final AccountService accounts;  // [S1-T46] tài khoản và vai trò
    public final HouseholdService households;  // [S1-T20][S1-T28][S1-T31] hộ gia đình
    public final ResidentService residents;  // [S1-T24][S1-T34][S1-T48] nhân khẩu
    public final MovementService movements;  // [S1-T39] biến động
    public final TemporaryPeriodService periods;  // [S1-T43] tạm trú / tạm vắng
    // <<< [S1-T02] kết thúc
    // >>> [S2-T01][S2-T03][S2-T07] bắt đầu: dịch vụ khoản thu (các khối Sprint 2 sau thêm service của mình ngay dưới đây, mỗi khối một vùng)
    public final FeeService fees;  // [S2-T03][S2-T05][S2-T07] khoản thu, phiên bản đơn giá, sửa / ngừng áp dụng / xóa
    // <<< [S2-T01][S2-T03][S2-T07] kết thúc
    // >>> [S2-T10][S2-T13][S2-T15] bắt đầu: dịch vụ khoản phải thu (service thanh toán nằm ở vùng riêng ngay dưới)
    public final ReceivableService receivables;  // [S2-T11][S2-T13][S2-T15] sinh khoản phải thu, xem, diễn giải cách tính
    // <<< [S2-T10][S2-T13][S2-T15] kết thúc
    // >>> [S2-T17][S2-T19] bắt đầu: dịch vụ thanh toán (khối D, E không thêm service mới; service tài khoản đã có từ Sprint 1)
    public final PaymentService payments;  // [S2-T19][S2-T20][S2-T23][S2-T26][S2-T27] ghi nhận thanh toán, số dư / trạng thái đóng phí, nợ
    // <<< [S2-T17][S2-T19] kết thúc
    // >>> [S3-T01] bắt đầu: dịch vụ tìm hộ gia đình (các khối Sprint 3 sau thêm service của mình ngay dưới đây, mỗi khối một vùng)
    public final HouseholdSearchService householdSearch;  // tìm hộ theo số căn hộ / tên chủ hộ kèm tổng số tiền còn nợ (T01 danh sách, T02 tìm, T03 tổng nợ)
    // <<< [S3-T01] kết thúc
    // >>> [S3-T05] bắt đầu: dịch vụ xem khoản thu và lịch sử thanh toán của một hộ (US-29)
    public final HouseholdFeeOverviewService householdFees;  // [S3-T05] tổng quan khoản thu của hộ (phải đóng / đã nộp / còn lại / trạng thái) và lịch sử thanh toán của hộ
    // <<< [S3-T05] kết thúc
    // >>> [S3-T09] bắt đầu: dịch vụ danh sách hộ chưa đóng (US-31)
    public final UnpaidHouseholdService unpaidHouseholds;  // [S3-T09] hộ còn số tiền > 0 của một khoản thu bắt buộc và kỳ (loại khoản tự nguyện)
    // <<< [S3-T09] kết thúc
    // >>> [S3-T12] bắt đầu: dịch vụ thống kê thu phí (US-32)
    public final FeeStatisticsService feeStatistics;  // [S3-T12] tổng phải thu / đã thu / còn lại theo khoản thu và theo tháng (cần quyền REPORT_VIEW)
    // <<< [S3-T12] kết thúc
    // >>> [S3-T16] bắt đầu: dịch vụ thống kê đợt đóng góp tự nguyện (US-33)
    public final ContributionStatisticsService contributions;  // [S3-T16] tổng số tiền và danh sách hộ đóng góp của từng đợt tự nguyện (cần quyền REPORT_VIEW)
    // <<< [S3-T16] kết thúc
    // >>> [S3-T19] bắt đầu: dịch vụ tìm nhân khẩu (US-28)
    public final ResidentSearchService residentSearch;  // [S3-T19] tìm nhân khẩu theo họ tên / thông tin cơ bản kèm hộ gia đình (cần quyền RESIDENT_VIEW)
    // <<< [S3-T19] kết thúc
    // >>> [S3-T22] bắt đầu: dịch vụ sao lưu và khôi phục dữ liệu (US-38)
    public final BackupService backups;  // [S3-T22][S3-T23] sao lưu một thao tác, xem trước và khôi phục tệp sao lưu (cần quyền BACKUP_RESTORE)
    // <<< [S3-T22] kết thúc
    // >>> [S3-T24] bắt đầu: bộ lập lịch sao lưu tự động (US-38, tùy chọn); chỉ được khởi chạy ở Frontend (App), không chạy trong kiểm thử
    public final BackupScheduler backupScheduler;  // [S3-T24] theo cấu hình backup.schedule và backup.dir
    // <<< [S3-T24] kết thúc
    // >>> [S1-T02] bắt đầu: các thành phần riêng và hàm tạo của AppContext

    private final AccountDao accountDao = new AccountDao();
    private final PasswordHasher hasher;

    public AppContext(AppConfig config, Database database, Clock clock) {
        this.config = config;
        this.database = database;
        this.clock = clock;
        AuthPolicy policy = config.authPolicy();
        this.hasher = new PasswordHasher(policy.pbkdf2Iterations());
        HouseholdDao householdDao = new HouseholdDao();
        ResidentDao residentDao = new ResidentDao();
        MovementDao movementDao = new MovementDao();
        TemporaryPeriodDao periodDao = new TemporaryPeriodDao();
        this.auth = new AuthService(database, accountDao, hasher, session, policy, clock);
        this.accounts = new AccountService(database, accountDao, hasher, session, policy);
        this.households = new HouseholdService(database, householdDao, residentDao, movementDao, periodDao, session, clock);
        this.residents = new ResidentService(database, residentDao, householdDao, movementDao, periodDao, session, clock);
        this.movements = new MovementService(database, residentDao, householdDao, movementDao, session, clock);
        this.periods = new TemporaryPeriodService(database, residentDao, periodDao, session, clock);
        // <<< [S1-T02] kết thúc
        // >>> [S2-T07] bắt đầu: danh sách cổng "khoản thu đã được sử dụng" (đã nối bảng khoản phải thu và bảng thanh toán ở hai vùng ngay dưới)
        List<FeeUsageGate> feeUsageGates = new ArrayList<>();
        // <<< [S2-T07] kết thúc
        // ĐIỂM NỐI cổng "khoản thu đã được sử dụng" (xem FeeUsageGate). Đã nối hai cổng bên dưới: receivables.fee_id (khối B) và payments.fee_id (khối C).
        // Bảng nào về sau tham chiếu khoản thu thì thêm một cổng tương tự trong VÙNG RIÊNG đặt ngay dưới dòng này; phải thêm TRƯỚC vùng lắp FeeService.
        // >>> [S2-T10][S2-T12] bắt đầu: nối cổng "khoản thu đã được sử dụng" với bảng khoản phải thu (AC-US17-02): khoản thu đã có khoản phải thu không xóa được
        feeUsageGates.add(FeeUsageGate.byReference("receivables", "fee_id"));
        // <<< [S2-T10][S2-T12] kết thúc
        // >>> [S2-T17][S2-T26] bắt đầu: nối cổng "khoản thu đã được sử dụng" với bảng thanh toán: khoản tự nguyện đã có đóng góp (không có khoản phải thu) cũng không xóa được
        feeUsageGates.add(FeeUsageGate.byReference("payments", "fee_id"));
        // <<< [S2-T17][S2-T26] kết thúc
        // >>> [S2-T01][S2-T03][S2-T05] bắt đầu: lắp ráp dịch vụ khoản thu (danh sách cổng được FeeService sao chép tại đây)
        this.fees = new FeeService(database, new FeeDao(), new FeePriceVersionDao(), session, clock, feeUsageGates);
        // <<< [S2-T01][S2-T03][S2-T05] kết thúc
        // >>> [S2-T10][S2-T11][S2-T13] bắt đầu: lắp ráp dịch vụ khoản phải thu (cần FeeService ở trên để kiểm tra khoản thu đang áp dụng và lấy đơn giá hiện hành)
        this.receivables = new ReceivableService(database, new ReceivableDao(), householdDao, this.fees, session);
        // <<< [S2-T10][S2-T11][S2-T13] kết thúc
        // >>> [S2-T17][S2-T19] bắt đầu: lắp ráp dịch vụ thanh toán (cần FeeService để kiểm tra khoản thu đang áp dụng)
        this.payments = new PaymentService(database, new PaymentDao(), new ReceivableDao(), householdDao, this.fees, session, clock);
        // <<< [S2-T17][S2-T19] kết thúc
        // >>> [S3-T01] bắt đầu: lắp ráp dịch vụ tìm hộ (chỉ cần DAO hộ và phiên đăng nhập; tổng nợ do [S3-T03] tính trong chính service)
        this.householdSearch = new HouseholdSearchService(database, householdDao, session);
        // <<< [S3-T01] kết thúc
        // >>> [S3-T05] bắt đầu: lắp ráp dịch vụ xem khoản thu của hộ (dùng lại PaymentService ở trên, không có DAO mới)
        this.householdFees = new HouseholdFeeOverviewService(database, householdDao, this.payments, session);
        // <<< [S3-T05] kết thúc
        // >>> [S3-T09] bắt đầu: lắp ráp dịch vụ hộ chưa đóng (dùng lại FeeService và PaymentService ở trên, không có DAO mới)
        this.unpaidHouseholds = new UnpaidHouseholdService(this.fees, this.payments, session);
        // <<< [S3-T09] kết thúc
        // >>> [S3-T12] bắt đầu: lắp ráp dịch vụ thống kê thu phí (dùng PaymentDao để đọc số dư mọi khoản phải thu bằng một truy vấn)
        this.feeStatistics = new FeeStatisticsService(database, new PaymentDao(), this.fees, session);
        // <<< [S3-T12] kết thúc
        // >>> [S3-T16] bắt đầu: lắp ráp dịch vụ thống kê đợt đóng góp (dùng PaymentDao để đọc các lần đóng góp và FeeService ở trên để lấy danh sách đợt)
        this.contributions = new ContributionStatisticsService(database, new PaymentDao(), this.fees, session);
        // <<< [S3-T16] kết thúc
        // >>> [S3-T19] bắt đầu: lắp ráp dịch vụ tìm nhân khẩu (dùng lại các DAO nhân khẩu, hộ, biến động, tạm trú ở trên)
        this.residentSearch = new ResidentSearchService(database, residentDao, householdDao, movementDao, periodDao, session, clock);
        // <<< [S3-T19] kết thúc
        // >>> [S3-T22] bắt đầu: lắp ráp dịch vụ sao lưu (đọc / ghi trực tiếp qua Database, không có DAO riêng)
        this.backups = new BackupService(database, session, clock);
        // <<< [S3-T22] kết thúc
        // >>> [S3-T24] bắt đầu: lắp ráp bộ lập lịch sao lưu (sai giá trị backup.schedule thì báo lỗi cấu hình ngay khi khởi động)
        this.backupScheduler = new BackupScheduler(this.backups, config.backupSchedule(), config.backupDir(), clock);
        // <<< [S3-T24] kết thúc
        // >>> [S1-T02] bắt đầu: đóng hàm tạo AppContext
    }
    // <<< [S1-T02] kết thúc

    // >>> [S1-T03] bắt đầu: fromLocalConfig: nạp cấu hình cục bộ và tạo kết nối
    /** Dùng khi chạy thật: cấu hình cục bộ + đồng hồ hệ thống. */
    public static AppContext fromLocalConfig() {
        AppConfig config = AppConfig.load();
        // Múi giờ cố định của Việt Nam để "hôm nay" không phụ thuộc múi giờ của máy (đúng với ngày hiệu lực, hết hạn, ngày sinh).
        return new AppContext(config, Database.from(config), Clock.system(ZoneId.of("Asia/Ho_Chi_Minh")));
    }
    // <<< [S1-T03] kết thúc

    // >>> [S1-T03][S1-T08] bắt đầu: initialiseDatabase: tạo bảng (T03) và tạo quản trị ban đầu (T08)
    /** Tạo bảng (an toàn khi chạy lại) và tạo quản trị ban đầu nếu chưa có tài khoản. @return true nếu vừa tạo quản trị. */
    public boolean initialiseDatabase() {
        SchemaLoader.createSchema(database);
        return AdminSeeder.seedIfEmpty(database, accountDao, hasher, config);
    }
    // <<< [S1-T03][S1-T08] kết thúc
}
