package vn.bluemoon;

import java.time.Instant;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import vn.bluemoon.app.AppContext;
import vn.bluemoon.config.AppConfig;
import vn.bluemoon.db.Database;
import vn.bluemoon.model.Gender;
import vn.bluemoon.model.Household;
import vn.bluemoon.model.Resident;
import vn.bluemoon.model.Role;
import vn.bluemoon.service.HouseholdForm;
import vn.bluemoon.service.ResidentForm;
import vn.bluemoon.service.Session;

/**
 * [S1-T02][S1-T03] Dựng ứng dụng thật trên H2 (chế độ MySQL), nạp đúng các script trong thư mục Database.
 * LƯU Ý: đây KHÔNG phải MySQL thật; kết quả kiểm thử trên H2 chưa thay thế được việc chạy thử trên MySQL.
 * Hôm nay trong đồng hồ giả là 03/11/2026 (ngày đầu Sprint 1 dự kiến).
 */
public final class TestApp {

    // >>> [S1-T02][S1-T03] bắt đầu: dựng ứng dụng thật trên H2 và nạp các script trong thư mục Database
    public static final String ADMIN_PASSWORD = "Admin#12345";

    public final AppContext ctx;
    public final Database db;
    public final MutableClock clock;

    private TestApp(AppContext ctx, Database db, MutableClock clock) {
        this.ctx = ctx;
        this.db = db;
        this.clock = clock;
    }

    public static TestApp create() {
        return create(Map.of());
    }

    public static TestApp create(Map<String, String> extraConfig) {
        Map<String, String> values = new HashMap<>();
        values.put("auth.pbkdf2-iterations", "1000"); // nhanh cho kiểm thử, mặc định thật là 310000
        values.put("admin.password", ADMIN_PASSWORD);
        values.putAll(extraConfig);
        AppConfig config = AppConfig.of(values);
        Database db = new Database("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        MutableClock clock = new MutableClock(Instant.parse("2026-11-03T03:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"));
        AppContext ctx = new AppContext(config, db, clock);
        ctx.initialiseDatabase();
        return new TestApp(ctx, db, clock);
    }

    public Session loginAdmin() {
        return ctx.auth.login("admin", ADMIN_PASSWORD);
    }

    /** Tạo tài khoản bằng quản trị viên rồi đăng xuất. */
    public void addAccount(String username, Role role, String password) {
        loginAdmin();
        ctx.accounts.create(username, "Người dùng " + username, role, password);
        ctx.auth.logout();
    }

    public static HouseholdForm householdForm(String apartment) {
        return new HouseholdForm(apartment, "Nguyễn Văn Test", "75.5", "0900000001");
    }

    public static ResidentForm residentForm(String name) {
        return new ResidentForm(name, "15/05/1990", Gender.MALE, "Chủ hộ", null);
    }

    /** Cần đã đăng nhập quản trị. */
    public Household household(String apartment) {
        return ctx.households.create(householdForm(apartment));
    }

    /** Cần đã đăng nhập quản trị. */
    public Resident resident(long householdId, String name) {
        return ctx.residents.add(householdId, residentForm(name));
    }

    public long countRows(String table) {
        return db.read(c -> {
            try (var st = c.createStatement(); var rs = st.executeQuery("SELECT COUNT(*) FROM " + table)) {
                rs.next();
                return rs.getLong(1);
            }
        });
    }
    // <<< [S1-T02][S1-T03] kết thúc
}
