package vn.bluemoon.service;

import vn.bluemoon.config.AppConfig;
import vn.bluemoon.dao.AccountDao;
import vn.bluemoon.db.Database;
import vn.bluemoon.model.Role;

/**
 * [S1-T08] Tạo tài khoản quản trị ban đầu từ cấu hình cục bộ (bluemoon.local.properties, không commit).
 * Không có mật khẩu mặc định trong mã nguồn hay trong repo; chỉ chạy khi bảng accounts còn trống.
 */
public final class AdminSeeder {

    private AdminSeeder() {
    }

    /** @return true nếu vừa tạo tài khoản quản trị, false nếu đã có tài khoản. */
    public static boolean seedIfEmpty(Database db, AccountDao accounts, PasswordHasher hasher, AppConfig config) {
        return db.inTransaction(c -> {
            if (accounts.count(c) > 0) {
                return false;
            }
            String password = config.adminPassword().orElseThrow(() -> new IllegalStateException(
                    "Chưa có tài khoản nào. Hãy đặt admin.password trong " + AppConfig.LOCAL_FILE
                            + " (xem file mẫu bluemoon.local.properties.example) rồi chạy lại."));
            int min = config.authPolicy().minPasswordLength();
            if (password.length() < min) {
                throw new IllegalStateException("admin.password phải có ít nhất " + min + " ký tự.");
            }
            accounts.insert(c, AuthService.normalize(config.adminUsername()), "Quản trị hệ thống", Role.ADMIN,
                    hasher.hash(password));
            return true;
        });
    }
}
