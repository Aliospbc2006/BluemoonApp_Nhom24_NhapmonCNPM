package vn.bluemoon.db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.config.AppConfig;
import vn.bluemoon.dao.AccountDao;
import vn.bluemoon.service.AdminSeeder;
import vn.bluemoon.service.PasswordHasher;

/** [S1-T03] Cấu hình + script. [S1-T06] Bảng tài khoản. [S1-T08] Tài khoản quản trị ban đầu. [S1-T13] Không lộ mật khẩu. [S1-T26] Dữ liệu giả. */
class SchemaAndSeedTest {

    // >>> [S1-T03][S1-T06] bắt đầu: kiểm thử script tạo bảng (gồm bảng accounts) và bộ tách câu lệnh
    private static Database emptyDatabase() {
        return new Database("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
    }

    @Test
    @DisplayName("T03: chạy script tạo bảng nhiều lần vẫn an toàn")
    void schema_creation_is_idempotent() {
        Database db = emptyDatabase();
        SchemaLoader.createSchema(db);
        SchemaLoader.createSchema(db);
    }

    @Test
    @DisplayName("T03: bộ tách câu lệnh bỏ chú thích cả dòng và tách đúng theo dấu chấm phẩy")
    void statement_splitter() {
        List<String> statements = SchemaLoader.splitStatements(
                "-- chú thích\nCREATE TABLE a (\n  id INT\n);\n\n-- tiếp\nINSERT INTO a VALUES (1);\n");
        assertEquals(2, statements.size());
        assertTrue(statements.get(0).startsWith("CREATE TABLE a"));
        assertFalse(statements.get(0).endsWith(";"));
        assertEquals("INSERT INTO a VALUES (1)", statements.get(1));
    }
    // <<< [S1-T03][S1-T06] kết thúc

    // >>> [S1-T08] bắt đầu: kiểm thử tạo tài khoản quản trị ban đầu
    @Test
    @DisplayName("T08: chưa có tài khoản và chưa cấu hình mật khẩu thì báo lỗi rõ ràng, không tạo tài khoản mặc định")
    void seeding_without_configured_password_fails_clearly() {
        Database db = emptyDatabase();
        SchemaLoader.createSchema(db);
        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> AdminSeeder.seedIfEmpty(db, new AccountDao(), new PasswordHasher(1000), AppConfig.of(Map.of())));
        assertTrue(e.getMessage().contains("admin.password"));
        assertEquals(0L, db.read(c -> new AccountDao().count(c)).longValue());
    }

    @Test
    @DisplayName("T08: tạo quản trị đúng một lần, lần sau không đụng tới; mật khẩu quá ngắn bị từ chối")
    void seeding_happens_once_and_enforces_min_length() {
        Database db = emptyDatabase();
        SchemaLoader.createSchema(db);
        PasswordHasher hasher = new PasswordHasher(1000);
        assertThrows(IllegalStateException.class, () -> AdminSeeder.seedIfEmpty(db, new AccountDao(), hasher,
                AppConfig.of(Map.of("admin.password", "ngan"))));
        AppConfig config = AppConfig.of(Map.of("admin.password", "MatKhau#Quantri1", "admin.username", "Quan.Tri"));
        assertTrue(AdminSeeder.seedIfEmpty(db, new AccountDao(), hasher, config));
        assertFalse(AdminSeeder.seedIfEmpty(db, new AccountDao(), hasher, config));
        assertEquals(1L, db.read(c -> new AccountDao().count(c)).longValue());
        assertTrue(db.read(c -> new AccountDao().findByUsername(c, "quan.tri")).isPresent());
    }
    // <<< [S1-T08] kết thúc

    // >>> [S1-T03][S1-T08][S1-T13] bắt đầu: kiểm thử file cấu hình mẫu không chứa mật khẩu
    @Test
    @DisplayName("T08/T03: file cấu hình mẫu trong repo không chứa mật khẩu nào")
    void example_config_contains_no_secrets() throws IOException {
        try (InputStream in = getClass().getResourceAsStream("/bluemoon.local.properties.example")) {
            String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(text.lines().anyMatch(l -> l.equals("admin.password=")));
            assertTrue(text.lines().anyMatch(l -> l.equals("db.password=")));
        }
    }
    // <<< [S1-T03][S1-T08][S1-T13] kết thúc

    // >>> [S1-T26] bắt đầu: kiểm thử nạp dữ liệu giả
    @Test
    @DisplayName("T26: nạp dữ liệu giả thành công; nạp lần hai bị từ chối để không nhân đôi")
    void demo_data_loads_once() {
        TestApp app = TestApp.create();
        SchemaLoader.loadDemoData(app.db);
        assertEquals(5, app.countRows("households"));
        assertEquals(10, app.countRows("residents"));
        assertEquals(3, app.countRows("movements"));
        assertEquals(2, app.countRows("temporary_periods"));
        assertThrows(IllegalStateException.class, () -> SchemaLoader.loadDemoData(app.db));
    }

    @Test
    @DisplayName("T26: trạng thái trong dữ liệu giả đúng theo ngày (người chuyển đi, người sắp chuyển đi, tạm vắng hết hạn)")
    void demo_data_statuses_follow_dates() {
        TestApp app = TestApp.create();
        SchemaLoader.loadDemoData(app.db);
        app.loginAdmin();
        var rows = app.ctx.residents.listAll("");
        var byName = new java.util.HashMap<String, vn.bluemoon.service.ResidentView>();
        rows.forEach(r -> byName.put(r.view().resident().fullName(), r.view()));
        assertEquals("Đã rời đi", byName.get("Trần Văn Thử").status().toString());
        assertEquals("Đang cư trú", byName.get("Lê Văn Con Giả").status().toString());
        assertTrue(byName.get("Lê Thị Mẫu").hasExpiredPeriod());
        app.clock.advanceDays(60);
        assertEquals("Đã rời đi", app.ctx.residents.listAll("Con Giả").get(0).view().status().toString());
    }
    // <<< [S1-T26] kết thúc
}
