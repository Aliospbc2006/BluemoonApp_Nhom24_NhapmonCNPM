package vn.bluemoon.service;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.CharacterCodingException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.AclEntry;
import java.nio.file.attribute.AclEntryPermission;
import java.nio.file.attribute.AclEntryType;
import java.nio.file.attribute.AclFileAttributeView;
import java.nio.file.attribute.PosixFilePermissions;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import vn.bluemoon.db.Database;

/**
 * Sao lưu và khôi phục toàn bộ dữ liệu hệ thống (US-38) bằng JDBC logic: đọc / ghi từng bảng qua kết nối của ứng dụng, KHÔNG dùng {@code mysqldump}
 * nên chạy giống nhau trên MySQL và H2, nhưng cũng chỉ sao lưu DỮ LIỆU các bảng của ứng dụng (không sao lưu tài khoản MySQL, quyền, định nghĩa bảng).
 * [S3-T22] Sao lưu: MỘT thao tác tạo MỘT tệp có dấu thời gian. [S3-T23] Khôi phục: xác nhận rõ ràng, một giao dịch, tệp hỏng thì CSDL giữ nguyên.
 * Quyền: {@link Permission#BACKUP_RESTORE} (chỉ Quản trị), kiểm tra ở tầng service. Ngoại lệ DUY NHẤT: việc sao lưu theo lịch của {@link BackupScheduler}
 * chạy như tác vụ hệ thống (không có người đăng nhập) qua hàm nội bộ {@link #writeBackup}, được bật bởi cấu hình {@code backup.schedule}.
 */
public final class BackupService {

    // >>> [S3-T22] bắt đầu: danh sách bảng theo thứ tự khóa ngoại, tên tệp có dấu thời gian, sao lưu một thao tác (đọc ảnh chụp nhất quán, ghi tệp tạm rồi đổi tên)
    /**
     * MỌI bảng của hệ thống theo thứ tự khóa ngoại (bảng cha trước bảng con): script 01 đến 11. Sao lưu và chèn lại theo thứ tự này, xóa theo thứ tự ngược lại.
     * Thêm bảng mới ở sprint sau thì PHẢI thêm vào đây (test {@code BackupRestoreTest} so với danh sách bảng thật của CSDL để không bỏ sót).
     */
    public static final List<String> TABLES = List.of(
            "accounts",            // 01
            "account_status",      // 11 (khóa ngoại tới accounts)
            "households",          // 02
            "residents",           // 03
            "movements",           // 04
            "temporary_periods",   // 05
            "fees",                // 06
            "fee_price_versions",  // 07
            "receivables",         // 08
            "payments",            // 09
            "payment_revisions");  // 10

    public static final String FILE_PREFIX = "bluemoon_backup_";
    public static final String FILE_EXTENSION = ".bmbak";
    static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private final Database db;
    private final SessionContext context;
    private final Clock clock;

    public BackupService(Database db, SessionContext context, Clock clock) {
        this.db = db;
        this.context = context;
        this.clock = clock;
    }

    /** Tên tệp sao lưu có dấu thời gian: {@code bluemoon_backup_yyyyMMdd_HHmmss.bmbak}. */
    public static String fileName(LocalDateTime time) {
        return FILE_PREFIX + STAMP.format(time) + FILE_EXTENSION;
    }

    /**
     * AC-US38-01: sao lưu MỌI bảng vào MỘT tệp mới có dấu thời gian trong thư mục {@code directory} (tạo thư mục nếu chưa có). Cần quyền
     * {@link Permission#BACKUP_RESTORE}. Dữ liệu được đọc từ MỘT ảnh chụp nhất quán của CSDL; tệp được ghi vào tệp tạm rồi đổi tên nên không bao giờ có tệp
     * sao lưu dở dang mang tên thật. Hai lần sao lưu trong cùng một giây không ghi đè nhau (thêm hậu tố {@code _2}, {@code _3}).
     * Tệp chứa mã băm mật khẩu và dữ liệu cá nhân: người dùng phải bảo vệ tệp này.
     */
    public BackupResult backup(Path directory) {
        context.require(Permission.BACKUP_RESTORE);
        return writeBackup(directory);
    }

    /**
     * Khóa dùng chung cho mọi lượt ghi tệp sao lưu trong tiến trình. Rà soát S3-T41 (F-05): sao lưu bằng tay (luồng giao diện) và sao lưu theo lịch (luồng nền)
     * có thể cùng chạy; mỗi lượt giữ khóa suốt lúc ghi tệp tạm và đổi tên nên hai lượt không giẫm lên tên tệp của nhau (giữa hai tiến trình, việc đổi tên
     * KHÔNG ghi đè tệp đã có là lớp bảo vệ thứ hai, xem {@link #moveIntoPlace}).
     */
    private static final Object WRITE_LOCK = new Object();

    /** Lõi sao lưu, KHÔNG kiểm tra phiên: chỉ gọi từ {@link #backup} (đã kiểm quyền) và {@link BackupScheduler} (tác vụ hệ thống theo cấu hình). */
    BackupResult writeBackup(Path directory) {
        if (directory == null) {
            throw new ValidationException(Map.of("directory", "Hãy chọn thư mục lưu tệp sao lưu."));
        }
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
        Path temp = null;
        try {
            synchronized (WRITE_LOCK) {
                prepareDirectory(directory);
                temp = createPrivateTempFile(directory);
                BackupSummary summary;
                try (OutputStream out = Files.newOutputStream(temp);
                     BackupFormat.FileWriter writer = new BackupFormat.FileWriter(out, now)) {
                    summary = db.read(connection -> {
                        try {
                            return export(connection, writer, now);
                        } catch (IOException e) {
                            throw new UncheckedIOException(e);
                        }
                    });
                    writer.finish();
                }
                Path target = moveIntoPlace(temp, directory, now);
                return new BackupResult(target, summary);
            }
        } catch (IOException | UncheckedIOException e) {
            deleteQuietly(temp);
            IOException cause = e instanceof UncheckedIOException unchecked ? unchecked.getCause() : (IOException) e;
            // Rà soát R-06: không đưa chữ tiếng Anh của hệ điều hành ra người dùng; chi tiết ghi nhật ký
            String reason = cause instanceof CharacterCodingException ? "dữ liệu chứa ký tự không mã hóa được UTF-8"
                    : "hãy kiểm tra thư mục còn tồn tại, còn dung lượng trống và bạn có quyền ghi";
            java.util.logging.Logger.getLogger(BackupService.class.getName()).log(java.util.logging.Level.WARNING, "Không ghi được tệp sao lưu", cause);
            throw new ValidationException(Map.of("directory", "Không ghi được tệp sao lưu vào thư mục \"" + directory + "\": " + reason + "."));
        } catch (RuntimeException e) {
            deleteQuietly(temp);
            throw e;
        }
    }

    /** Đọc mọi bảng bằng một giao dịch REPEATABLE READ (ảnh chụp nhất quán: thanh toán ghi giữa chừng không làm tệp vi phạm khóa ngoại). */
    private BackupSummary export(Connection c, BackupFormat.FileWriter out, LocalDateTime createdAt) throws SQLException, IOException {
        c.setAutoCommit(false);
        c.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
        try {
            Map<String, Long> counts = new LinkedHashMap<>();
            BigDecimal collected = BigDecimal.ZERO.setScale(2);
            for (String table : TABLES) {
                try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT * FROM " + table + " ORDER BY 1")) {
                    ResultSetMetaData meta = rs.getMetaData();
                    List<BackupFormat.Column> columns = new ArrayList<>();
                    for (int i = 1; i <= meta.getColumnCount(); i++) {
                        String name = meta.getColumnLabel(i).toLowerCase(Locale.ROOT);
                        columns.add(new BackupFormat.Column(name, BackupFormat.typeOf(meta.getColumnType(i), table + "." + name)));
                    }
                    int amountIndex = table.equals("payments") ? BackupFormat.indexOf(columns, "amount") : -1;
                    int statusIndex = table.equals("payments") ? BackupFormat.indexOf(columns, "payment_status") : -1;
                    out.beginTable(table, columns);
                    long rows = 0;
                    while (rs.next()) {
                        Object[] values = new Object[columns.size()];
                        for (int i = 0; i < values.length; i++) {
                            values[i] = BackupFormat.read(rs, i + 1, columns.get(i).type());
                        }
                        out.row(values);
                        collected = collected.add(BackupFormat.activeAmount(values, amountIndex, statusIndex));
                        rows++;
                    }
                    out.endTable();
                    counts.put(table, rows);
                }
            }
            return new BackupSummary(createdAt, counts, collected);
        } finally {
            c.rollback();  // chỉ đọc: kết thúc giao dịch, không có gì để lưu
        }
    }

    /** Tạo thư mục sao lưu nếu chưa có; thư mục do ứng dụng tự tạo thì chỉ chủ sở hữu vào được (Rà soát S3-T41, F-02). Thư mục đã có (người dùng chọn) không bị đổi quyền. */
    private static void prepareDirectory(Path directory) throws IOException {
        boolean existed = Files.isDirectory(directory);
        Files.createDirectories(directory);
        if (!existed) {
            restrictToOwner(directory);
        }
    }

    /**
     * Rà soát S3-T41 (F-05): tệp tạm do {@link Files#createTempFile} tạo TRONG thư mục đích (tên ngẫu nhiên, không bao giờ trùng, hậu tố {@code .tmp} nên không bị nhận
     * nhầm là tệp sao lưu), rồi (F-02) chỉ chủ sở hữu đọc / ghi được: tệp chứa mã băm mật khẩu và số giấy tờ đầy đủ. Quyền đi theo tệp khi đổi tên.
     */
    private static Path createPrivateTempFile(Path directory) throws IOException {
        Path temp = Files.createTempFile(directory, FILE_PREFIX, ".tmp");
        restrictToOwner(temp);
        return temp;
    }

    /**
     * Rà soát S3-T41 (F-02): chỉ chủ sở hữu có quyền. POSIX: {@code rw-------} (tệp) hoặc {@code rwx------} (thư mục). Windows (không có POSIX): đặt lại danh sách quyền
     * (ACL) chỉ còn một mục cho chủ sở hữu, bỏ các mục kế thừa từ thư mục cha. Không đặt được (hệ thống tệp không hỗ trợ, thiếu quyền) thì GHI NHẬT KÝ CẢNH BÁO và
     * vẫn tiếp tục: sao lưu không bị hỏng chỉ vì thiếu bước bảo vệ này.
     */
    private static void restrictToOwner(Path path) {
        try {
            if (path.getFileSystem().supportedFileAttributeViews().contains("posix")) {
                Files.setPosixFilePermissions(path, PosixFilePermissions.fromString(Files.isDirectory(path) ? "rwx------" : "rw-------"));
                return;
            }
            AclFileAttributeView view = Files.getFileAttributeView(path, AclFileAttributeView.class);
            if (view == null) {
                java.util.logging.Logger.getLogger(BackupService.class.getName()).log(java.util.logging.Level.WARNING,
                        "Hệ thống tệp không hỗ trợ đặt quyền cho tệp sao lưu: {0}", path);
                return;
            }
            AclEntry ownerOnly = AclEntry.newBuilder().setType(AclEntryType.ALLOW).setPrincipal(Files.getOwner(path))
                    .setPermissions(EnumSet.allOf(AclEntryPermission.class)).build();
            view.setAcl(List.of(ownerOnly));
        } catch (IOException | RuntimeException e) {
            java.util.logging.Logger.getLogger(BackupService.class.getName()).log(java.util.logging.Level.WARNING,
                    "Không đặt được quyền chỉ chủ sở hữu cho " + path, e);
        }
    }

    /**
     * Đổi tên tệp tạm thành tên sao lưu có dấu thời gian, KHÔNG ghi đè tệp đã có (Rà soát S3-T41, F-05): tên đã bị chiếm thì thử hậu tố {@code _2}, {@code _3}, ...
     * Không dùng {@code ATOMIC_MOVE} vì trên nhiều hệ điều hành nó lặng lẽ thay thế tệp đích; đổi tên trong cùng thư mục vẫn là một thao tác của hệ điều hành.
     */
    private static Path moveIntoPlace(Path temp, Path directory, LocalDateTime now) throws IOException {
        String base = FILE_PREFIX + STAMP.format(now);
        for (int attempt = 1; attempt < 1000; attempt++) {
            Path candidate = directory.resolve(base + (attempt == 1 ? "" : "_" + attempt) + FILE_EXTENSION);
            try {
                Files.move(temp, candidate);
                return candidate;
            } catch (FileAlreadyExistsException taken) {
                // tên đã có (lượt trước hoặc tiến trình khác): thử tên kế tiếp
            }
        }
        throw new IOException("Quá nhiều tệp sao lưu cùng một giây");
    }

    private static void deleteQuietly(Path file) {
        if (file != null) {
            try {
                Files.deleteIfExists(file);
            } catch (IOException ignored) {
                // tệp tạm còn sót không ảnh hưởng: tên có hậu tố .tmp nên không bị nhận nhầm là tệp sao lưu
            }
        }
    }
    // <<< [S3-T22] kết thúc


}
