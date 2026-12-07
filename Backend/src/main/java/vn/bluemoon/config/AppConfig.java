package vn.bluemoon.config;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;

/**
 * [S1-T03] Cấu hình ứng dụng: giá trị mặc định + file cục bộ {@value #LOCAL_FILE} (không commit).
 * Đường dẫn file có thể đổi bằng -Dbluemoon.config=...
 * [S1-T08] Cung cấp tài khoản quản trị ban đầu từ file cục bộ, không có mật khẩu mặc định trong mã nguồn.
 */
public final class AppConfig {

    // >>> [S1-T03] bắt đầu: hằng số, giá trị mặc định (không có bí mật), load() từ file cục bộ, of() cho kiểm thử, getter kết nối
    public static final String LOCAL_FILE = "bluemoon.local.properties";
    public static final String CONFIG_PROPERTY = "bluemoon.config";

    private final Properties props = new Properties();

    private AppConfig() {
        // [S1-T03] giá trị mặc định (không chứa bí mật)
        props.setProperty("db.url", "jdbc:mysql://localhost:3306/bluemoon?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Ho_Chi_Minh");
        props.setProperty("db.user", "root");
        props.setProperty("db.password", "");
        props.setProperty("admin.username", "admin");
        // [S1-T12] giá trị đề xuất N = 5, thời gian khóa 15 phút
        props.setProperty("auth.max-failed-attempts", "5");
        props.setProperty("auth.lock-minutes", "15");
        // [S1-T16] đề xuất tối thiểu 8 ký tự
        props.setProperty("auth.min-password-length", "8");
        props.setProperty("auth.pbkdf2-iterations", "310000");
    }

    /** [S1-T03] Đọc cấu hình từ file cục bộ nếu có. */
    public static AppConfig load() {
        AppConfig config = new AppConfig();
        Path file = Path.of(System.getProperty(CONFIG_PROPERTY, LOCAL_FILE));
        if (Files.isRegularFile(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                config.props.load(reader);
            } catch (IOException e) {
                throw new IllegalStateException("Không đọc được file cấu hình " + file, e);
            }
        }
        return config;
    }

    /** Dùng cho kiểm thử: mặc định + các giá trị ghi đè. */
    public static AppConfig of(Map<String, String> overrides) {
        AppConfig config = new AppConfig();
        overrides.forEach(config.props::setProperty);
        return config;
    }

    public String dbUrl() {
        return props.getProperty("db.url");
    }

    public String dbUser() {
        return props.getProperty("db.user");
    }

    public String dbPassword() {
        return props.getProperty("db.password", "");
    }
    // <<< [S1-T03] kết thúc

    // >>> [S1-T08] bắt đầu: tài khoản quản trị ban đầu từ file cục bộ (không có mật khẩu mặc định)
    /** [S1-T08] Tên tài khoản quản trị ban đầu. */
    public String adminUsername() {
        return props.getProperty("admin.username", "admin").trim();
    }

    /** [S1-T08] Mật khẩu quản trị ban đầu; rỗng nếu chưa cấu hình. */
    public Optional<String> adminPassword() {
        String value = props.getProperty("admin.password", "");
        return value.isEmpty() ? Optional.empty() : Optional.of(value);
    }
    // <<< [S1-T08] kết thúc

    // >>> [S1-T07][S1-T12][S1-T16] bắt đầu: authPolicy(): số vòng PBKDF2, giới hạn đăng nhập sai và thời gian khóa, độ dài mật khẩu tối thiểu
    /** [S1-T12][S1-T16][S1-T07] Chính sách đăng nhập và mật khẩu. */
    public AuthPolicy authPolicy() {
        return new AuthPolicy(
                intValue("auth.max-failed-attempts"),
                Duration.ofMinutes(intValue("auth.lock-minutes")),
                intValue("auth.min-password-length"),
                intValue("auth.pbkdf2-iterations"));
    }
    // <<< [S1-T07][S1-T12][S1-T16] kết thúc

    // >>> [S3-T22] bắt đầu: thư mục sao lưu cấu hình (backup.dir), cũng là thư mục gợi ý của hộp chọn thư mục khi sao lưu bằng tay
    /** Thư mục sao lưu mặc định, tính từ thư mục chạy ứng dụng. */
    public static final String DEFAULT_BACKUP_DIR = "backups";

    /** Thư mục chứa các tệp sao lưu tự động (và là thư mục gợi ý khi sao lưu bằng tay). */
    public Path backupDir() {
        String value = props.getProperty("backup.dir", DEFAULT_BACKUP_DIR).trim();
        return Path.of(value.isEmpty() ? DEFAULT_BACKUP_DIR : value);
    }
    // <<< [S3-T22] kết thúc

    // >>> [S3-T24] bắt đầu: cấu hình sao lưu theo lịch (US-38): backup.schedule = off | daily và backup.dir; mặc định đặt trong hàm đọc (không sửa hàm tạo)
    /** Giá trị mặc định đề xuất của {@code backup.schedule}: hằng ngày (CHƯA CHỐT, chờ PO; xem docs/Luu_Y_Cho_PO_S3.md). */
    public static final String DEFAULT_BACKUP_SCHEDULE = "daily";

    /** Lịch sao lưu tự động; sai giá trị thì {@link IllegalArgumentException} (ứng dụng báo lỗi cấu hình khi khởi động). */
    public BackupSchedule backupSchedule() {
        return BackupSchedule.parse(props.getProperty("backup.schedule", DEFAULT_BACKUP_SCHEDULE));
    }
    // <<< [S3-T24] kết thúc

    // >>> [S1-T03] bắt đầu: đọc giá trị số nguyên từ cấu hình
    private int intValue(String key) {
        String raw = props.getProperty(key);
        try {
            return Integer.parseInt(raw.trim());
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Giá trị cấu hình " + key + " phải là số nguyên, hiện là: " + raw);
        }
    }
    // <<< [S1-T03] kết thúc
}
