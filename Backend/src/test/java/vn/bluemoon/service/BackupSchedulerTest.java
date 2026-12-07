package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vn.bluemoon.TestApp;
import vn.bluemoon.config.AppConfig;
import vn.bluemoon.config.BackupSchedule;

/**
 * [S3-T25] Test sao lưu theo lịch (US-38, tùy chọn; logic ở [S3-T24]): cấu hình {@code backup.schedule} / {@code backup.dir}, hàm "đến hạn chưa" nhận thời điểm,
 * tìm bản sao lưu gần nhất theo tên tệp, một lượt kiểm tra tạo đúng một bản mỗi ngày và khởi chạy / dừng bộ lập lịch. Không chờ đồng hồ thật.
 */
class BackupSchedulerTest {

    // >>> [S3-T25] bắt đầu: test cấu hình, hàm đến hạn, bản sao lưu gần nhất, một lượt kiểm tra theo đồng hồ giả, khởi chạy và dừng
    @TempDir
    Path dir;

    private static LocalDateTime at(int day, int hour, int minute) {
        return LocalDateTime.of(2026, 11, day, hour, minute, 0);
    }

    @Test
    @DisplayName("Cấu hình: mặc định hằng ngày và thư mục backups; off / daily không phân biệt hoa thường; giá trị lạ bị từ chối bằng tiếng Việt")
    void configuration_defaults_and_parsing() {
        AppConfig defaults = AppConfig.of(Map.of());
        assertEquals(BackupSchedule.DAILY, defaults.backupSchedule());
        assertEquals(Path.of("backups"), defaults.backupDir());
        assertEquals(BackupSchedule.OFF, AppConfig.of(Map.of("backup.schedule", " OFF ")).backupSchedule());
        assertEquals(BackupSchedule.DAILY, AppConfig.of(Map.of("backup.schedule", "Daily")).backupSchedule());
        assertEquals(Path.of("D:/sao-luu"), AppConfig.of(Map.of("backup.dir", " D:/sao-luu ")).backupDir());
        assertEquals(Path.of("backups"), AppConfig.of(Map.of("backup.dir", "  ")).backupDir());
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> AppConfig.of(Map.of("backup.schedule", "weekly")).backupSchedule());
        assertTrue(e.getMessage().contains("backup.schedule") && e.getMessage().contains("off hoặc daily"));
        assertThrows(IllegalArgumentException.class, () -> BackupSchedule.parse(null));
        // AppContext (cùng cấu hình) lắp ráp được bộ lập lịch; sai cấu hình báo ngay khi khởi động
        assertThrows(IllegalArgumentException.class, () -> TestApp.create(Map.of("backup.schedule", "weekly")));
        TestApp.create(Map.of("backup.schedule", "off"));
    }

    @Test
    @DisplayName("isDue: tắt thì không bao giờ; hằng ngày: chưa có bản nào, hoặc bản gần nhất thuộc ngày trước đó thì đến hạn; trong cùng ngày thì không")
    void is_due_is_a_pure_function_of_schedule_last_backup_and_now() {
        assertFalse(BackupScheduler.isDue(BackupSchedule.OFF, Optional.empty(), at(3, 10, 0)));
        assertFalse(BackupScheduler.isDue(BackupSchedule.OFF, Optional.of(at(1, 10, 0)), at(9, 10, 0)));

        assertTrue(BackupScheduler.isDue(BackupSchedule.DAILY, Optional.empty(), at(3, 10, 0)), "Chưa có bản sao lưu nào");
        assertTrue(BackupScheduler.isDue(BackupSchedule.DAILY, Optional.of(at(2, 23, 59)), at(3, 0, 1)), "Qua nửa đêm thì sang ngày mới");
        assertTrue(BackupScheduler.isDue(BackupSchedule.DAILY, Optional.of(at(1, 10, 0)), at(3, 10, 0)));
        assertFalse(BackupScheduler.isDue(BackupSchedule.DAILY, Optional.of(at(3, 0, 0)), at(3, 23, 59)), "Cùng ngày: mỗi ngày một bản");
        assertFalse(BackupScheduler.isDue(BackupSchedule.DAILY, Optional.of(at(3, 10, 0)), at(3, 10, 0)));
        assertFalse(BackupScheduler.isDue(BackupSchedule.DAILY, Optional.of(at(5, 10, 0)), at(3, 10, 0)), "Đồng hồ chạy lùi: chưa đến hạn");
    }

    @Test
    @DisplayName("Bản sao lưu gần nhất lấy từ dấu thời gian trong tên tệp; tệp khác, tệp tạm, ngày sai và thư mục chưa có đều bỏ qua")
    void latest_backup_time_is_read_from_file_names() throws Exception {
        assertEquals(Optional.empty(), BackupScheduler.latestBackupTime(dir.resolve("chua-co")));
        assertEquals(Optional.empty(), BackupScheduler.latestBackupTime(null));
        assertEquals(Optional.empty(), BackupScheduler.latestBackupTime(dir));
        for (String name : new String[] {"bluemoon_backup_20261101_080000.bmbak", "bluemoon_backup_20261102_235959.bmbak",
            "bluemoon_backup_20261102_235959_2.bmbak", "bluemoon_backup_20261103_090000.bmbak.tmp", "bluemoon_backup_20261201_000000.txt",
            "bluemoon_backup_20261399_000000.bmbak", "khac_20261231_000000.bmbak", "ghi-chu.bmbak"}) {
            Files.write(dir.resolve(name), new byte[] {1});
        }
        Files.createDirectory(dir.resolve("bluemoon_backup_20270101_000000.bmbak"));  // thư mục trùng tên vẫn tính theo tên (chỉ tên tệp được đọc)
        assertEquals(Optional.of(LocalDateTime.of(2027, 1, 1, 0, 0, 0)), BackupScheduler.latestBackupTime(dir));
        Files.delete(dir.resolve("bluemoon_backup_20270101_000000.bmbak"));
        assertEquals(Optional.of(LocalDateTime.of(2026, 11, 2, 23, 59, 59)), BackupScheduler.latestBackupTime(dir));
        assertEquals(Optional.empty(), BackupScheduler.timeOf("bluemoon_backup_20261301_000000.bmbak"));
        assertEquals(Optional.of(at(2, 23, 59).plusSeconds(59)), BackupScheduler.timeOf("bluemoon_backup_20261102_235959_7.bmbak"));
    }

    @Test
    @DisplayName("Một lượt kiểm tra: đến hạn thì tạo đúng một bản hợp lệ, cùng ngày không tạo thêm, sang ngày mới tạo bản mới; lịch off không tạo gì")
    void run_if_due_creates_at_most_one_backup_per_day() throws Exception {
        TestApp app = TestApp.create();
        Path folder = dir.resolve("tu-dong");
        BackupScheduler scheduler = new BackupScheduler(app.ctx.backups, BackupSchedule.DAILY, folder, app.clock);
        LocalDateTime now = LocalDateTime.now(app.clock);  // 03/11/2026 10:00 giờ Việt Nam

        Optional<BackupResult> first = scheduler.runIfDue(now);
        assertTrue(first.isPresent());
        assertEquals("bluemoon_backup_20261103_100000.bmbak", first.get().fileName());
        assertEquals(Optional.of(now), BackupScheduler.latestBackupTime(folder));
        assertEquals(Optional.empty(), scheduler.runIfDue(now.plusHours(5)), "Cùng ngày: không sao lưu thêm");
        // khởi động lại (bộ lập lịch mới, cùng thư mục) vẫn nhận ra bản đã có
        assertEquals(Optional.empty(), new BackupScheduler(app.ctx.backups, BackupSchedule.DAILY, folder, app.clock).runIfDue(now.plusHours(5)));

        app.clock.advanceDays(1);
        Optional<BackupResult> next = scheduler.runIfDue(LocalDateTime.now(app.clock));
        assertEquals("bluemoon_backup_20261104_100000.bmbak", next.orElseThrow().fileName());
        try (Stream<Path> files = Files.list(folder)) {
            assertEquals(2, files.count());
        }
        // bản tự động là tệp hợp lệ, khôi phục xem trước được (cần Quản trị đăng nhập)
        app.loginAdmin();
        assertEquals(app.countRows("accounts"), app.ctx.backups.preview(first.get().file()).rowCount("accounts"));

        Path offFolder = dir.resolve("tat");
        BackupScheduler off = new BackupScheduler(app.ctx.backups, BackupSchedule.OFF, offFolder, app.clock);
        assertEquals(Optional.empty(), off.runIfDue(now));
        assertFalse(Files.exists(offFolder));
    }

    @Test
    @DisplayName("Sao lưu theo lịch là tác vụ hệ thống: chạy được khi chưa ai đăng nhập; sao lưu bằng tay vẫn cần đăng nhập và quyền")
    void scheduled_backup_is_a_system_job_while_manual_backup_still_needs_the_permission() {
        TestApp app = TestApp.create();
        assertTrue(app.ctx.session.current().isEmpty());
        BackupScheduler scheduler = new BackupScheduler(app.ctx.backups, BackupSchedule.DAILY, dir.resolve("he-thong"), app.clock);
        assertTrue(scheduler.runIfDue(LocalDateTime.now(app.clock)).isPresent());
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.backups.backup(dir.resolve("tay")));
        assertFalse(Files.exists(dir.resolve("tay")));
    }

    @Test
    @DisplayName("Khởi chạy và dừng bộ lập lịch: lịch off không tạo luồng; dừng nhanh, dừng nhiều lần không lỗi, không tạo tệp trước lượt kiểm tra đầu")
    void start_and_stop_are_safe_and_prompt() {
        TestApp app = TestApp.create();
        BackupScheduler off = new BackupScheduler(app.ctx.backups, BackupSchedule.OFF, dir.resolve("off"), app.clock);
        off.start();
        off.stop();

        BackupScheduler daily = new BackupScheduler(app.ctx.backups, BackupSchedule.DAILY, dir.resolve("daily"), app.clock);
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            daily.start();
            daily.start();  // gọi lại không tạo luồng thứ hai
            daily.stop();
            daily.stop();
        });
        assertFalse(Files.exists(dir.resolve("daily")), "Dừng trước lượt đầu tiên (chờ " + BackupScheduler.INITIAL_DELAY.toSeconds() + " giây) thì chưa sao lưu");
        assertEquals(Optional.empty(), daily.lastError());
    }
    // <<< [S3-T25] kết thúc
}
