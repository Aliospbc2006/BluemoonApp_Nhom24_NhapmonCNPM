package vn.bluemoon.app;

import java.time.Clock;
import java.time.ZoneId;

import vn.bluemoon.config.AppConfig;
import vn.bluemoon.config.AuthPolicy;
import vn.bluemoon.dao.AccountDao;
import vn.bluemoon.dao.HouseholdDao;
import vn.bluemoon.dao.MovementDao;
import vn.bluemoon.dao.ResidentDao;
import vn.bluemoon.dao.TemporaryPeriodDao;
import vn.bluemoon.db.Database;
import vn.bluemoon.db.SchemaLoader;
import vn.bluemoon.service.AccountService;
import vn.bluemoon.service.AdminSeeder;
import vn.bluemoon.service.AuthService;
import vn.bluemoon.service.HouseholdService;
import vn.bluemoon.service.MovementService;
import vn.bluemoon.service.PasswordHasher;
import vn.bluemoon.service.ResidentService;
import vn.bluemoon.service.SessionContext;
import vn.bluemoon.service.TemporaryPeriodService;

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
