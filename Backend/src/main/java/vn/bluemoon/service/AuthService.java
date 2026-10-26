package vn.bluemoon.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;

import vn.bluemoon.config.AuthPolicy;
import vn.bluemoon.dao.AccountDao;
import vn.bluemoon.db.Database;
import vn.bluemoon.model.Account;

/**
 * Đăng nhập, đăng xuất, đổi mật khẩu.
 * [S1-T10] login: kiểm tra, một thông báo lỗi chung, không tạo phiên khi lỗi.
 * [S1-T12] Đếm đăng nhập sai liên tiếp, khóa tạm thời, đặt lại khi đăng nhập đúng.
 * [S1-T16] changePassword: kiểm tra mật khẩu hiện tại + quy tắc mật khẩu mới, cập nhật bản băm.
 */
public final class AuthService {

    // >>> [S1-T10] bắt đầu: khung dịch vụ: kết quả một lần thử đăng nhập, phụ thuộc, hàm tạo
    private enum Kind { SUCCESS, FAILED, LOCKED }

    private record Outcome(Kind kind, Account account) {
    }

    private final Database db;
    private final AccountDao accounts;
    private final PasswordHasher hasher;
    private final SessionContext context;
    private final AuthPolicy policy;
    private final Clock clock;

    public AuthService(Database db, AccountDao accounts, PasswordHasher hasher, SessionContext context,
                       AuthPolicy policy, Clock clock) {
        this.db = db;
        this.accounts = accounts;
        this.hasher = hasher;
        this.context = context;
        this.policy = policy;
        this.clock = clock;
    }
    // <<< [S1-T10] kết thúc

    // >>> [S1-T10] bắt đầu: login: chuẩn hóa tên, một thông báo lỗi chung, mở phiên khi đúng
    /** [S1-T10] Tên đăng nhập không phân biệt hoa thường và bỏ khoảng trắng hai đầu. */
    static String normalize(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * [S1-T10] AC-US01-01: đúng thì mở phiên (vai trò quyết định chức năng). AC-US01-02: sai thì ném
     * {@link LoginFailedException} với thông báo chung và không tạo phiên.
     */
    public Session login(String username, String password) {
        String name = normalize(username);
        if (name.isEmpty() || password == null || password.isEmpty()) {
            hasher.verifyAgainstDummy("x");
            throw LoginFailedException.badCredentials();
        }
        LocalDateTime now = LocalDateTime.now(clock);
        // Giao dịch phải commit cả khi đăng nhập thất bại (để lưu bộ đếm), nên không ném ngoại lệ bên trong.
        Outcome outcome = db.inTransaction(connection -> attempt(connection, name, password, now));
        switch (outcome.kind()) {
            case SUCCESS:
                Account a = outcome.account();
                Session session = new Session(a.id(), a.username(), a.fullName(), a.role());
                context.start(session);
                return session;
            case LOCKED:
                throw LoginFailedException.locked();
            default:
                throw LoginFailedException.badCredentials();
        }
    }
    // <<< [S1-T10] kết thúc

    // >>> [S1-T12] bắt đầu: attempt: khóa tạm thời, đếm sai liên tiếp, đặt lại khi đăng nhập đúng
    /** [S1-T12] Một lần thử đăng nhập: khóa, bộ đếm sai liên tiếp, đặt lại khi đúng. */
    private Outcome attempt(Connection c, String name, String password, LocalDateTime now) throws SQLException {
        Optional<Account> found = accounts.findByUsername(c, name);
        if (found.isEmpty()) {
            hasher.verifyAgainstDummy(password);
            return new Outcome(Kind.FAILED, null);
        }
        Account account = found.get();
        if (account.lockedUntil() != null) {
            if (now.isBefore(account.lockedUntil())) {
                // AC-US02-02: đang bị khóa thì từ chối kể cả khi mật khẩu đúng, không tăng bộ đếm.
                return new Outcome(Kind.LOCKED, null);
            }
            accounts.clearFailures(c, account.id()); // hết hạn khóa: bắt đầu đếm lại từ 0
            account = new Account(account.id(), account.username(), account.fullName(), account.role(),
                    account.password(), 0, null);
        }
        if (hasher.verify(password, account.password())) {
            if (account.failedAttempts() > 0) {
                accounts.clearFailures(c, account.id()); // AC-US02-03
            }
            return new Outcome(Kind.SUCCESS, account);
        }
        int failures = accounts.incrementFailedAttempts(c, account.id());
        if (failures >= policy.maxFailedAttempts()) {
            accounts.lock(c, account.id(), now.plus(policy.lockDuration())); // AC-US02-02
            return new Outcome(Kind.LOCKED, null);
        }
        return new Outcome(Kind.FAILED, null);
    }
    // <<< [S1-T12] kết thúc

    // >>> [S1-T10] bắt đầu: logout: kết thúc phiên
    public void logout() {
        context.end();
    }
    // <<< [S1-T10] kết thúc

}
