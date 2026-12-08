package vn.bluemoon.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import vn.bluemoon.config.AuthPolicy;
import vn.bluemoon.dao.AccountDao;
import vn.bluemoon.dao.AccountStatusDao;
import vn.bluemoon.dao.DuplicateKeyException;
import vn.bluemoon.db.Database;
import vn.bluemoon.model.Account;
import vn.bluemoon.model.AccountDetail;
import vn.bluemoon.model.AccountStatus;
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
            // >>> [S3-T33] bắt đầu: báo trùng tên đăng nhập kèm cách khắc phục (AC-US40-03, rà soát R-12)
            errors.add("username", "Tên đăng nhập " + name + " đã tồn tại. Hãy chọn tên đăng nhập khác.");
            // <<< [S3-T33] kết thúc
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
        // >>> [S2-T42] bắt đầu: giao dịch READ COMMITTED để đếm quản trị sau khi khóa thấy thao tác vừa commit của người khác (F1)
        db.inWriteTransaction(c -> {
        // <<< [S2-T42] kết thúc
            Account account = accounts.findById(c, accountId)
                    .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản."));
            // >>> [S2-T38][S2-T42] bắt đầu: điều kiện "quản trị cuối cùng" tính theo quản trị ĐANG HOẠT ĐỘNG (S1 đếm cả tài khoản đã vô hiệu hóa)
            if (account.role() == Role.ADMIN && role != Role.ADMIN && isLastActiveAdmin(c, account)) {
            // <<< [S2-T38][S2-T42] kết thúc
                Errors errors = new Errors();
                errors.add("role", "Phải còn ít nhất một tài khoản Quản trị hệ thống.");
                errors.throwIfAny();
            }
            accounts.updateRole(c, accountId, role);
            return null;
        });
    }

    // >>> [S2-T37][S2-T38] bắt đầu: danh sách tài khoản có trạng thái, vô hiệu hóa / kích hoạt lại (không xóa), bảo vệ quản trị cuối cùng
    private final AccountStatusDao statuses = new AccountStatusDao();

    /** [S2-T37] Danh sách tài khoản kèm trạng thái (theo tên đăng nhập). Chỉ người có ACCOUNT_MANAGE. {@link #list()} của Sprint 1 giữ nguyên. */
    public List<AccountDetail> listDetailed() {
        context.require(Permission.ACCOUNT_MANAGE);
        return db.read(c -> {
            Map<Long, AccountStatus> status = statuses.findAll(c);
            return accounts.findAll(c).stream()
                    .map(a -> new AccountDetail(a.id(), a.username(), a.fullName(), a.role(),
                            status.getOrDefault(a.id(), AccountStatus.ACTIVE)))
                    .toList();
        });
    }

    /**
     * [S2-T38] AC-US41-03: vô hiệu hóa thay vì xóa. Tài khoản không đăng nhập được nữa nhưng dòng tài khoản và mọi lịch sử (ví dụ người ghi
     * thanh toán) được giữ lại. Từ chối khi đây là Quản trị hệ thống đang hoạt động CUỐI CÙNG (kể cả tự vô hiệu hóa chính mình). Phiên đang mở của
     * tài khoản đó (nếu có) chỉ kết thúc khi người đó đăng xuất.
     */
    public void deactivate(long accountId) {
        Session actor = context.require(Permission.ACCOUNT_MANAGE);
        db.inWriteTransaction(c -> {  // READ COMMITTED + khóa trước khi đọc (F1, F4), xem Ghi_Chu_Ma_S2.md mục 13
            // Thứ tự khóa DUY NHẤT: các dòng quản trị (theo id) rồi dòng tài khoản đích. Hai người cùng vô hiệu hóa MỘT tài khoản chạy lần lượt:
            // người đến sau thấy "đã bị vô hiệu hóa từ trước" thay vì cùng INSERT dòng trạng thái và gặp lỗi trùng khóa chính.
            statuses.lockAdmins(c);
            if (!statuses.lockAccount(c, accountId)) {
                throw new NotFoundException("Không tìm thấy tài khoản.");
            }
            Account account = accounts.findById(c, accountId)
                    .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản."));
            Errors errors = new Errors();
            if (statuses.isDisabled(c, accountId)) {
                errors.add("account", "Tài khoản " + account.username() + " đã bị vô hiệu hóa từ trước.");
            } else if (isLastActiveAdmin(c, account)) {
                errors.add("account", "Không thể vô hiệu hóa Quản trị hệ thống đang hoạt động cuối cùng: hệ thống phải còn ít nhất một quản trị viên đăng nhập được.");
            }
            errors.throwIfAny();
            statuses.setStatus(c, accountId, AccountStatus.DISABLED, actor.username());
            return null;
        });
    }

    /** [S2-T38] Kích hoạt lại tài khoản đã vô hiệu hóa (ĐỀ XUẤT, xem Luu_Y_Cho_PO_S2.md mục E3). Mật khẩu và vai trò giữ nguyên. */
    public void reactivate(long accountId) {
        Session actor = context.require(Permission.ACCOUNT_MANAGE);
        db.inWriteTransaction(c -> {  // READ COMMITTED + khóa dòng đích trước khi đọc trạng thái (F1, F4)
            if (!statuses.lockAccount(c, accountId)) {
                throw new NotFoundException("Không tìm thấy tài khoản.");
            }
            Account account = accounts.findById(c, accountId)
                    .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản."));
            if (!statuses.isDisabled(c, accountId)) {
                Errors errors = new Errors();
                errors.add("account", "Tài khoản " + account.username() + " đang hoạt động.");
                errors.throwIfAny();
            }
            statuses.setStatus(c, accountId, AccountStatus.ACTIVE, actor.username());
            return null;
        });
    }

    /**
     * Có phải Quản trị hệ thống đang hoạt động và là người DUY NHẤT như vậy không (thao tác hạ vai trò hoặc vô hiệu hóa sẽ để hệ thống không còn
     * quản trị nào). Khóa các dòng quản trị trước khi đếm. Tài khoản không phải quản trị, hoặc đã vô hiệu hóa, thì không bao giờ là "cuối cùng".
     */
    private boolean isLastActiveAdmin(Connection c, Account account) throws SQLException {
        if (account.role() != Role.ADMIN) {
            return false;
        }
        // Khóa trước, rồi mới đọc trạng thái: đọc trước khi khóa có thể thấy trạng thái cũ nếu người khác vừa kích hoạt lại hoặc vô hiệu hóa.
        statuses.lockAdmins(c);
        if (statuses.isDisabled(c, account.id())) {
            return false;
        }
        return statuses.countActiveAdmins(c) <= 1;
    }
    // <<< [S2-T37][S2-T38] kết thúc

    // >>> [S2-T39] bắt đầu: quản trị viên đặt mật khẩu tạm thời mới cho người quên mật khẩu
    /**
     * [S2-T39] AC-US41-04: đặt mật khẩu mới cho một tài khoản (người dùng quên mật khẩu). Mật khẩu kiểm tra bằng {@link PasswordRules} (cùng quy tắc
     * tạo tài khoản và đổi mật khẩu) và phải trùng ô xác nhận. Bản băm cũ bị ghi đè nên mật khẩu cũ hết dùng được; bộ đếm đăng nhập sai và thời điểm
     * hết khóa được gỡ (cùng câu UPDATE của {@link AccountDao#updatePassword}). Không đọc, không trả về, không ghi log mật khẩu nào. Không đổi trạng
     * thái hoạt động: tài khoản đã vô hiệu hóa vẫn bị vô hiệu hóa. Việc BUỘC đổi mật khẩu ở lần đăng nhập sau CHƯA có (xem Luu_Y_Cho_PO_S2.md mục E4).
     */
    public void resetPassword(long accountId, String newPassword, String confirmPassword) {
        context.require(Permission.ACCOUNT_MANAGE);
        Errors errors = new Errors();
        PasswordRules.check(newPassword, policy.minPasswordLength(), "password", errors);
        if (newPassword != null && !newPassword.equals(confirmPassword)) {
            errors.add("confirmPassword", "Mật khẩu xác nhận không khớp.");
        }
        errors.throwIfAny();
        db.inTransaction(c -> {
            Account account = accounts.findById(c, accountId)
                    .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản."));
            accounts.updatePassword(c, account.id(), hasher.hash(newPassword));
            return null;
        });
    }
    // <<< [S2-T39] kết thúc
}
