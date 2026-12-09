package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.AclEntry;
import java.nio.file.attribute.AclFileAttributeView;
import java.nio.file.attribute.PosixFilePermissions;
import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vn.bluemoon.TestApp;
import vn.bluemoon.model.AccountSummary;
import vn.bluemoon.model.Role;

/**
 * [S3-T41] Test cho các sửa của Opus 5.5 ở nhóm sao lưu / khôi phục (logic ở [S3-T22], [S3-T23], sửa tại chỗ kèm chú thích "Rà soát S3-T41"): F-02 quyền tệp và thư mục chỉ chủ sở hữu,
 * F-03 xem trước liệt kê tài khoản, F-04 phải còn Quản trị đang hoạt động, F-05 hai lượt sao lưu đồng thời, O-3 khôi phục đúng tệp đã xem trước. Chạy trên H2, tệp nằm trong thư mục tạm.
 */
class BackupHardeningTest {

    // >>> [S3-T41] bắt đầu: test F-02 (quyền tệp), F-03 (xem trước kèm tài khoản), F-04 (Quản trị đang hoạt động), F-05 (đồng thời), O-3 (tệp đã xem trước)
    @TempDir
    Path dir;

    private static TestApp admin() {
        TestApp app = TestApp.create();
        app.loginAdmin();
        return app;
    }

    private static long adminId(TestApp app) {
        return app.ctx.accounts.list().stream().filter(a -> a.username().equals("admin")).findFirst().orElseThrow().id();
    }

    /** Ghi trực tiếp dòng trạng thái của tài khoản (như dữ liệu tạo ra từ phiên bản khác hoặc sửa tay), vì dịch vụ không cho vô hiệu hóa Quản trị cuối cùng. */
    private static void setStatus(TestApp app, long accountId, String status) {
        app.db.read(c -> {
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO account_status (account_id, status, changed_by) VALUES (?, ?, 'kiem.thu')")) {
                ps.setLong(1, accountId);
                ps.setString(2, status);
                ps.executeUpdate();
            }
            return null;
        });
    }

    private static List<Long> rowCounts(TestApp app) {
        List<Long> counts = new ArrayList<>();
        for (String table : BackupService.TABLES) {
            counts.add(app.countRows(table));
        }
        return counts;
    }

    // ---------- F-02: quyền tệp và thư mục ----------

    @Test
    @DisplayName("F-02: tệp sao lưu và thư mục do ứng dụng tạo chỉ chủ sở hữu vào được (POSIX rw------- hoặc ACL Windows chỉ còn chủ sở hữu); thư mục đã có không bị đổi quyền")
    void backup_file_and_new_directory_are_owner_only() throws Exception {
        TestApp app = admin();
        Path existing = Files.createDirectory(dir.resolve("co-san"));
        List<AclEntry> existingBefore = aclOf(existing);
        BackupResult inExisting = app.ctx.backups.backup(existing);
        assertEquals(existingBefore, aclOf(existing), "Thư mục người dùng chọn (đã có) không bị đổi quyền");
        assertOwnerOnly(inExisting.file());

        Path created = dir.resolve("moi-tao");
        BackupResult inCreated = app.ctx.backups.backup(created);
        assertOwnerOnly(inCreated.file());
        assertOwnerOnly(created);
        // vẫn đọc và khôi phục được bằng chính chủ sở hữu
        assertTrue(app.ctx.backups.preview(inCreated.file()).totalRows() > 0);
        try (Stream<Path> files = Files.list(created)) {
            assertEquals(List.of(inCreated.fileName()), files.map(p -> p.getFileName().toString()).toList(), "Không còn tệp tạm");
        }
    }

    private static List<AclEntry> aclOf(Path path) throws IOException {
        AclFileAttributeView view = Files.getFileAttributeView(path, AclFileAttributeView.class);
        return view == null ? List.of() : view.getAcl();
    }

    private static void assertOwnerOnly(Path path) throws IOException {
        if (path.getFileSystem().supportedFileAttributeViews().contains("posix")) {
            String expected = Files.isDirectory(path) ? "rwx------" : "rw-------";
            assertEquals(PosixFilePermissions.fromString(expected), Files.getPosixFilePermissions(path), path.toString());
            return;
        }
        AclFileAttributeView view = Files.getFileAttributeView(path, AclFileAttributeView.class);
        if (view == null) {
            return;  // hệ thống tệp không có ACL lẫn POSIX: ứng dụng chỉ ghi nhật ký cảnh báo (xem BackupService.restrictToOwner)
        }
        var owner = Files.getOwner(path);
        List<AclEntry> entries = view.getAcl();
        assertFalse(entries.isEmpty(), path.toString());
        for (AclEntry entry : entries) {
            assertEquals(owner, entry.principal(), "Chỉ chủ sở hữu được có mục quyền ở " + path + ", gặp " + entry);
        }
    }

    // ---------- F-03: xem trước liệt kê tài khoản ----------

    @Test
    @DisplayName("F-03: xem trước liệt kê tên đăng nhập, vai trò và trạng thái các tài khoản trong tệp (không hiện mã băm mật khẩu); cần quyền sao lưu / khôi phục")
    void preview_lists_accounts_in_the_file() {
        TestApp app = admin();
        AccountSummary treasurer = app.ctx.accounts.create("thu.quy", "Thủ quỹ", Role.TREASURER, "MatKhau#Thuquy1");
        AccountSummary other = app.ctx.accounts.create("nghi.viec", "Nghỉ việc", Role.TREASURER, "MatKhau#Nghiviec1");
        app.ctx.accounts.deactivate(other.id());
        BackupResult backup = app.ctx.backups.backup(dir.resolve("xem"));

        BackupPreview preview = app.ctx.backups.previewDetails(backup.file());
        assertEquals(backup.summary(), preview.summary());
        assertEquals(3, preview.accountCount());
        assertEquals(2, preview.activeCount());
        assertEquals(Set.of("admin", "thu.quy", "nghi.viec"), preview.accounts().stream().map(BackupPreview.AccountLine::username).collect(java.util.stream.Collectors.toSet()));
        BackupPreview.AccountLine adminLine = preview.accounts().stream().filter(a -> a.username().equals("admin")).findFirst().orElseThrow();
        assertTrue(adminLine.admin() && adminLine.active());
        assertFalse(preview.accounts().stream().filter(a -> a.username().equals("nghi.viec")).findFirst().orElseThrow().active());
        assertNotEquals(treasurer.id(), other.id());

        String text = preview.describe();
        assertTrue(text.contains("Tài khoản trong tệp: 3 (đang hoạt động: 2)"), text);
        assertTrue(text.contains("nghi.viec - Thủ quỹ - đã vô hiệu hóa"), text);
        assertTrue(text.contains("admin - Quản trị hệ thống - đang hoạt động"), text);
        assertFalse(text.toLowerCase().contains("hash") || text.contains("password"), "Không hiện mã băm mật khẩu");

        app.ctx.auth.logout();
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.backups.previewDetails(backup.file()));
        app.ctx.auth.login("thu.quy", "MatKhau#Thuquy1");
        assertThrows(AccessDeniedException.class, () -> app.ctx.backups.previewDetails(backup.file()));
    }

    @Test
    @DisplayName("F-03: mã băm không còn được mô tả là chống sửa: thông báo tệp bị đổi nói 'hỏng hoặc đã bị thay đổi'; javadoc nêu rõ giới hạn")
    void hash_mismatch_message_does_not_promise_tamper_detection() throws Exception {
        TestApp app = admin();
        BackupResult backup = app.ctx.backups.backup(dir.resolve("hong"));
        byte[] bytes = Files.readAllBytes(backup.file());
        bytes[bytes.length / 2] ^= 0x01;
        Path flipped = dir.resolve("hong.bmbak");
        Files.write(flipped, bytes);
        ValidationException e = assertThrows(ValidationException.class, () -> app.ctx.backups.preview(flipped));
        assertTrue(e.fieldErrors().get("file").contains("hỏng hoặc đã bị thay đổi"), e.getMessage());
        assertFalse(e.fieldErrors().get("file").contains("bị sửa"), e.getMessage());
    }

    // ---------- F-04: phải còn Quản trị đang hoạt động ----------

    @Test
    @DisplayName("F-04: tệp chỉ có Quản trị bị vô hiệu hóa (còn Thủ quỹ hoạt động) bị từ chối ở xem trước và khôi phục, dữ liệu cũ giữ nguyên; còn một Quản trị hoạt động khác thì khôi phục được")
    void file_whose_only_admin_is_disabled_is_rejected() {
        TestApp source = admin();
        source.ctx.accounts.create("thu.quy", "Thủ quỹ", Role.TREASURER, "MatKhau#Thuquy1");
        setStatus(source, adminId(source), "DISABLED");
        BackupResult bad = source.ctx.backups.writeBackup(dir.resolve("khong-admin"));

        TestApp target = admin();
        target.household("GIU-NGUYEN");
        List<Long> before = rowCounts(target);
        ValidationException preview = assertThrows(ValidationException.class, () -> target.ctx.backups.preview(bad.file()));
        assertTrue(preview.fieldErrors().get("file").contains("đang hoạt động"), preview.getMessage());
        assertThrows(ValidationException.class, () -> target.ctx.backups.previewDetails(bad.file()));
        ValidationException restore = assertThrows(ValidationException.class, () -> target.ctx.backups.restore(bad.file(), true));
        assertTrue(restore.fieldErrors().get("file").contains("đang hoạt động"), restore.getMessage());
        assertEquals(before, rowCounts(target), "Dữ liệu cũ giữ nguyên");
        assertTrue(target.ctx.session.current().isPresent(), "Từ chối thì phiên không bị kết thúc");
        assertEquals(1, target.ctx.households.search("GIU-NGUYEN").size());

        // còn một Quản trị khác đang hoạt động: hợp lệ dù Quản trị đầu tiên bị vô hiệu hóa
        TestApp mixed = admin();
        mixed.ctx.accounts.create("quan.tri.2", "Quản trị hai", Role.ADMIN, "MatKhau#Quantri2");
        setStatus(mixed, adminId(mixed), "DISABLED");
        BackupResult good = mixed.ctx.backups.writeBackup(dir.resolve("co-admin"));
        assertEquals(2, target.ctx.backups.preview(good.file()).rowCount("accounts"));
        target.ctx.backups.restore(good.file(), true);
        assertEquals(2, target.countRows("accounts"));
        assertThrows(LoginFailedException.class, () -> target.ctx.auth.login("admin", TestApp.ADMIN_PASSWORD), "Quản trị cũ vẫn bị vô hiệu hóa sau khôi phục");
        target.ctx.auth.login("quan.tri.2", "MatKhau#Quantri2");
    }

    // ---------- F-05: sao lưu đồng thời ----------

    @Test
    @DisplayName("F-05: hai lượt sao lưu đồng thời trong cùng một giây vào cùng thư mục tạo các tệp khác tên, không ghi đè nhau, không còn tệp tạm, tất cả khôi phục được")
    void concurrent_backups_never_overwrite_each_other() throws Exception {
        TestApp app = admin();
        app.household("DONG-THOI");
        Path folder = dir.resolve("dong-thoi");
        int rounds = 6;
        ExecutorService pool = Executors.newFixedThreadPool(2);
        List<Path> files = new ArrayList<>();
        try {
            for (int round = 0; round < rounds; round++) {
                CountDownLatch start = new CountDownLatch(1);
                List<Future<BackupResult>> futures = new ArrayList<>();
                for (int i = 0; i < 2; i++) {
                    futures.add(pool.submit(() -> {
                        start.await();
                        return app.ctx.backups.writeBackup(folder);
                    }));
                }
                start.countDown();
                for (Future<BackupResult> future : futures) {
                    files.add(future.get(60, TimeUnit.SECONDS).file());
                }
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(2 * rounds, new HashSet<>(files).size(), "Mọi lượt phải ra một tệp riêng: " + files);
        try (Stream<Path> listed = Files.list(folder)) {
            List<String> names = listed.map(p -> p.getFileName().toString()).toList();
            assertEquals(2 * rounds, names.size(), "Chỉ có tệp sao lưu, không còn tệp tạm: " + names);
            assertTrue(names.stream().allMatch(n -> n.endsWith(BackupService.FILE_EXTENSION)), names.toString());
        }
        // cùng một giây (đồng hồ giả đứng yên) nên phải có hậu tố _2, _3...
        assertTrue(files.stream().anyMatch(f -> f.getFileName().toString().contains("_2")), "Phải có tệp hậu tố _2: " + files);
        for (Path file : files) {
            assertTrue(app.ctx.backups.preview(file).totalRows() > 0, file.toString());
        }
        TestApp fresh = admin();
        fresh.ctx.backups.restore(files.get(files.size() - 1), true);
        assertEquals(1, fresh.countRows("households"));
    }

    // ---------- O-3: khôi phục đúng tệp đã xem trước ----------

    @Test
    @DisplayName("O-3: tệp đã xem trước bị thay bằng tệp hợp lệ khác trước khi bấm Khôi phục thì bị từ chối (dữ liệu giữ nguyên); xem trước lại thì khôi phục được; tệp chưa xem trước không bị chặn")
    void restore_refuses_a_file_that_changed_since_it_was_previewed() throws Exception {
        TestApp source = admin();
        BackupResult first = source.ctx.backups.backup(dir.resolve("goc"));
        source.household("KHAC");
        BackupResult second = source.ctx.backups.backup(dir.resolve("khac"));

        TestApp app = admin();
        Path chosen = dir.resolve("da-chon.bmbak");
        Files.copy(first.file(), chosen);
        app.ctx.backups.preview(chosen);
        Files.copy(second.file(), chosen, java.nio.file.StandardCopyOption.REPLACE_EXISTING);  // thay giữa lúc đọc cảnh báo
        List<Long> before = rowCounts(app);
        ValidationException e = assertThrows(ValidationException.class, () -> app.ctx.backups.restore(chosen, true));
        assertTrue(e.fieldErrors().get("file").contains("thay đổi kể từ lúc xem trước"), e.getMessage());
        assertEquals(before, rowCounts(app));
        assertTrue(app.ctx.session.current().isPresent());

        app.ctx.backups.previewDetails(chosen);  // xem trước lại đúng tệp hiện tại
        app.ctx.backups.restore(chosen, true);
        assertEquals(1, app.countRows("households"));

        // tệp chưa từng xem trước (gọi chương trình, không qua giao diện) vẫn khôi phục được như trước
        TestApp other = admin();
        other.ctx.backups.restore(second.file(), true);
        assertEquals(1, other.countRows("households"));
    }
    // <<< [S3-T41] kết thúc
}
