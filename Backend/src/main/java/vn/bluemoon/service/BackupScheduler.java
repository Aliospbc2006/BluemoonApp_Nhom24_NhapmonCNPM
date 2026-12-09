package vn.bluemoon.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import vn.bluemoon.config.BackupSchedule;

/**
 * Sao lưu theo lịch (US-38, tùy chọn): cấu hình {@code backup.schedule = off | daily} và {@code backup.dir}. Một luồng nền (ScheduledExecutorService) kiểm tra
 * định kỳ xem đến hạn sao lưu chưa; thời điểm sao lưu gần nhất lấy từ DẤU THỜI GIAN TRONG TÊN các tệp của thư mục sao lưu nên khởi động lại ứng dụng
 * không sinh bản sao lưu thứ hai trong cùng ngày và không cần lưu trạng thái riêng. Việc "đến hạn chưa" là hàm thuần {@link #isDue} nhận thời điểm để kiểm thử.
 * Đây là TÁC VỤ HỆ THỐNG (không có người đăng nhập, chạy từ lúc mở ứng dụng): quyền của nó là cấu hình trong file cục bộ chứ không phải phiên người dùng.
 * Không tự xóa bản sao lưu cũ.
 */
public final class BackupScheduler {

    // >>> [S3-T24] bắt đầu: hàm "đến hạn chưa", tìm bản sao lưu gần nhất theo tên tệp, chạy một lượt kiểm tra, khởi chạy và dừng bộ lập lịch
    private static final Logger LOG = Logger.getLogger(BackupScheduler.class.getName());
    private static final Pattern BACKUP_NAME = Pattern.compile(
            "^" + Pattern.quote(BackupService.FILE_PREFIX) + "(\\d{8}_\\d{6})(?:_\\d+)?" + Pattern.quote(BackupService.FILE_EXTENSION) + "$");

    /** Chờ ít giây sau khi mở ứng dụng rồi kiểm tra lần đầu (không làm chậm màn hình đăng nhập), sau đó kiểm tra mỗi giờ. */
    static final Duration INITIAL_DELAY = Duration.ofSeconds(5);
    static final Duration CHECK_INTERVAL = Duration.ofHours(1);
    private static final long STOP_WAIT_SECONDS = 15;

    private final BackupService backups;
    private final BackupSchedule schedule;
    private final Path directory;
    private final Clock clock;
    private ScheduledExecutorService executor;
    private volatile String lastError;
    private volatile boolean checkedOnce;  // Rà soát S3-T41 (F-01): đã có ít nhất một lượt kiểm tra xong (thành công hay lỗi) chưa; dùng cho cảnh báo ở giao diện

    public BackupScheduler(BackupService backups, BackupSchedule schedule, Path directory, Clock clock) {
        this.backups = backups;
        this.schedule = schedule;
        this.directory = directory;
        this.clock = clock;
    }

    /**
     * Đến hạn sao lưu chưa. {@code OFF}: không bao giờ. {@code DAILY}: chưa có bản sao lưu nào, hoặc bản gần nhất thuộc một ngày dương lịch TRƯỚC ngày của
     * {@code now} (mỗi ngày có tối đa một bản tự động). Đồng hồ chạy lùi (bản gần nhất ở tương lai): chưa đến hạn.
     */
    public static boolean isDue(BackupSchedule schedule, Optional<LocalDateTime> lastBackup, LocalDateTime now) {
        if (schedule == BackupSchedule.OFF) {
            return false;
        }
        return lastBackup.isEmpty() || lastBackup.get().toLocalDate().isBefore(now.toLocalDate());
    }

    /** Thời điểm sao lưu gần nhất theo dấu thời gian trong tên tệp {@code bluemoon_backup_yyyyMMdd_HHmmss[_n].bmbak}; thư mục chưa có hoặc không có tệp: rỗng. */
    public static Optional<LocalDateTime> latestBackupTime(Path directory) {
        if (directory == null || !Files.isDirectory(directory)) {
            return Optional.empty();
        }
        try (Stream<Path> files = Files.list(directory)) {
            return files.map(file -> timeOf(file.getFileName().toString())).flatMap(Optional::stream).max(Comparator.naturalOrder());
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Không đọc được thư mục sao lưu " + directory, e);
            return Optional.empty();
        }
    }

    static Optional<LocalDateTime> timeOf(String fileName) {
        Matcher matcher = BACKUP_NAME.matcher(fileName);
        if (!matcher.matches()) {
            return Optional.empty();
        }
        try {
            return Optional.of(LocalDateTime.parse(matcher.group(1), BackupService.STAMP));
        } catch (DateTimeParseException e) {
            return Optional.empty();
        }
    }

    /** Một lượt kiểm tra: đến hạn thì sao lưu vào thư mục cấu hình. @return kết quả nếu vừa sao lưu. Chỉ dùng trong gói (bộ lập lịch và kiểm thử). */
    Optional<BackupResult> runIfDue(LocalDateTime now) {
        if (!isDue(schedule, latestBackupTime(directory), now)) {
            return Optional.empty();
        }
        return Optional.of(backups.writeBackup(directory));
    }

    /** Lỗi của lượt sao lưu tự động gần nhất (rỗng nếu lượt gần nhất thành công hoặc chưa chạy). */
    public Optional<String> lastError() {
        return Optional.ofNullable(lastError);
    }

    /** Bắt đầu kiểm tra định kỳ (luồng nền kiểu daemon: không giữ ứng dụng sống). Lịch {@code OFF} hoặc đã bắt đầu rồi: không làm gì. */
    public synchronized void start() {
        if (schedule == BackupSchedule.OFF || executor != null) {
            return;
        }
        executor = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "bluemoon-scheduled-backup");
            thread.setDaemon(true);
            return thread;
        });
        executor.scheduleWithFixedDelay(this::tick, INITIAL_DELAY.toMillis(), CHECK_INTERVAL.toMillis(), TimeUnit.MILLISECONDS);
    }

    /**
     * Một lượt chạy trên luồng nền; mọi lỗi được ghi nhận chứ không làm luồng dừng (nếu không ScheduledExecutorService sẽ lặng lẽ không chạy nữa).
     * Rà soát S3-T41 (F-01): bắt cả {@link Throwable} (kể cả {@link Error}, ví dụ thiếu bộ nhớ hay lỗi liên kết lớp), không chỉ {@link RuntimeException}: ngoại lệ lọt ra khỏi
     * lượt chạy định kỳ làm {@code scheduleWithFixedDelay} hủy mọi lượt sau mà không ai biết. Chỉ chạy một lượt, gọi từ bộ lập lịch và kiểm thử trong gói.
     */
    void tick() {
        try {
            Optional<BackupResult> result = runIfDue(LocalDateTime.now(clock));
            lastError = null;
            result.ifPresent(r -> LOG.info("Đã sao lưu theo lịch: " + r.file()));
        } catch (Throwable e) {
            lastError = e.getMessage() == null || e.getMessage().isBlank() ? e.getClass().getSimpleName() : e.getMessage();
            LOG.log(Level.WARNING, "Sao lưu theo lịch không thành công", e);
        } finally {
            checkedOnce = true;
        }
    }

    /** Dừng nhẹ nhàng khi tắt ứng dụng: không nhận lượt mới, chờ tối đa vài giây cho lượt đang chạy xong (tệp ghi dở không bao giờ mang tên thật). */
    public synchronized void stop() {
        if (executor == null) {
            return;
        }
        executor.shutdown();
        try {
            if (!executor.awaitTermination(STOP_WAIT_SECONDS, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
        executor = null;
    }
    // <<< [S3-T24] kết thúc

    // >>> [S3-T41] bắt đầu: cảnh báo cho người quản trị khi sao lưu theo lịch lỗi hoặc đã quá một ngày chưa có bản mới (Rà soát F-01)
    /** Quá ngần này kể từ bản sao lưu gần nhất (khi lịch bật và đã có ít nhất một lượt kiểm tra) thì cảnh báo. */
    static final Duration STALE_AFTER = Duration.ofDays(1);

    /**
     * Cảnh báo tiếng Việt (không kèm chi tiết kỹ thuật; chi tiết ở nhật ký) khi: lượt sao lưu tự động gần nhất bị lỗi, hoặc lịch đang bật, đã kiểm tra ít nhất một lần mà
     * bản sao lưu gần nhất cách {@code now} hơn {@link #STALE_AFTER} (hoặc chưa có bản nào). Lịch tắt: không cảnh báo vì người dùng chủ động sao lưu bằng tay.
     */
    public Optional<String> warningAt(LocalDateTime now) {
        if (schedule == BackupSchedule.OFF) {
            return Optional.empty();
        }
        if (lastError != null) {
            return Optional.of("Sao lưu tự động gần đây không thành công. Hãy kiểm tra thư mục sao lưu \"" + directory
                    + "\" (còn tồn tại, còn dung lượng, có quyền ghi) hoặc sao lưu bằng tay từ menu Hệ thống; chi tiết có trong nhật ký của ứng dụng.");
        }
        if (!checkedOnce) {
            return Optional.empty();
        }
        Optional<LocalDateTime> latest = latestBackupTime(directory);
        if (latest.isEmpty()) {
            return Optional.of("Chưa có bản sao lưu tự động nào trong thư mục \"" + directory + "\". Hãy kiểm tra thư mục sao lưu hoặc sao lưu bằng tay từ menu Hệ thống.");
        }
        if (Duration.between(latest.get(), now).compareTo(STALE_AFTER) > 0) {
            return Optional.of("Bản sao lưu tự động gần nhất là lúc " + latest.get().format(DISPLAY_TIME)
                    + ", đã hơn một ngày. Hãy kiểm tra thư mục sao lưu hoặc sao lưu bằng tay từ menu Hệ thống.");
        }
        return Optional.empty();
    }

    private static final DateTimeFormatter DISPLAY_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    /** {@link #warningAt} theo đồng hồ của ứng dụng. */
    public Optional<String> warning() {
        return warningAt(LocalDateTime.now(clock));
    }
    // <<< [S3-T41] kết thúc
}
