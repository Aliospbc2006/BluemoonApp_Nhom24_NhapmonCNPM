package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.DriverPropertyInfo;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.MutableClock;
import vn.bluemoon.app.AppContext;
import vn.bluemoon.config.AppConfig;
import vn.bluemoon.dao.AccountStatusDao;
import vn.bluemoon.dao.PaymentDao;
import vn.bluemoon.db.Database;
import vn.bluemoon.db.SchemaLoader;
import vn.bluemoon.model.AccountStatus;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.PaymentMethod;
import vn.bluemoon.model.Role;

// >>> [S2-T42] bắt đầu: test mức cô lập của giao dịch ghi (phát hiện F1 của lần rà soát Opus): chứng minh được trên H2 những gì chứng minh được
/**
 * [S2-T42] Phát hiện F1 (Cao) của lần rà soát Opus: mẫu "khóa dòng rồi đọc tổng" chỉ đúng khi câu đọc sau khóa thấy dữ liệu mới nhất. MySQL 8 mặc
 * định REPEATABLE READ nên mã đã sửa cho mọi giao dịch ghi của Sprint 2 chạy ở READ COMMITTED ({@link Database#inWriteTransaction}).
 *
 * <p>GIỚI HẠN: máy không có MySQL. Các test dưới đây chạy trên H2 nên chỉ chứng minh được (1) giao dịch ghi THẬT SỰ được đặt READ COMMITTED
 * khi kết nối mặc định là REPEATABLE READ (như MySQL), bằng một driver bao quanh ghi lại mức cô lập tại thời điểm commit, và (2) hai thanh toán
 * đồng thời vẫn không nộp vượt khi kết nối mặc định là REPEATABLE READ. Tính đúng trên InnoDB thật CHƯA được chạy kiểm chứng.
 */
class WriteIsolationTest {

    private static final String SPY_PREFIX = "jdbc:spyrr:";
    /** Mức cô lập tại mỗi lần commit / rollback của mọi kết nối mở qua driver bao quanh. */
    private static final List<Integer> ENDED_AT = new CopyOnWriteArrayList<>();

    /** Driver bao quanh H2: mọi kết nối mở ra mặc định REPEATABLE READ (như MySQL 8) và ghi lại mức cô lập khi commit / rollback. */
    private static final class SpyDriver implements Driver {
        @Override
        public Connection connect(String url, Properties info) throws SQLException {
            if (!acceptsURL(url)) {
                return null;
            }
            Connection real = DriverManager.getConnection("jdbc:" + url.substring(SPY_PREFIX.length()), info);
            real.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
            return (Connection) Proxy.newProxyInstance(WriteIsolationTest.class.getClassLoader(), new Class<?>[] {Connection.class},
                    (proxy, method, args) -> {
                        try {
                            if (method.getName().equals("commit") || method.getName().equals("rollback")) {
                                ENDED_AT.add(real.getTransactionIsolation());
                            }
                            return method.invoke(real, args);
                        } catch (InvocationTargetException e) {
                            throw e.getCause();
                        }
                    });
        }

        @Override
        public boolean acceptsURL(String url) {
            return url != null && url.startsWith(SPY_PREFIX);
        }

        @Override
        public DriverPropertyInfo[] getPropertyInfo(String url, Properties info) {
            return new DriverPropertyInfo[0];
        }

        @Override
        public int getMajorVersion() {
            return 1;
        }

        @Override
        public int getMinorVersion() {
            return 0;
        }

        @Override
        public boolean jdbcCompliant() {
            return false;
        }

        @Override
        public Logger getParentLogger() throws SQLFeatureNotSupportedException {
            throw new SQLFeatureNotSupportedException();
        }
    }

    private static final String TREASURER = "thu.quy";
    private static final String TREASURER_PASSWORD = "MatKhau#Thuquy1";
    private static final String ADMIN_PASSWORD = "Admin#12345";

    private Database db;
    private AppContext ctx;
    private Fee management;
    private long a101;
    private ExecutorService executor;

    @BeforeAll
    static void registerSpyDriver() throws SQLException {
        DriverManager.registerDriver(new SpyDriver());
    }

    @BeforeEach
    void setUp() {
        AppConfig config = AppConfig.of(Map.of("auth.pbkdf2-iterations", "1000", "admin.password", ADMIN_PASSWORD));
        db = new Database(SPY_PREFIX + "h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        MutableClock clock = new MutableClock(Instant.parse("2026-11-03T03:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"));
        ctx = new AppContext(config, db, clock);
        ctx.initialiseDatabase();
        ctx.auth.login("admin", ADMIN_PASSWORD);
        SchemaLoader.loadDemoData(db);
        ctx.accounts.create(TREASURER, "Thủ quỹ thử", Role.TREASURER, TREASURER_PASSWORD);
        management = ctx.fees.list(null, null).stream()
                .filter(f -> f.name().equals("Phí quản lý") && f.period().equals("11/2026")).findFirst().orElseThrow();
        ctx.receivables.generate(management.id());
        a101 = ctx.households.search("A-101").stream().filter(h -> h.apartmentNumber().equals("A-101")).findFirst().orElseThrow().id();
        ctx.auth.login(TREASURER, TREASURER_PASSWORD);
    }

    @AfterEach
    void tearDown() {
        if (executor != null) {
            executor.shutdownNow();
        }
    }

    private static PaymentForm form(long householdId, long feeId, String amount) {
        return new PaymentForm(householdId, feeId, amount, "03/11/2026", PaymentMethod.CASH);
    }

    private void loginAdmin() {
        ctx.auth.login("admin", ADMIN_PASSWORD);
    }

    private long idOf(String username) {
        return ctx.accounts.list().stream().filter(a -> a.username().equals(username)).findFirst().orElseThrow().id();
    }

    // ---------- (1) mức cô lập thật sự được đặt ----------

    @Test
    @DisplayName("F1: kết nối mở qua driver bao quanh mặc định REPEATABLE READ (như MySQL 8); inTransaction của Sprint 1 giữ nguyên mức đó")
    void default_connections_are_repeatable_read_like_mysql() {
        ENDED_AT.clear();
        db.inTransaction(c -> null);
        assertEquals(List.of(Connection.TRANSACTION_REPEATABLE_READ), ENDED_AT, "Cơ sở so sánh: S1 không đổi mức cô lập");
    }

    @Test
    @DisplayName("F1: Database.inWriteTransaction đặt READ COMMITTED cho giao dịch và rollback cũng ở mức đó")
    void in_write_transaction_sets_read_committed_and_does_not_leak() {
        ENDED_AT.clear();
        db.inWriteTransaction(c -> {
            assertEquals(Connection.TRANSACTION_READ_COMMITTED, c.getTransactionIsolation());
            return null;
        });
        try {
            db.inWriteTransaction(c -> {
                throw new IllegalStateException("thử rollback");
            });
        } catch (IllegalStateException expected) {
            // chỉ cần biết rollback xảy ra ở READ COMMITTED
        }
        db.inTransaction(c -> null);
        assertEquals(List.of(Connection.TRANSACTION_READ_COMMITTED, Connection.TRANSACTION_READ_COMMITTED,
                Connection.TRANSACTION_REPEATABLE_READ), ENDED_AT, "Mức cô lập không rò sang giao dịch kế tiếp (mỗi giao dịch một kết nối)");
    }

    @Test
    @DisplayName("F1: PaymentService.record / edit / cancel chạy MỘT giao dịch duy nhất ở READ COMMITTED")
    void payment_record_edit_and_cancel_commit_at_read_committed() {
        ENDED_AT.clear();
        long id = ctx.payments.record(form(a101, management.id(), "100.000")).payment().id();
        assertEquals(List.of(Connection.TRANSACTION_READ_COMMITTED), ENDED_AT, "record");

        ENDED_AT.clear();
        ctx.payments.edit(id, new PaymentEditForm("120.000", "03/11/2026", PaymentMethod.CASH, "Sửa số tiền"));
        assertEquals(List.of(Connection.TRANSACTION_READ_COMMITTED), ENDED_AT, "edit");

        ENDED_AT.clear();
        ctx.payments.cancel(id, "Ghi nhầm");
        assertEquals(List.of(Connection.TRANSACTION_READ_COMMITTED), ENDED_AT, "cancel");
    }

    @Test
    @DisplayName("F1: ghi nhận khoản tự nguyện cũng chạy ở READ COMMITTED (cùng một đường vào record)")
    void voluntary_payment_commits_at_read_committed() {
        Fee charity = ctx.fees.list(null, null).stream().filter(f -> f.name().equals("Quỹ từ thiện")).findFirst().orElseThrow();
        ENDED_AT.clear();
        ctx.payments.record(form(a101, charity.id(), "50.000"));
        assertEquals(List.of(Connection.TRANSACTION_READ_COMMITTED), ENDED_AT);
    }

    @Test
    @DisplayName("F1: AccountService.deactivate / reactivate / assignRole (khóa quản trị rồi đếm) chạy ở READ COMMITTED")
    void account_deactivate_reactivate_and_assign_role_commit_at_read_committed() {
        loginAdmin();
        ctx.accounts.create("admin2", "Quản trị thứ hai", Role.ADMIN, "MatKhau#Admin2x");
        long treasurer = idOf(TREASURER);
        long admin2 = idOf("admin2");

        ENDED_AT.clear();
        ctx.accounts.deactivate(treasurer);
        assertEquals(List.of(Connection.TRANSACTION_READ_COMMITTED), ENDED_AT, "deactivate");

        ENDED_AT.clear();
        ctx.accounts.reactivate(treasurer);
        assertEquals(List.of(Connection.TRANSACTION_READ_COMMITTED), ENDED_AT, "reactivate");

        ENDED_AT.clear();
        ctx.accounts.assignRole(admin2, Role.TREASURER);
        assertEquals(List.of(Connection.TRANSACTION_READ_COMMITTED), ENDED_AT, "assignRole");
    }

    // ---------- (2) hành vi đồng thời khi kết nối mặc định là REPEATABLE READ ----------

    @Test
    @DisplayName("F1: thanh toán đồng thời vẫn không nộp vượt khi kết nối mặc định là REPEATABLE READ (người đến sau thấy thanh toán của người trước)")
    void concurrent_payment_cannot_overpay_when_connections_default_to_repeatable_read() throws Exception {
        long receivableId = ctx.receivables.find(a101, management.id()).orElseThrow().id();
        PaymentDao dao = new PaymentDao();
        CountDownLatch locked = new CountDownLatch(1);
        executor = Executors.newSingleThreadExecutor();

        Future<?> first = executor.submit(() -> db.inTransaction(c -> {
            dao.lockReceivable(c, receivableId);
            locked.countDown();
            try {
                Thread.sleep(600);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            dao.insert(c, a101, management.id(), receivableId, "11/2026", new BigDecimal("507500.00"), LocalDate.of(2026, 11, 3),
                    PaymentMethod.CASH, "nguoi.thu.1", LocalDateTime.of(2026, 11, 3, 10, 0));
            return null;
        }));
        assertTrue(locked.await(5, TimeUnit.SECONDS));

        ValidationException e = org.junit.jupiter.api.Assertions.assertThrows(ValidationException.class,
                () -> ctx.payments.record(form(a101, management.id(), "507.500")));
        first.get(10, TimeUnit.SECONDS);

        assertTrue(e.fieldErrors().get("amount").contains("đã đóng đủ"), e.getMessage());
        assertEquals(1, ctx.payments.history(a101, management.id()).size());
    }

    @Test
    @DisplayName("F1: hai quản trị vô hiệu hóa lẫn nhau cùng lúc: người đến sau thấy quản trị kia đã bị vô hiệu hóa nên bị chặn (không để hệ thống hết quản trị)")
    void two_admins_cannot_disable_each_other_when_connections_default_to_repeatable_read() throws Exception {
        loginAdmin();
        ctx.accounts.create("admin2", "Quản trị thứ hai", Role.ADMIN, "MatKhau#Admin2x");
        long admin = idOf("admin");
        long admin2 = idOf("admin2");
        AccountStatusDao statuses = new AccountStatusDao();
        CountDownLatch locked = new CountDownLatch(1);
        executor = Executors.newSingleThreadExecutor();

        // Người thứ nhất (admin) khóa các quản trị, giữ khóa một lúc rồi vô hiệu hóa admin2.
        Future<?> first = executor.submit(() -> db.inTransaction(c -> {
            statuses.lockAdmins(c);
            locked.countDown();
            try {
                Thread.sleep(600);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            statuses.setStatus(c, admin2, AccountStatus.DISABLED, "admin");
            return null;
        }));
        assertTrue(locked.await(5, TimeUnit.SECONDS));

        // Người thứ hai (admin2) cùng lúc vô hiệu hóa admin. Nếu đếm quản trị bằng ảnh chụp cũ (cả hai còn hoạt động) thì cả hai cùng thành công.
        ctx.auth.login("admin2", "MatKhau#Admin2x");
        ValidationException e = org.junit.jupiter.api.Assertions.assertThrows(ValidationException.class, () -> ctx.accounts.deactivate(admin));
        first.get(10, TimeUnit.SECONDS);

        assertTrue(e.fieldErrors().get("account").contains("cuối cùng"), e.getMessage());
        assertEquals(1, ctx.accounts.listDetailed().stream().filter(a -> a.role() == Role.ADMIN && a.status() == AccountStatus.ACTIVE).count());
    }

    @Test
    @DisplayName("F1: hủy đồng thời một thanh toán ra thông báo nghiệp vụ tiếng Việt (không phải IllegalStateException), không thêm dòng lịch sử")
    void concurrent_cancel_gives_business_message_when_connections_default_to_repeatable_read() throws Exception {
        long id = ctx.payments.record(form(a101, management.id(), "100.000")).payment().id();
        long receivableId = ctx.receivables.find(a101, management.id()).orElseThrow().id();
        PaymentDao paymentDao = new PaymentDao();
        vn.bluemoon.dao.PaymentRevisionDao revisionDao = new vn.bluemoon.dao.PaymentRevisionDao();
        CountDownLatch locked = new CountDownLatch(1);
        executor = Executors.newSingleThreadExecutor();

        Future<?> first = executor.submit(() -> db.inTransaction(c -> {
            paymentDao.lockReceivable(c, receivableId);
            revisionDao.lockPayment(c, id);
            locked.countDown();
            try {
                Thread.sleep(600);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            revisionDao.markCancelled(c, id);
            revisionDao.insert(c, id, vn.bluemoon.model.PaymentRevisionType.CANCEL, "Người thứ nhất hủy", new BigDecimal("100000.00"),
                    LocalDate.of(2026, 11, 3), PaymentMethod.CASH, null, null, null, "nguoi.thu.1", LocalDateTime.of(2026, 11, 3, 10, 0));
            return null;
        }));
        assertTrue(locked.await(5, TimeUnit.SECONDS));

        ValidationException e = org.junit.jupiter.api.Assertions.assertThrows(ValidationException.class,
                () -> ctx.payments.cancel(id, "Người thứ hai hủy"));
        first.get(10, TimeUnit.SECONDS);

        assertTrue(e.fieldErrors().get("payment").contains("đã bị hủy"), e.getMessage());
        assertEquals(1, ctx.payments.revisionsOf(id).size(), "Chỉ có dòng lịch sử của người thứ nhất");
    }
}
// <<< [S2-T42] kết thúc
