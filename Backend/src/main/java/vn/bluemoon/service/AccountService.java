package vn.bluemoon.service;

import java.util.List;
import java.util.regex.Pattern;

import vn.bluemoon.config.AuthPolicy;
import vn.bluemoon.dao.AccountDao;
import vn.bluemoon.dao.DuplicateKeyException;
import vn.bluemoon.db.Database;
import vn.bluemoon.model.Account;
import vn.bluemoon.model.AccountSummary;
import vn.bluemoon.model.Role;

/**
 * [S1-T46] Vai trò gắn với tài khoản và việc quản trị viên gán vai trò (AC-US05). Chỉ người có quyền ACCOUNT_MANAGE
 * (Quản trị hệ thống) được dùng. Vai trò mới có hiệu lực ở lần đăng nhập sau của tài khoản đó.
 */
public final class AccountService {

    private static final Pattern USERNAME = Pattern.compile("[a-z0-9._-]{3,50}");

    private final Database db;
    private final AccountDao accounts;
    private final PasswordHasher hasher;
    private final SessionContext context;
    private final AuthPolicy policy;

    public AccountService(Database db, AccountDao accounts, PasswordHasher hasher, SessionContext context,
                          AuthPolicy policy) {
        this.db = db;
        this.accounts = accounts;
        this.hasher = hasher;
        this.context = context;
        this.policy = policy;
    }

    public List<AccountSummary> list() {
        context.require(Permission.ACCOUNT_MANAGE);
        return db.read(c -> accounts.findAll(c).stream()
                .map(a -> new AccountSummary(a.id(), a.username(), a.fullName(), a.role()))
                .toList());
    }

    public AccountSummary create(String username, String fullName, Role role, String password) {
        context.require(Permission.ACCOUNT_MANAGE);
        Errors errors = new Errors();
        String name = AuthService.normalize(username);
        if (!USERNAME.matcher(name).matches()) {
            errors.add("username", "Tên đăng nhập gồm 3-50 ký tự: chữ thường không dấu, số, dấu chấm, gạch dưới hoặc gạch ngang.");
        }
        String display = fullName == null ? "" : fullName.trim();
        if (display.isEmpty()) {
            errors.add("fullName", "Họ tên là bắt buộc.");
        } else if (display.length() > 100) {
            errors.add("fullName", "Họ tên không được dài quá 100 ký tự.");
        }
        if (role == null) {
            errors.add("role", "Vui lòng chọn vai trò.");
        }
        PasswordRules.check(password, policy.minPasswordLength(), "password", errors);
        errors.throwIfAny();
        try {
            long id = db.inTransaction(c -> accounts.insert(c, name, display, role, hasher.hash(password)));
            return new AccountSummary(id, name, display, role);
        } catch (DuplicateKeyException e) {
            errors.add("username", "Tên đăng nhập " + name + " đã tồn tại.");
            errors.throwIfAny();
            throw e;
        }
    }

    /** Không cho hạ vai trò của Quản trị hệ thống cuối cùng để hệ thống luôn có người quản trị. */
    public void assignRole(long accountId, Role role) {
        context.require(Permission.ACCOUNT_MANAGE);
        if (role == null) {
            Errors errors = new Errors();
            errors.add("role", "Vui lòng chọn vai trò.");
            errors.throwIfAny();
        }
        db.inTransaction(c -> {
            Account account = accounts.findById(c, accountId)
                    .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản."));
            if (account.role() == Role.ADMIN && role != Role.ADMIN && accounts.countByRole(c, Role.ADMIN) <= 1) {
                Errors errors = new Errors();
                errors.add("role", "Phải còn ít nhất một tài khoản Quản trị hệ thống.");
                errors.throwIfAny();
            }
            accounts.updateRole(c, accountId, role);
            return null;
        });
    }
}
