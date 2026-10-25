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

}
