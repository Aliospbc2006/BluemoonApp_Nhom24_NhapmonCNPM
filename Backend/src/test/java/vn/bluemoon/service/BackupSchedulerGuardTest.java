package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vn.bluemoon.TestApp;
import vn.bluemoon.config.BackupSchedule;

/**
 * [S3-T41] Test sửa F-01 (logic ở [S3-T24], sửa tại chỗ kèm chú thích "Rà soát S3-T41"): lượt sao lưu theo lịch gặp lỗi (kể cả {@link Error}) KHÔNG làm luồng nền chết im lặng,
 * lỗi được ghi nhận ở {@code lastError}, và {@code warningAt} cho giao diện cảnh báo bằng tiếng Việt không lộ chi tiết kỹ thuật. Không chờ đồng hồ thật.
 */
class BackupSchedulerGuardTest {

    // >>> [S3-T41] bắt đầu: test F-01: tick() bắt Throwable, luồng định kỳ vẫn chạy tiếp, cảnh báo cho Quản trị
    @TempDir
    Path dir;

    /** Đồng hồ ném lỗi ở lần đọc thứ {@code failAt} (lỗi tùy chọn, kể cả Error), các lần khác chạy như đồng hồ của kiểm thử. */
    private static class FlakyClock extends Clock {
        private final Clock base;
        private final AtomicInteger calls = new AtomicInteger();
        private final int failFrom;
        private final int failTo;
        private final Throwable failure;

        FlakyClock(Clock base, int failFrom, int failTo, Throwable failure) {
            this.base = base;
            this.failFrom = failFrom;
            this.failTo = failTo;
            this.failure = failure;
        }

        @Override
        public ZoneId getZone() {
            return base.getZone();
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return new FlakyClock(base.withZone(zone), failFrom, failTo, failure);
        }

        @Override
        public Instant instant() {
            int call = calls.incrementAndGet();
            if (call >= failFrom && call <= failTo) {
                if (failure instanceof Error error) {
                    throw error;
                }
                throw (RuntimeException) failure;
            }
            return base.instant();
        }
    }

    @Test
    @DisplayName("tick() gặp lỗi thường: ghi lastError, không ném ra ngoài; lượt sau thành công thì xóa lastError và tạo bản sao lưu")
    void tick_records_runtime_error_and_recovers() {
        TestApp app = TestApp.create();
        FlakyClock clock = new FlakyClock(app.clock, 1, 1, new IllegalStateException("giả lập lỗi đọc đồng hồ"));
        BackupScheduler scheduler = new BackupScheduler(app.ctx.backups, BackupSchedule.DAILY, dir.resolve("loi"), clock);
        scheduler.tick();
        assertEquals(Optional.of("giả lập lỗi đọc đồng hồ"), scheduler.lastError());
        assertFalse(Files.exists(dir.resolve("loi")));
        scheduler.tick();
        assertEquals(Optional.empty(), scheduler.lastError());
        assertTrue(BackupScheduler.latestBackupTime(dir.resolve("loi")).isPresent());
    }

    @Test
    @DisplayName("tick() gặp Error (không phải RuntimeException): không ném ra ngoài, lastError có giá trị (kể cả khi Error không có thông điệp)")
    void tick_survives_an_error() {
        TestApp app = TestApp.create();
        BackupScheduler withMessage = new BackupScheduler(app.ctx.backups, BackupSchedule.DAILY, dir.resolve("a"),
                new FlakyClock(app.clock, 1, 1, new AssertionError("giả lập Error")));
        withMessage.tick();
        assertEquals(Optional.of("giả lập Error"), withMessage.lastError());
        BackupScheduler withoutMessage = new BackupScheduler(app.ctx.backups, BackupSchedule.DAILY, dir.resolve("b"),
                new FlakyClock(app.clock, 1, 1, new NoClassDefFoundError()));
        withoutMessage.tick();
        assertEquals(Optional.of("NoClassDefFoundError"), withoutMessage.lastError());
    }

    @Test
    @DisplayName("Chạy định kỳ thật: lượt đầu ném RuntimeException, lượt hai ném Error; luồng của ScheduledExecutorService vẫn sống và lượt sau tạo bản sao lưu")
    void periodic_thread_keeps_running_after_error() throws Exception {
        TestApp app = TestApp.create();
        AtomicInteger ticks = new AtomicInteger();
        Clock clock = new FlakyClock(app.clock, 1, 1, new IllegalStateException("lần một")) {
            @Override
            public Instant instant() {
                if (ticks.incrementAndGet() == 2) {
                    throw new StackOverflowError("giả lập lần hai");
                }
                return super.instant();
            }
        };
        Path folder = dir.resolve("dinh-ky");
        BackupScheduler scheduler = new BackupScheduler(app.ctx.backups, BackupSchedule.DAILY, folder, clock);
        ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor();
        try {
            executor.scheduleWithFixedDelay(scheduler::tick, 0, 50, TimeUnit.MILLISECONDS);
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
            while (BackupScheduler.latestBackupTime(folder).isEmpty() && System.nanoTime() < deadline) {
                Thread.sleep(25);
            }
        } finally {
            executor.shutdownNow();
        }
        assertTrue(ticks.get() >= 3, "Phải có ít nhất ba lượt, nghĩa là luồng sống qua cả RuntimeException lẫn Error: " + ticks.get());
        assertTrue(BackupScheduler.latestBackupTime(folder).isPresent(), "Lượt sau lỗi phải tạo được bản sao lưu");
    }

    @Test
    @DisplayName("Cảnh báo cho Quản trị: lịch tắt thì không; chưa có lượt kiểm tra nào thì không; lỗi thì có (tiếng Việt, không lộ chi tiết kỹ thuật); bản mới nhất quá một ngày thì có; vừa sao lưu thì hết")
    void warning_follows_error_and_staleness() {
        TestApp app = TestApp.create();
        LocalDateTime now = LocalDateTime.now(app.clock);
        Path folder = dir.resolve("canh-bao");

        BackupScheduler off = new BackupScheduler(app.ctx.backups, BackupSchedule.OFF, folder, app.clock);
        off.tick();
        assertEquals(Optional.empty(), off.warningAt(now.plusDays(30)), "Lịch tắt: không cảnh báo");

        FlakyClock clock = new FlakyClock(app.clock, 1, 1, new IllegalStateException("java.io.IOException: Access is denied: D:/bi-mat/x"));
        BackupScheduler scheduler = new BackupScheduler(app.ctx.backups, BackupSchedule.DAILY, folder, clock);
        assertEquals(Optional.empty(), scheduler.warningAt(now), "Chưa kiểm tra lần nào: chưa cảnh báo (tránh báo oan lúc vừa mở ứng dụng)");
        scheduler.tick();  // lỗi
        String errorWarning = scheduler.warningAt(now).orElseThrow();
        assertTrue(errorWarning.contains("Sao lưu tự động gần đây không thành công"), errorWarning);
        assertFalse(errorWarning.contains("IOException") || errorWarning.contains("Access is denied") || errorWarning.contains("bi-mat"), "Không lộ chi tiết kỹ thuật: " + errorWarning);

        scheduler.tick();  // thành công: có bản mới
        assertEquals(Optional.empty(), scheduler.lastError());
        assertEquals(Optional.empty(), scheduler.warningAt(now.plusHours(23)));
        String stale = scheduler.warningAt(now.plusDays(1).plusMinutes(1)).orElseThrow();
        assertTrue(stale.contains("đã hơn một ngày") && stale.contains("03/11/2026 10:00"), stale);
        assertEquals(Optional.empty(), scheduler.warningAt(now.plusDays(1)), "Đúng một ngày chưa quá hạn");
        assertEquals(scheduler.warningAt(LocalDateTime.now(app.clock)), scheduler.warning());

        // đã kiểm tra mà thư mục không có bản sao lưu nào (lượt kiểm tra lỗi rồi thư mục bị xóa tay): vẫn có cảnh báo
        BackupScheduler empty = new BackupScheduler(app.ctx.backups, BackupSchedule.DAILY, dir.resolve("trong"),
                new FlakyClock(app.clock, 1, 1, new IllegalStateException("x")));
        empty.tick();
        assertTrue(empty.warningAt(now).isPresent());
    }
    // <<< [S3-T41] kết thúc
}
