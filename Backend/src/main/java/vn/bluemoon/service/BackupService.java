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
import java.sql.PreparedStatement;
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
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import vn.bluemoon.db.DataAccessException;
import vn.bluemoon.db.Database;
import vn.bluemoon.model.AccountStatus;
import vn.bluemoon.model.Role;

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

    // >>> [S3-T23] bắt đầu: khôi phục: xem trước, cảnh báo, xác nhận, đọc và kiểm tra tệp trong bộ nhớ, rồi MỘT giao dịch xóa ngược khóa ngoại và chèn lại
    /** Cảnh báo hiển thị trước khi khôi phục (AC-US38-03). Giao diện hiện đúng nội dung này. */
    public static final String RESTORE_WARNING = "CẢNH BÁO: toàn bộ dữ liệu hiện tại của hệ thống sẽ bị thay thế bằng dữ liệu trong tệp sao lưu.\n"
            + "Mọi thay đổi được thực hiện SAU thời điểm sao lưu sẽ bị mất và không hoàn tác được.\n"
            + "Sau khi khôi phục, bạn sẽ phải đăng nhập lại bằng tài khoản có trong bản sao lưu.";

    private static final long MAX_FILE_BYTES = 256L * 1024 * 1024;
    private static final int BATCH_SIZE = 500;

    /**
     * Đọc và kiểm tra toàn bộ tệp sao lưu (dấu hiệu nhận dạng, mã băm, bảng, kiểu giá trị, có tài khoản Quản trị) mà KHÔNG chạm vào CSDL; trả về tóm tắt
     * (thời điểm sao lưu, số bản ghi từng bảng, tổng số tiền đã thu) để người dùng xem trước khi xác nhận. Cần quyền {@link Permission#BACKUP_RESTORE}.
     * Tệp không hợp lệ: {@link ValidationException} (khóa "file").
     */
    public BackupSummary preview(Path file) {
        context.require(Permission.BACKUP_RESTORE);
        return summaryOf(loadForPreview(file));
    }

    /**
     * Rà soát S3-T41 (O-3): mã băm của tệp ở lần xem trước gần nhất (theo đường dẫn tuyệt đối). {@link #restore} đọc tệp lần nữa; nếu tệp ấy vừa được xem trước
     * mà nội dung đã đổi (bị thay giữa lúc người dùng đọc cảnh báo và lúc bấm Khôi phục) thì từ chối, để người dùng không khôi phục thứ mình chưa xem.
     */
    private volatile PreviewMark lastPreview;

    private record PreviewMark(Path file, String hash) {
    }

    /** Đọc, kiểm tra tệp và đối chiếu cấu trúc bảng (không chạm dữ liệu), rồi ghi nhớ mã băm đã xem trước. */
    private BackupFormat.Parsed loadForPreview(Path file) {
        BackupFormat.Parsed parsed = load(file);
        db.read(connection -> {  // chỉ đọc cấu trúc bảng: tệp của phiên bản cấu trúc khác bị báo ngay ở bước xem trước
            for (BackupFormat.TableData table : parsed.tables()) {
                requireSameColumns(connection, table);
            }
            return null;
        });
        lastPreview = new PreviewMark(file.toAbsolutePath().normalize(), parsed.hash());
        return parsed;
    }

    private void requireSameAsPreview(Path file, BackupFormat.Parsed parsed) {
        PreviewMark mark = lastPreview;
        if (mark != null && mark.file().equals(file.toAbsolutePath().normalize()) && !mark.hash().equals(parsed.hash())) {
            throw new ValidationException(Map.of("file", "Tệp sao lưu đã thay đổi kể từ lúc xem trước. Hãy chọn tệp và xem trước lại trước khi khôi phục."));
        }
    }

    /**
     * AC-US38-02, AC-US38-03: thay TOÀN BỘ dữ liệu bằng nội dung tệp sao lưu. {@code confirmed} phải là true (người dùng đã đọc {@link #RESTORE_WARNING} và xác nhận);
     * ngược lại ném {@link ValidationException} và không đổi gì. Tệp được đọc và kiểm tra hết trong bộ nhớ TRƯỚC khi mở giao dịch; trong MỘT giao dịch: xóa
     * từng bảng theo thứ tự NGƯỢC khóa ngoại, chèn lại theo thứ tự khóa ngoại, rồi đối chiếu số bản ghi và tổng số tiền đã thu; bất kỳ lỗi nào thì quay lui
     * toàn bộ, CSDL giữ nguyên. Không dùng TRUNCATE hay thay đổi cấu trúc bảng (sẽ tự ghi nhận giao dịch trên MySQL). Id được chèn tường minh nên bộ đếm tự
     * tăng của bảng tiến lên theo id lớn nhất (MySQL InnoDB và H2 ở chế độ MySQL đều làm vậy): bản ghi thêm mới sau đó không đụng id cũ.
     * Thành công thì KẾT THÚC phiên đăng nhập hiện tại (tài khoản đang đăng nhập có thể không còn hoặc khác trong bản sao lưu): người dùng phải đăng nhập lại.
     */
    public BackupSummary restore(Path file, boolean confirmed) {
        context.require(Permission.BACKUP_RESTORE);
        if (!confirmed) {
            throw new ValidationException(Map.of("confirm", "Cần xác nhận trước khi khôi phục. " + RESTORE_WARNING));
        }
        BackupFormat.Parsed parsed = load(file);
        requireSameAsPreview(file, parsed);
        try {
            db.inTransaction(connection -> {
                apply(connection, parsed);
                return null;
            });
        } catch (DataAccessException e) {
            Throwable root = e;
            while (root.getCause() != null) {
                root = root.getCause();
            }
            // Rà soát R-05: không đưa thông báo SQL / trình điều khiển ra người dùng; chi tiết ghi nhật ký
            java.util.logging.Logger.getLogger(BackupService.class.getName()).log(java.util.logging.Level.WARNING, "Khôi phục không thành công", root);
            throw new ValidationException(Map.of("file", "Khôi phục không thành công; dữ liệu hiện tại được giữ nguyên. "
                    + "Hãy thử lại với một tệp sao lưu khác (tệp có thể do phiên bản khác của phần mềm tạo ra) hoặc liên hệ quản trị viên."));
        }
        lastPreview = null;
        context.end();
        return summaryOf(parsed);
    }

    /**
     * Đọc tệp vào bộ nhớ, kiểm tra định dạng và điều kiện không làm mất quyền truy cập: phải có ít nhất một tài khoản Quản trị ĐANG HOẠT ĐỘNG (không có dòng
     * {@code account_status} = DISABLED, Rà soát S3-T41 F-04), nếu không khôi phục xong sẽ không ai đăng nhập quản trị được.
     */
    private BackupFormat.Parsed load(Path file) {
        if (file == null || !Files.isRegularFile(file)) {
            throw new ValidationException(Map.of("file", "Không tìm thấy tệp sao lưu đã chọn."));
        }
        byte[] bytes;
        try {
            if (Files.size(file) > MAX_FILE_BYTES) {
                throw new ValidationException(Map.of("file", "Tệp sao lưu quá lớn (tối đa 256 MB)."));
            }
            bytes = Files.readAllBytes(file);
        } catch (IOException e) {
            // Rà soát R-06
            java.util.logging.Logger.getLogger(BackupService.class.getName()).log(java.util.logging.Level.WARNING, "Không đọc được tệp sao lưu", e);
            throw new ValidationException(Map.of("file", "Không đọc được tệp sao lưu. Hãy kiểm tra tệp còn tồn tại, không đang được mở ở chương trình khác và bạn có quyền đọc."));
        }
        BackupFormat.Parsed parsed = BackupFormat.parse(bytes, TABLES);
        BackupFormat.TableData accounts = parsed.table("accounts");
        int roleIndex = BackupFormat.indexOf(accounts.columns(), "role");
        int idIndex = BackupFormat.indexOf(accounts.columns(), "id");
        Set<Object> disabled = disabledAccountIds(parsed);
        boolean hasActiveAdmin = roleIndex >= 0 && idIndex >= 0 && accounts.rows().stream()
                .anyMatch(row -> Role.ADMIN.name().equals(row[roleIndex]) && !disabled.contains(row[idIndex]));
        if (!hasActiveAdmin) {
            throw new ValidationException(Map.of("file",
                    "Tệp sao lưu không hợp lệ: không có tài khoản Quản trị hệ thống nào đang hoạt động; khôi phục sẽ khiến không ai đăng nhập quản trị được."));
        }
        return parsed;
    }

    /** Mã các tài khoản có dòng {@code account_status} = DISABLED trong tệp (tài khoản không có dòng nào là đang hoạt động). */
    static Set<Object> disabledAccountIds(BackupFormat.Parsed parsed) {
        BackupFormat.TableData status = parsed.table("account_status");
        int accountIndex = BackupFormat.indexOf(status.columns(), "account_id");
        int statusIndex = BackupFormat.indexOf(status.columns(), "status");
        Set<Object> disabled = new HashSet<>();
        if (accountIndex >= 0 && statusIndex >= 0) {
            for (Object[] row : status.rows()) {
                if (AccountStatus.DISABLED.name().equals(row[statusIndex])) {
                    disabled.add(row[accountIndex]);
                }
            }
        }
        return disabled;
    }

    private static BackupSummary summaryOf(BackupFormat.Parsed parsed) {
        Map<String, Long> counts = new LinkedHashMap<>();
        BigDecimal collected = BigDecimal.ZERO.setScale(2);
        for (BackupFormat.TableData table : parsed.tables()) {
            counts.put(table.name(), (long) table.rows().size());
        }
        BackupFormat.TableData payments = parsed.table("payments");
        int amountIndex = BackupFormat.indexOf(payments.columns(), "amount");
        int statusIndex = BackupFormat.indexOf(payments.columns(), "payment_status");
        for (Object[] row : payments.rows()) {
            collected = collected.add(BackupFormat.activeAmount(row, amountIndex, statusIndex));
        }
        return new BackupSummary(parsed.createdAt(), counts, collected);
    }

    private void apply(Connection c, BackupFormat.Parsed parsed) throws SQLException {
        for (BackupFormat.TableData table : parsed.tables()) {
            requireSameColumns(c, table);
        }
        for (int i = TABLES.size() - 1; i >= 0; i--) {
            try (Statement st = c.createStatement()) {
                st.executeUpdate("DELETE FROM " + TABLES.get(i));
            }
        }
        for (BackupFormat.TableData table : parsed.tables()) {
            insertAll(c, table);
        }
        BackupSummary expected = summaryOf(parsed);
        for (String table : TABLES) {
            long actual = count(c, "SELECT COUNT(*) FROM " + table);
            if (actual != expected.rowCount(table)) {
                throw new ValidationException(Map.of("file", "Đối chiếu sau khi khôi phục không khớp ở mục \"" + BackupSummary.label(table) + "\" (" + actual + " thay vì " + expected.rowCount(table) + ")."));
            }
        }
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COALESCE(SUM(amount), 0) FROM payments WHERE payment_status = 'ACTIVE'")) {
            rs.next();
            if (rs.getBigDecimal(1).compareTo(expected.totalCollected()) != 0) {
                throw new ValidationException(Map.of("file", "Đối chiếu sau khi khôi phục không khớp: tổng số tiền đã thu khác với tệp sao lưu."));
            }
        }
    }

    /** Cột trong tệp phải đúng bằng tập cột hiện có của bảng (tệp của phiên bản cấu trúc khác bị từ chối trước khi xóa bất cứ gì). */
    private static void requireSameColumns(Connection c, BackupFormat.TableData table) throws SQLException {
        Set<String> live = new TreeSet<>();
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT * FROM " + table.name() + " WHERE 1 = 0")) {
            ResultSetMetaData meta = rs.getMetaData();
            for (int i = 1; i <= meta.getColumnCount(); i++) {
                live.add(meta.getColumnLabel(i).toLowerCase(Locale.ROOT));
            }
        }
        Set<String> inFile = new TreeSet<>();
        table.columns().forEach(column -> inFile.add(column.name()));
        if (!live.equals(inFile)) {
            throw new ValidationException(Map.of("file", "Tệp sao lưu không hợp lệ: các cột của mục \"" + BackupSummary.label(table.name())
                    + "\" khác với cơ sở dữ liệu hiện tại (tệp của phiên bản khác?)."));
        }
    }

    private static void insertAll(Connection c, BackupFormat.TableData table) throws SQLException {
        if (table.rows().isEmpty()) {
            return;
        }
        List<BackupFormat.Column> columns = table.columns();
        StringBuilder names = new StringBuilder();
        StringBuilder marks = new StringBuilder();
        for (BackupFormat.Column column : columns) {
            names.append(names.length() == 0 ? "" : ", ").append(column.name());
            marks.append(marks.length() == 0 ? "?" : ", ?");
        }
        String sql = "INSERT INTO " + table.name() + " (" + names + ") VALUES (" + marks + ")";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            int pending = 0;
            for (Object[] row : table.rows()) {
                for (int i = 0; i < row.length; i++) {
                    if (row[i] == null) {
                        ps.setNull(i + 1, columns.get(i).type().sqlType);
                    } else {
                        ps.setObject(i + 1, row[i]);
                    }
                }
                ps.addBatch();
                if (++pending == BATCH_SIZE) {
                    ps.executeBatch();
                    pending = 0;
                }
            }
            if (pending > 0) {
                ps.executeBatch();
            }
        }
    }

    private static long count(Connection c, String sql) throws SQLException {
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getLong(1);
        }
    }
    // <<< [S3-T23] kết thúc

    // >>> [S3-T23] bắt đầu: xem trước kèm danh sách tài khoản trong tệp (Rà soát F-03): người khôi phục thấy ai sẽ đăng nhập được, vì mã băm không chống sửa có chủ đích
    /**
     * Như {@link #preview} nhưng kèm danh sách tài khoản có trong tệp (tên đăng nhập, vai trò, đang hoạt động hay đã vô hiệu hóa; KHÔNG hiện mã băm mật khẩu). Giao diện dùng hàm
     * này để người khôi phục nhìn thấy trước ai sẽ đăng nhập được, vì mã băm của tệp chỉ phát hiện hỏng do vô ý chứ không chống sửa có chủ đích ({@link BackupFormat}).
     * Cần quyền {@link Permission#BACKUP_RESTORE}. Tệp không hợp lệ: {@link ValidationException} (khóa "file").
     */
    public BackupPreview previewDetails(Path file) {
        context.require(Permission.BACKUP_RESTORE);
        BackupFormat.Parsed parsed = loadForPreview(file);
        return new BackupPreview(summaryOf(parsed), accountsOf(parsed));
    }

    private static List<BackupPreview.AccountLine> accountsOf(BackupFormat.Parsed parsed) {
        BackupFormat.TableData accounts = parsed.table("accounts");
        int idIndex = BackupFormat.indexOf(accounts.columns(), "id");
        int nameIndex = BackupFormat.indexOf(accounts.columns(), "username");
        int roleIndex = BackupFormat.indexOf(accounts.columns(), "role");
        Set<Object> disabled = disabledAccountIds(parsed);
        List<BackupPreview.AccountLine> lines = new ArrayList<>();
        for (Object[] row : accounts.rows()) {
            String roleName = String.valueOf(row[roleIndex]);
            boolean admin = Role.ADMIN.name().equals(roleName);
            String roleText = admin ? Role.ADMIN.label() : Role.TREASURER.name().equals(roleName) ? Role.TREASURER.label() : roleName;
            lines.add(new BackupPreview.AccountLine(String.valueOf(row[nameIndex]), roleText, admin, !disabled.contains(row[idIndex])));
        }
        return lines;
    }
    // <<< [S3-T23] kết thúc
}
