package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.bluemoon.service.PaymentTestData.form;
import static vn.bluemoon.service.PaymentTestData.household;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vn.bluemoon.TestApp;
import vn.bluemoon.model.AccountSummary;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.PaymentMethod;
import vn.bluemoon.model.Role;

/**
 * [S3-T25] Test AC-US38-01..04: sao lưu một thao tác ra tệp có dấu thời gian, khôi phục vào cơ sở dữ liệu TRỐNG rồi so sánh số bản ghi từng bảng và tổng số
 * tiền đã thu, xác nhận trước khi khôi phục, chỉ Quản trị được dùng; cộng thêm tệp hỏng, khôi phục lỗi giữa chừng (quay lui), dữ liệu đặc biệt (dấu nháy,
 * xuống dòng, Unicode, NULL, DECIMAL, TIMESTAMP) và bộ đếm tự tăng sau khôi phục (logic ở [S3-T22], [S3-T23]). Chạy trên H2 (chế độ MySQL), mọi tệp nằm trong thư mục tạm.
 */
class BackupRestoreTest {

    // >>> [S3-T25] bắt đầu: bộ dữ liệu có đủ 11 bảng (kể cả dữ liệu đặc biệt), hàm hỗ trợ ký tên lại tệp và so sánh nội dung hai bản sao lưu
    @TempDir
    Path dir;

    /** Chuỗi đặc biệt: dấu nháy kép và đơn, chấm phẩy, câu lệnh SQL, xuống dòng, tab, gạch chéo ngược, chữ \N, tiếng Việt, emoji. */
    private static final String SPECIAL_NAME = "Lê \"Thị\" O'Neil; DROP TABLE households;--\nDòng hai\tcó tab \\N \\\\ Đặng ư ơ 😀  ";
    private static final String SPECIAL_APARTMENT = "Z-9\"'";

    /** Dữ liệu trình diễn + thanh toán đã sửa và đã hủy + tài khoản bị vô hiệu hóa + dòng dữ liệu đặc biệt; Quản trị đang đăng nhập. */
    private static TestApp richSource() throws SQLException {
        TestApp app = PaymentTestData.demoWithManagementReceivables();
        app.loginAdmin();
        long a101 = household(app, "A-101");
        Fee management = PaymentTestData.management(app);
        long edited = app.ctx.payments.record(form(a101, management.id(), "100.000")).payment().id();
        app.ctx.payments.edit(edited, new PaymentEditForm("120.000", "03/11/2026", PaymentMethod.BANK_TRANSFER, "Nhập nhầm số tiền"));
        long cancelled = app.ctx.payments.record(form(a101, management.id(), "50.000")).payment().id();
        app.ctx.payments.cancel(cancelled, "Nhập nhầm hộ");
        AccountSummary extra = app.ctx.accounts.create("nhan.vien", "Nhân viên", Role.TREASURER, "MatKhau#Nhanvien1");
        app.ctx.accounts.deactivate(extra.id());
        app.db.read(c -> {
            long householdId;
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO households (apartment_number, owner_name, area_m2, contact) VALUES (?, ?, ?, ?)")) {
                ps.setString(1, SPECIAL_APARTMENT);
                ps.setString(2, SPECIAL_NAME);
                ps.setBigDecimal(3, new BigDecimal("12.30"));
                ps.setString(4, "0900;000\r\n111");
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement("SELECT id FROM households WHERE apartment_number = ?")) {
                ps.setString(1, SPECIAL_APARTMENT);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    householdId = rs.getLong(1);
                }
            }
            // id_number: chữ \N (không phải NULL), NULL và chuỗi rỗng
            String[] idNumbers = {"\\N", null, ""};
            for (int i = 0; i < idNumbers.length; i++) {
                try (PreparedStatement ps = c.prepareStatement("INSERT INTO residents (household_id, full_name, date_of_birth, gender, "
                        + "relation_to_owner, id_number) VALUES (?, ?, '1990-01-02', 'FEMALE', ?, ?)")) {
                    ps.setLong(1, householdId);
                    ps.setString(2, i == 0 ? SPECIAL_NAME : "Người đặc biệt " + i);
                    ps.setString(3, "Chủ \"hộ\"");
                    ps.setString(4, idNumbers[i]);
                    ps.executeUpdate();
                }
            }
            return null;
        });
        for (String table : BackupService.TABLES) {
            assertTrue(app.countRows(table) > 0, "Bảng " + table + " phải có dữ liệu để test sao lưu đủ mọi bảng");
        }
        return app;
    }

    /** Xóa sạch mọi bảng (theo thứ tự ngược khóa ngoại) để có một CSDL thật sự TRỐNG; phiên đăng nhập trong bộ nhớ vẫn còn. */
    private static void wipe(TestApp app) {
        app.db.read(c -> {
            List<String> reversed = new ArrayList<>(BackupService.TABLES);
            java.util.Collections.reverse(reversed);
            for (String table : reversed) {
                try (var st = c.createStatement()) {
                    st.executeUpdate("DELETE FROM " + table);
                }
            }
            return null;
        });
        for (String table : BackupService.TABLES) {
            assertEquals(0, app.countRows(table));
        }
    }

    private static String read(Path file) throws IOException {
        return Files.readString(file, StandardCharsets.UTF_8);
    }

    /** Nội dung tệp bỏ dòng thời điểm (dòng 2) và dòng mã băm cuối: hai bản sao lưu của cùng dữ liệu phải giống hệt nhau ở phần còn lại. */
    private static List<String> body(Path file) throws IOException {
        List<String> lines = new ArrayList<>(Arrays.asList(read(file).split("\n", -1)));
        lines.remove(lines.size() - 1);  // phần tử rỗng sau dòng cuối
        lines.remove(lines.size() - 1);  // dòng mã băm
        lines.remove(1);                 // dòng created
        return lines;
    }

    /** Sao lưu hệ thống bằng đường tác vụ hệ thống (không cần đăng nhập) để so sánh nội dung CSDL hiện tại, không phụ thuộc phiên. */
    private List<String> fingerprint(TestApp app) throws IOException {
        Path folder = Files.createTempDirectory(dir, "fp");
        return body(app.ctx.backups.writeBackup(folder).file());
    }

    private static String bodyOf(String text) {
        return text.substring(0, text.lastIndexOf(BackupFormat.END_PREFIX));
    }

    /** Thêm dòng mã băm đúng cho nội dung (để tệp sửa tay vẫn qua được bước kiểm tra mã băm và chỉ hỏng ở lỗi cần thử). */
    private static byte[] sign(String body) throws Exception {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        byte[] footer = (BackupFormat.END_PREFIX + hash + "\n").getBytes(StandardCharsets.US_ASCII);
        byte[] all = Arrays.copyOf(bytes, bytes.length + footer.length);
        System.arraycopy(footer, 0, all, bytes.length, footer.length);
        return all;
    }

    /** Đổi giá trị thô của một cột trong dòng thứ {@code rowNo} (từ 0) của một bảng. */
    private static String withField(String body, String table, String column, int rowNo, String raw) {
        String[] lines = body.split("\n", -1);
        int at = Arrays.asList(lines).indexOf("table\t" + table);
        String[] columns = lines[at + 1].split("\t");
        int index = -1;
        for (int i = 1; i < columns.length; i++) {
            if (columns[i].startsWith(column + ":")) {
                index = i;
            }
        }
        String[] fields = lines[at + 2 + rowNo].split("\t", -1);
        fields[index] = raw;
        lines[at + 2 + rowNo] = String.join("\t", fields);
        return String.join("\n", lines);
    }

    private Path write(String name, byte[] bytes) throws IOException {
        Path file = dir.resolve(name);
        Files.write(file, bytes);
        return file;
    }

    private static Set<String> realTables(TestApp app) {
        return app.db.read(c -> {
            Set<String> names = new TreeSet<>();
            try (ResultSet rs = c.getMetaData().getTables(null, "PUBLIC", "%", new String[] {"TABLE"})) {
                while (rs.next()) {
                    names.add(rs.getString("TABLE_NAME").toLowerCase());
                }
            }
            return names;
        });
    }
    // <<< [S3-T25] kết thúc

    // >>> [S3-T25] bắt đầu: AC-US38-01: một thao tác tạo một tệp có dấu thời gian chứa mọi bảng
    @Test
    @DisplayName("Danh sách bảng sao lưu đúng bằng các bảng thật của cơ sở dữ liệu, bảng cha đứng trước bảng con")
    void backup_table_list_equals_real_tables() throws Exception {
        TestApp app = TestApp.create();
        assertEquals(realTables(app), new TreeSet<>(BackupService.TABLES), "Thêm bảng mới phải thêm vào BackupService.TABLES");
        assertEquals(11, BackupService.TABLES.size());
        List<String> order = BackupService.TABLES;
        // khóa ngoại: con đứng sau cha
        assertTrue(order.indexOf("accounts") < order.indexOf("account_status"));
        assertTrue(order.indexOf("households") < order.indexOf("residents"));
        assertTrue(order.indexOf("residents") < order.indexOf("movements"));
        assertTrue(order.indexOf("residents") < order.indexOf("temporary_periods"));
        assertTrue(order.indexOf("fees") < order.indexOf("fee_price_versions"));
        assertTrue(order.indexOf("fees") < order.indexOf("receivables"));
        assertTrue(order.indexOf("households") < order.indexOf("receivables"));
        assertTrue(order.indexOf("receivables") < order.indexOf("payments"));
        assertTrue(order.indexOf("payments") < order.indexOf("payment_revisions"));
    }

    @Test
    @DisplayName("AC-US38-01: một thao tác tạo MỘT tệp có dấu thời gian, đủ 11 bảng, số bản ghi đúng, không để lại tệp tạm")
    void ac_us38_01_one_action_creates_one_timestamped_file() throws Exception {
        TestApp app = richSource();
        Path folder = dir.resolve("sao-luu-moi");  // thư mục chưa có: được tạo
        BackupResult result = app.ctx.backups.backup(folder);

        assertEquals("bluemoon_backup_20261103_100000.bmbak", result.fileName());  // đồng hồ giả: 03/11/2026 10:00:00 giờ Việt Nam
        assertEquals(result.file(), folder.resolve(result.fileName()));
        try (Stream<Path> files = Files.list(folder)) {
            assertEquals(List.of(result.fileName()), files.map(f -> f.getFileName().toString()).toList(), "Chỉ một tệp, không tệp tạm");
        }
        assertEquals(new TreeSet<>(BackupService.TABLES), new TreeSet<>(result.summary().rowCounts().keySet()));
        for (String table : BackupService.TABLES) {
            assertEquals(app.countRows(table), result.summary().rowCount(table), table);
        }
        assertEquals(app.countRows("payments") > 0, result.summary().totalCollected().signum() > 0);
        assertEquals(0, app.ctx.feeStatistics.total().totalCollected().compareTo(result.summary().totalCollected()),
                "Tổng đã thu trong tệp = thống kê thu phí (không tính thanh toán đã hủy, tính số tiền đã sửa)");
        String text = read(result.file());
        assertTrue(text.startsWith("BLUEMOON-BACKUP\t1\ncreated\t2026-11-03T10:00\n") || text.startsWith("BLUEMOON-BACKUP\t1\ncreated\t2026-11-03T10:00:00\n"));
        assertTrue(text.contains("\nend\tsha256="));
        // thông tin cho người dùng: có nhãn tiếng Việt, tiền theo Money.format
        assertTrue(result.summary().describe().contains("Hộ gia đình: " + app.countRows("households")));
        assertTrue(result.summary().describe().contains(Money.format(result.summary().totalCollected())));
    }

    @Test
    @DisplayName("AC-US38-01: sao lưu liên tiếp trong cùng một giây không ghi đè nhau; sang giây khác tên theo thời điểm mới")
    void ac_us38_01_two_backups_never_overwrite() throws Exception {
        TestApp app = richSource();
        BackupResult first = app.ctx.backups.backup(dir);
        BackupResult second = app.ctx.backups.backup(dir);
        assertEquals("bluemoon_backup_20261103_100000.bmbak", first.fileName());
        assertEquals("bluemoon_backup_20261103_100000_2.bmbak", second.fileName());
        assertTrue(Files.exists(first.file()) && Files.exists(second.file()), "Tệp thứ nhất không bị ghi đè hay xóa");
        assertEquals(body(first.file()), body(second.file()));
        app.clock.advance(java.time.Duration.ofMinutes(5));
        assertEquals("bluemoon_backup_20261103_100500.bmbak", app.ctx.backups.backup(dir).fileName());
        assertEquals("bluemoon_backup_20261231_235958.bmbak", BackupService.fileName(java.time.LocalDateTime.of(2026, 12, 31, 23, 59, 58)));
    }

    @Test
    @DisplayName("AC-US38-01: thư mục không ghi được thì báo lỗi tiếng Việt, không để lại tệp tạm hay tệp dở dang")
    void ac_us38_01_unwritable_directory_is_reported() throws Exception {
        TestApp app = richSource();
        Path blocker = write("khong-phai-thu-muc", new byte[] {1});  // một TỆP chặn đường tạo thư mục
        ValidationException e = assertThrows(ValidationException.class, () -> app.ctx.backups.backup(blocker.resolve("con")));
        assertTrue(e.fieldErrors().get("directory").contains("Không ghi được tệp sao lưu"));
        assertThrows(ValidationException.class, () -> app.ctx.backups.backup(null));
    }
    // <<< [S3-T25] kết thúc

    // >>> [S3-T25] bắt đầu: AC-US38-02: khôi phục vào cơ sở dữ liệu trống, số bản ghi từng bảng và tổng số tiền đã thu bằng thời điểm sao lưu
    @Test
    @DisplayName("AC-US38-02: khôi phục vào CSDL TRỐNG: số bản ghi từng bảng, nội dung từng dòng và tổng số tiền đã thu bằng lúc sao lưu")
    void ac_us38_02_restore_into_empty_database_matches_everything() throws Exception {
        TestApp source = richSource();
        BackupResult backup = source.ctx.backups.backup(dir.resolve("a"));
        BigDecimal collected = source.ctx.feeStatistics.total().totalCollected();
        long collectedInDb = sumActivePayments(source);
        assertEquals(0, collected.compareTo(BigDecimal.valueOf(collectedInDb)), "Tổng đã thu của nguồn: " + collected);

        TestApp target = TestApp.create();  // CSDL mới
        target.loginAdmin();
        wipe(target);                       // và trống hoàn toàn
        BackupSummary restored = target.ctx.backups.restore(backup.file(), true);

        for (String table : BackupService.TABLES) {
            assertEquals(source.countRows(table), target.countRows(table), "Số bản ghi bảng " + table);
            assertEquals(source.countRows(table), restored.rowCount(table), "Tóm tắt khôi phục bảng " + table);
        }
        assertEquals(0, collected.compareTo(restored.totalCollected()));
        assertEquals(0, collected.compareTo(BigDecimal.valueOf(sumActivePayments(target))));
        assertEquals(body(backup.file()), fingerprint(target), "Mọi dòng của mọi bảng phải giống hệt (kể cả dữ liệu đặc biệt)");

        // sau khôi phục phải đăng nhập lại; tài khoản và mật khẩu lấy từ bản sao lưu
        assertTrue(target.ctx.session.current().isEmpty(), "Phiên đăng nhập phải kết thúc sau khôi phục");
        assertThrows(AuthenticationRequiredException.class, () -> target.ctx.backups.backup(dir.resolve("b")));
        target.loginAdmin();
        assertEquals(0, collected.compareTo(target.ctx.feeStatistics.total().totalCollected()), "Thống kê thu phí của CSDL được khôi phục");
        assertEquals(source.ctx.accounts.listDetailed().stream().map(a -> a.username() + a.status()).toList(),
                target.ctx.accounts.listDetailed().stream().map(a -> a.username() + a.status()).toList());
    }

    private static long sumActivePayments(TestApp app) {
        return app.db.read(c -> {
            try (var st = c.createStatement(); var rs = st.executeQuery("SELECT SUM(amount) FROM payments WHERE payment_status = 'ACTIVE'")) {
                rs.next();
                return rs.getBigDecimal(1).longValue();
            }
        });
    }

    @Test
    @DisplayName("AC-US38-02: dữ liệu đặc biệt (dấu nháy, chấm phẩy, xuống dòng, tab, gạch chéo ngược, chữ \\N, Unicode, emoji, NULL, chuỗi rỗng, DECIMAL) còn nguyên")
    void ac_us38_02_special_values_survive_round_trip() throws Exception {
        TestApp source = richSource();
        BackupResult backup = source.ctx.backups.backup(dir);
        TestApp target = TestApp.create();
        target.loginAdmin();
        target.ctx.backups.restore(backup.file(), true);

        target.db.read(c -> {
            try (PreparedStatement ps = c.prepareStatement("SELECT owner_name, area_m2, contact FROM households WHERE apartment_number = ?")) {
                ps.setString(1, SPECIAL_APARTMENT);
                try (ResultSet rs = ps.executeQuery()) {
                    assertTrue(rs.next());
                    assertEquals(SPECIAL_NAME, rs.getString(1));
                    assertEquals("12.30", rs.getBigDecimal(2).toPlainString(), "DECIMAL giữ nguyên số chữ số lẻ");
                    assertEquals("0900;000\r\n111", rs.getString(3));
                }
            }
            assertEquals(1L, countResidents(c, "id_number = ?", "\\N"), "Chữ \\N không bị hiểu thành NULL");
            assertEquals(1L, countResidents(c, "id_number = ?", ""), "Chuỗi rỗng không bị hiểu thành NULL");
            assertEquals(one(source.db, "SELECT COUNT(*) FROM residents WHERE id_number IS NULL"),
                    one(c.createStatement(), "SELECT COUNT(*) FROM residents WHERE id_number IS NULL"), "NULL vẫn là NULL");
            assertEquals(1L, countResidents(c, "full_name = ?", SPECIAL_NAME));
            return null;
        });
        assertEquals(body(backup.file()), fingerprint(target));
    }

    private static long countResidents(java.sql.Connection c, String condition, String value) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM residents WHERE " + condition)) {
            ps.setString(1, value);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    private static long one(java.sql.Statement st, String sql) throws SQLException {
        try (ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getLong(1);
        }
    }

    private static long one(vn.bluemoon.db.Database db, String sql) {
        return db.read(c -> {
            try (var st = c.createStatement()) {
                return one(st, sql);
            }
        });
    }

    @Test
    @DisplayName("AC-US38-02: khôi phục THAY THẾ dữ liệu cũ: bản ghi chỉ có ở CSDL đích bị xóa, dữ liệu của tệp thay vào")
    void ac_us38_02_restore_replaces_existing_data() throws Exception {
        TestApp source = richSource();
        BackupResult backup = source.ctx.backups.backup(dir);
        TestApp target = TestApp.create();
        target.loginAdmin();
        target.household("CU-1");
        target.household("CU-2");
        assertEquals(2, target.countRows("households"));

        target.ctx.backups.restore(backup.file(), true);
        assertEquals(source.countRows("households"), target.countRows("households"));
        assertEquals(0L, one(target.db, "SELECT COUNT(*) FROM households WHERE apartment_number IN ('CU-1', 'CU-2')"));
        assertEquals(body(backup.file()), fingerprint(target));
    }

    @Test
    @DisplayName("Sau khôi phục thêm bản ghi mới được: bộ đếm tự tăng không đụng id cũ (H2 chế độ MySQL; MySQL InnoDB tự tăng theo id tường minh)")
    void restored_database_accepts_new_rows_with_fresh_ids() throws Exception {
        TestApp source = richSource();
        BackupResult backup = source.ctx.backups.backup(dir);
        Map<String, Long> maxId = new LinkedHashMap<>();
        for (String table : List.of("accounts", "households", "residents", "payments", "payment_revisions", "fees")) {
            maxId.put(table, one(source.db, "SELECT MAX(id) FROM " + table));
        }
        TestApp target = TestApp.create();  // bộ đếm của CSDL đích còn rất thấp
        target.loginAdmin();
        wipe(target);
        target.ctx.backups.restore(backup.file(), true);
        target.loginAdmin();

        long newHousehold = target.household("MOI-1").id();
        assertTrue(newHousehold > maxId.get("households"), "id hộ mới " + newHousehold + " phải lớn hơn id cũ lớn nhất " + maxId.get("households"));
        assertTrue(target.resident(newHousehold, "Người mới").id() > maxId.get("residents"));
        assertTrue(target.ctx.accounts.create("moi.tao", "Tài khoản mới", Role.TREASURER, "MatKhau#Moitao12").id() > maxId.get("accounts"));
        long a101 = household(target, "A-101");
        Fee management = PaymentTestData.management(target);
        long newPayment = target.ctx.payments.record(form(a101, management.id(), "10.000")).payment().id();
        assertTrue(newPayment > maxId.get("payments"));
        target.ctx.payments.cancel(newPayment, "Thử bộ đếm");
        assertTrue(target.ctx.payments.revisionsOf(newPayment).get(0).id() > maxId.get("payment_revisions"));
        assertEquals(source.countRows("payments") + 1, target.countRows("payments"));
    }
    // <<< [S3-T25] kết thúc

    // >>> [S3-T25] bắt đầu: AC-US38-03: xác nhận rõ ràng và cảnh báo dữ liệu hiện tại sẽ bị thay thế
    @Test
    @DisplayName("AC-US38-03: khôi phục không xác nhận bị từ chối kèm cảnh báo, CSDL và phiên giữ nguyên; xem trước không đổi gì")
    void ac_us38_03_restore_needs_explicit_confirmation_and_warns() throws Exception {
        TestApp app = richSource();
        BackupResult backup = app.ctx.backups.backup(dir);
        app.household("DANG-DUNG");  // thay đổi SAU sao lưu: sẽ mất nếu khôi phục
        List<String> before = fingerprint(app);

        ValidationException e = assertThrows(ValidationException.class, () -> app.ctx.backups.restore(backup.file(), false));
        assertTrue(e.fieldErrors().get("confirm").contains("thay thế"));
        assertTrue(BackupService.RESTORE_WARNING.contains("thay thế"));
        assertTrue(BackupService.RESTORE_WARNING.contains("đăng nhập lại"));
        assertEquals(before, fingerprint(app), "Không xác nhận thì không đổi gì");
        assertTrue(app.ctx.session.current().isPresent());

        BackupSummary preview = app.ctx.backups.preview(backup.file());
        assertEquals(backup.summary(), preview, "Xem trước cho đúng số liệu của tệp");
        assertEquals(before, fingerprint(app), "Xem trước không đổi dữ liệu");
        assertTrue(app.ctx.session.current().isPresent(), "Xem trước không kết thúc phiên");

        app.ctx.backups.restore(backup.file(), true);  // xác nhận rồi mới khôi phục: bản ghi thêm sau sao lưu bị thay thế
        assertEquals(0L, one(app.db, "SELECT COUNT(*) FROM households WHERE apartment_number = 'DANG-DUNG'"));
    }
    // <<< [S3-T25] kết thúc

    // >>> [S3-T25] bắt đầu: AC-US38-04: chỉ Quản trị dùng được sao lưu và khôi phục
    @Test
    @DisplayName("AC-US38-04: Thủ quỹ bị chặn ở tầng service (sao lưu, xem trước, khôi phục); chưa đăng nhập cũng bị chặn; ma trận chỉ cấp cho Quản trị")
    void ac_us38_04_only_admin_can_back_up_and_restore() throws Exception {
        TestApp app = richSource();
        BackupResult backup = app.ctx.backups.backup(dir.resolve("co-san"));
        List<String> before = fingerprint(app);
        long files = Files.list(dir).count();

        assertTrue(PermissionMatrix.allows(Role.ADMIN, Permission.BACKUP_RESTORE));
        assertFalse(PermissionMatrix.allows(Role.TREASURER, Permission.BACKUP_RESTORE));
        assertFalse(PermissionMatrix.permissionsOf(Role.TREASURER).contains(Permission.BACKUP_RESTORE));
        assertTrue(app.ctx.session.requireLogin().can(Permission.BACKUP_RESTORE));

        app.ctx.auth.logout();
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.backups.backup(dir.resolve("x")));
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.backups.preview(backup.file()));
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.backups.restore(backup.file(), true));

        app.ctx.auth.login(PaymentTestData.TREASURER, PaymentTestData.TREASURER_PASSWORD);
        assertFalse(app.ctx.session.requireLogin().can(Permission.BACKUP_RESTORE), "Menu sao lưu / khôi phục không hiện với Thủ quỹ");
        assertThrows(AccessDeniedException.class, () -> app.ctx.backups.backup(dir.resolve("x")));
        assertThrows(AccessDeniedException.class, () -> app.ctx.backups.preview(backup.file()));
        assertThrows(AccessDeniedException.class, () -> app.ctx.backups.restore(backup.file(), true));
        assertThrows(AccessDeniedException.class, () -> app.ctx.backups.restore(backup.file(), false));
        assertEquals(files, Files.list(dir).count(), "Thủ quỹ không tạo được tệp nào");
        assertFalse(Files.exists(dir.resolve("x")));
        assertEquals(before, fingerprint(app), "Thủ quỹ không đổi được dữ liệu");
        assertTrue(app.ctx.session.current().isPresent(), "Bị chặn thì phiên không bị kết thúc");
    }
    // <<< [S3-T25] kết thúc

    // >>> [S3-T25] bắt đầu: tệp hỏng hoặc sai định dạng bị từ chối, cơ sở dữ liệu giữ nguyên; khôi phục lỗi giữa chừng được quay lui
    @Test
    @DisplayName("Tệp hỏng / sai định dạng / thiếu bảng / sai kiểu bị từ chối và CSDL giữ nguyên (mọi biến thể)")
    void corrupted_or_malformed_files_are_rejected_and_database_unchanged() throws Exception {
        TestApp app = richSource();
        BackupResult backup = app.ctx.backups.backup(dir.resolve("tot"));
        String text = read(backup.file());
        String body = bodyOf(text);
        byte[] good = Files.readAllBytes(backup.file());
        List<String> before = fingerprint(app);

        byte[] garbage = new byte[2000];
        new Random(7).nextBytes(garbage);
        byte[] flipped = good.clone();
        flipped[good.length / 2] ^= 0x01;
        String withoutRevisions = body.substring(0, body.indexOf("table\tpayment_revisions\n"));
        int households = (int) backup.summary().rowCount("households");

        Map<String, byte[]> bad = new LinkedHashMap<>();
        bad.put("rác ngẫu nhiên", garbage);
        bad.put("tệp rỗng", new byte[0]);
        bad.put("cắt một nửa", Arrays.copyOf(good, good.length / 2));
        bad.put("mất dòng mã băm cuối", body.getBytes(StandardCharsets.UTF_8));
        bad.put("đổi một byte giữa tệp", flipped);
        bad.put("sai dấu hiệu nhận dạng", text.replaceFirst("BLUEMOON-BACKUP", "OTHER-BACKUP").getBytes(StandardCharsets.UTF_8));
        bad.put("phiên bản định dạng khác", sign(body.replaceFirst("BLUEMOON-BACKUP\t1", "BLUEMOON-BACKUP\t2")));
        bad.put("thiếu bảng cuối", sign(withoutRevisions));
        bad.put("giá trị số sai", sign(withField(body, "payments", "amount", 0, "không-phải-số")));
        bad.put("ngày sai", sign(withField(body, "households", "created_at", 0, "31/12/2026")));
        bad.put("chuỗi thoát sai", sign(withField(body, "households", "owner_name", 0, "abc\\q")));
        bad.put("số bản ghi khai báo sai", sign(body.replace("endtable\thouseholds\t" + households, "endtable\thouseholds\t" + (households + 1))));
        bad.put("cột lạ không có trong CSDL", sign(body.replace("\tcontact:STR", "\tcontact_x:STR")));
        bad.put("không có tài khoản Quản trị", sign(body.replace("\tADMIN\t", "\tTREASURER\t")));
        bad.put("thừa một giá trị trong một dòng", sign(withField(body, "fees", "fee_name", 0, "x\ty")));

        for (Map.Entry<String, byte[]> entry : bad.entrySet()) {
            Path file = write("hong-" + Math.abs(entry.getKey().hashCode()) + ".bmbak", entry.getValue());
            assertThrows(ValidationException.class, () -> app.ctx.backups.preview(file), "preview: " + entry.getKey());
            assertThrows(ValidationException.class, () -> app.ctx.backups.restore(file, true), "restore: " + entry.getKey());
            assertEquals(before, fingerprint(app), "CSDL phải giữ nguyên sau khi từ chối tệp: " + entry.getKey());
            assertTrue(app.ctx.session.current().isPresent(), "Từ chối thì phiên không bị kết thúc: " + entry.getKey());
        }
        // tệp nguyên vẹn ký lại bằng chính hàm ký ở trên vẫn đọc được (hàm ký không làm hỏng chính định dạng)
        assertResignedFileStillParses(app, sign(body));
        assertThrows(ValidationException.class, () -> app.ctx.backups.preview(dir.resolve("khong-ton-tai.bmbak")));
        assertThrows(ValidationException.class, () -> app.ctx.backups.preview(dir));
    }

    private void assertResignedFileStillParses(TestApp app, byte[] bytes) throws IOException {
        Path file = write("ky-lai.bmbak", bytes);
        BackupSummary summary = app.ctx.backups.preview(file);
        assertTrue(summary.totalRows() > 0);
    }

    @Test
    @DisplayName("Tệp qua kiểm tra định dạng nhưng lỗi khi chèn (khóa ngoại / trùng khóa): giao dịch quay lui, dữ liệu đã bị DELETE được trả lại nguyên vẹn")
    void failure_in_the_middle_of_restore_rolls_everything_back() throws Exception {
        TestApp app = richSource();
        BackupResult backup = app.ctx.backups.backup(dir.resolve("tot"));
        String body = bodyOf(read(backup.file()));
        app.household("SAU-SAO-LUU");  // phải còn nguyên sau khi khôi phục thất bại
        List<String> before = fingerprint(app);
        long households = app.countRows("households");

        // (1) một thanh toán trỏ tới hộ không tồn tại: vi phạm khóa ngoại ở bảng thứ 10, SAU khi mọi bảng đã bị xóa và 9 bảng đã được chèn
        Path foreignKey = write("fk.bmbak", sign(withField(body, "payments", "household_id", 0, "999999")));
        ValidationException fk = assertThrows(ValidationException.class, () -> app.ctx.backups.restore(foreignKey, true));
        assertTrue(fk.fieldErrors().get("file").contains("dữ liệu hiện tại được giữ nguyên"), fk.getMessage());
        assertEquals(before, fingerprint(app));
        assertEquals(households, app.countRows("households"));
        assertEquals(1L, one(app.db, "SELECT COUNT(*) FROM households WHERE apartment_number = 'SAU-SAO-LUU'"));
        assertTrue(app.ctx.session.current().isPresent(), "Khôi phục lỗi thì không kết thúc phiên");

        // (2) hai tài khoản trùng tên đăng nhập: vi phạm ràng buộc duy nhất ở bảng đầu tiên
        Path duplicate = write("trung.bmbak", sign(withField(body, "accounts", "username", 1, "admin")));
        assertThrows(ValidationException.class, () -> app.ctx.backups.restore(duplicate, true));
        assertEquals(before, fingerprint(app));

        // (3) vi phạm ràng buộc CHECK (số tiền thanh toán không dương)
        Path check = write("check.bmbak", sign(withField(body, "payments", "amount", 0, "-5.00")));
        assertThrows(ValidationException.class, () -> app.ctx.backups.restore(check, true));
        assertEquals(before, fingerprint(app));

        // tệp nguyên vẹn khôi phục được sau các lần thất bại: không có khóa hay trạng thái dở dang nào còn sót
        app.ctx.backups.restore(backup.file(), true);
        assertEquals(0L, one(app.db, "SELECT COUNT(*) FROM households WHERE apartment_number = 'SAU-SAO-LUU'"));
        assertEquals(body(backup.file()), fingerprint(app));
    }

    @Test
    @DisplayName("Thoát / bỏ thoát chuỗi: mọi chuỗi đặc biệt đi qua định dạng nguyên vẹn, NULL khác chữ \\N")
    void escaping_round_trips_every_special_string() {
        List<String> samples = List.of("", " ", "\\N", "\\\\N", "\\", "\\\\", "a\tb", "x\ny", "x\r\ny", "'; DROP TABLE x;--", "\"quoted\"",
                "Tiếng Việt: Đặng Thị Ánh Ngọc ưởng ơ", "😀 emoji 🏠", "    \u0085", "t\\t không phải tab", "dòng\\n");
        for (String sample : samples) {
            String escaped = BackupFormat.escape(sample);
            assertFalse(escaped.contains("\n") || escaped.contains("\r") || escaped.contains("\t"), "Chuỗi đã thoát không được chứa xuống dòng hay tab thật: " + sample);
            assertEquals(sample, BackupFormat.decode(BackupFormat.Type.STR, BackupFormat.encode(BackupFormat.Type.STR, sample)), "Vòng đi vòng lại: " + sample);
        }
        assertEquals("\\N", BackupFormat.encode(BackupFormat.Type.STR, null));
        assertNotEquals(BackupFormat.encode(BackupFormat.Type.STR, null), BackupFormat.encode(BackupFormat.Type.STR, "\\N"));
        assertEquals("\\\\N", BackupFormat.encode(BackupFormat.Type.STR, "\\N"));
        assertEquals(null, BackupFormat.decode(BackupFormat.Type.STR, "\\N"));
        assertEquals("\\N", BackupFormat.decode(BackupFormat.Type.STR, "\\\\N"));
        assertEquals("12.30", BackupFormat.encode(BackupFormat.Type.DEC, new BigDecimal("12.30")));
        assertEquals(new BigDecimal("0.50"), BackupFormat.decode(BackupFormat.Type.DEC, "0.50"));
        assertThrows(IllegalArgumentException.class, () -> BackupFormat.unescape("kết thúc bằng gạch\\"));
    }
    // <<< [S3-T25] kết thúc
}
