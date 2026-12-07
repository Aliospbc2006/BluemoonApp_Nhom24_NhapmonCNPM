package vn.bluemoon.db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;

/**
 * [S3-T30] Test chỉ mục cho các cột được tìm kiếm / lọc (US-39): chỉ mục có tồn tại, chạy lại tạo bảng không lỗi và không nhân đôi chỉ mục, thiếu thì tạo lại,
 * script không dùng cú pháp riêng một bên. LƯU Ý: chạy trên H2; việc bộ nạp kiểm tra tồn tại qua DatabaseMetaData chạy đúng trên MySQL 8 thật CHƯA được kiểm chứng.
 */
class IndexSchemaTest {

    // >>> [S3-T30] bắt đầu: test chỉ mục (tồn tại, chạy lại an toàn, tạo lại khi thiếu, không có IF NOT EXISTS)
    private static final Pattern STATEMENT = Pattern.compile("(?is)^CREATE\\s+INDEX\\s+(\\w+)\\s+ON\\s+(\\w+)\\s*\\((.*)\\)$");

    /** Chỉ mục của một bảng đọc thẳng từ siêu dữ liệu JDBC (không qua bộ nạp): tên chỉ mục viết hoa thành danh sách cột theo thứ tự. */
    private static Map<String, List<String>> indexesOf(Connection c, String table) throws SQLException {
        Map<String, List<String>> result = new TreeMap<>();
        DatabaseMetaData meta = c.getMetaData();
        try (ResultSet rs = meta.getIndexInfo(null, null, table.toUpperCase(Locale.ROOT), false, false)) {
            Map<String, TreeMap<Short, String>> byName = new TreeMap<>();
            while (rs.next()) {
                String name = rs.getString("INDEX_NAME");
                String column = rs.getString("COLUMN_NAME");
                if (name != null && column != null) {
                    byName.computeIfAbsent(name.toUpperCase(Locale.ROOT), k -> new TreeMap<>()).put(rs.getShort("ORDINAL_POSITION"), column.toLowerCase(Locale.ROOT));
                }
            }
            byName.forEach((name, cols) -> result.put(name, new ArrayList<>(cols.values())));
        }
        return result;
    }

    private static boolean exists(TestApp app, String table, String name) {
        return app.db.read(c -> SchemaLoader.indexExists(c, table, name));
    }

    private static List<String> scriptStatements() throws IOException {
        try (InputStream in = SchemaLoader.class.getResourceAsStream("/db/12_chi_muc.sql")) {
            assertNotNull(in, "Không thấy /db/12_chi_muc.sql");
            return SchemaLoader.splitStatements(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    private static long totalIndexCount(TestApp app) {
        return app.db.read(c -> {
            long total = 0;
            for (String table : List.of("households", "residents", "receivables", "payments", "fees", "fee_price_versions", "movements", "temporary_periods",
                    "payment_revisions", "accounts")) {
                total += indexesOf(c, table).size();
            }
            return total;
        });
    }

    @Test
    @DisplayName("T30: mọi chỉ mục khai báo trong 12_chi_muc.sql đều tồn tại sau khi tạo bảng, đúng bảng và đúng cột")
    void every_declared_index_exists() throws Exception {
        TestApp app = TestApp.create();
        List<String> statements = scriptStatements();
        assertTrue(statements.size() >= 7, "Mong đợi ít nhất 7 chỉ mục, có " + statements.size());
        for (String sql : statements) {
            Matcher m = STATEMENT.matcher(sql.trim());
            assertTrue(m.matches(), "Câu không đúng dạng CREATE INDEX tên ON bảng (cột): " + sql);
            String name = m.group(1);
            String table = m.group(2);
            List<String> columns = List.of(m.group(3).toLowerCase(Locale.ROOT).replace(" ", "").split(","));
            assertTrue(name.length() <= 64, "Tên chỉ mục quá dài với MySQL: " + name);
            Map<String, List<String>> found = app.db.read(c -> indexesOf(c, table));
            assertEquals(columns, found.get(name.toUpperCase(Locale.ROOT)), "Chỉ mục " + name + " của bảng " + table + " thiếu hoặc sai cột; có: " + found);
            assertTrue(exists(app, table, name), "indexExists không nhận ra " + name);
        }
    }

    @Test
    @DisplayName("T30: mỗi cột được tìm kiếm / lọc là cột đầu của ít nhất một chỉ mục (chỉ mục mới hoặc khóa / UNIQUE / khóa ngoại sẵn có)")
    void every_searched_column_has_a_leading_index() {
        TestApp app = TestApp.create();
        Map<String, List<String>> searched = Map.of(
                "households", List.of("apartment_number", "owner_name"),
                "residents", List.of("household_id", "full_name"),
                "receivables", List.of("household_id", "fee_id"),
                "payments", List.of("household_id", "fee_id", "receivable_id", "paid_on"),
                "fees", List.of("name_key", "period_key"),
                "movements", List.of("resident_id"),
                "payment_revisions", List.of("payment_id"));
        app.db.read(c -> {
            searched.forEach((table, columns) -> {
                try {
                    Map<String, List<String>> indexes = indexesOf(c, table);
                    for (String column : columns) {
                        assertTrue(indexes.values().stream().anyMatch(cols -> cols.get(0).equals(column)),
                                "Bảng " + table + " cột " + column + " chưa có chỉ mục dẫn đầu bằng cột này; có: " + indexes);
                    }
                } catch (SQLException e) {
                    throw new IllegalStateException(e);
                }
            });
            return null;
        });
    }

    @Test
    @DisplayName("T30: tạo bảng và chỉ mục chạy lại nhiều lần không lỗi và không nhân đôi chỉ mục")
    void create_schema_is_repeatable() {
        TestApp app = TestApp.create();
        long before = totalIndexCount(app);
        SchemaLoader.createSchema(app.db);
        SchemaLoader.createSchema(app.db);
        SchemaLoader.createIndexes(app.db, "12_chi_muc.sql");
        assertEquals(before, totalIndexCount(app));
    }

    @Test
    @DisplayName("T30: chỉ mục bị mất thì lần tạo bảng sau tạo lại đúng chỉ mục đó")
    void missing_index_is_recreated() throws Exception {
        TestApp app = TestApp.create();
        app.db.read(c -> {
            try (Statement st = c.createStatement()) {
                st.execute("DROP INDEX ix_payments_paid_on");
            }
            return null;
        });
        assertFalse(exists(app, "payments", "ix_payments_paid_on"));
        SchemaLoader.createSchema(app.db);
        assertTrue(exists(app, "payments", "ix_payments_paid_on"));
        assertEquals(List.of("paid_on"), app.db.read(c -> indexesOf(c, "payments")).get("IX_PAYMENTS_PAID_ON"));
    }

    @Test
    @DisplayName("T30: lưới an toàn: tạo chỉ mục trùng tên trực tiếp báo lỗi mà isIndexAlreadyExists nhận ra (mã H2 42111; MySQL 1061 chưa chạy thật)")
    void duplicate_index_error_is_recognised() throws SQLException {
        TestApp app = TestApp.create();
        try (Connection c = app.db.open(); Statement st = c.createStatement()) {
            SQLException error = assertThrows(SQLException.class, () -> st.execute("CREATE INDEX ix_households_owner_name ON households (owner_name)"));
            assertTrue(SchemaLoader.isIndexAlreadyExists(error), "Mã lỗi " + error.getErrorCode() + " / " + error.getSQLState() + " chưa được nhận ra");
            assertFalse(SchemaLoader.isIndexAlreadyExists(new SQLException("lỗi khác", "42000", 1064)));
        }
    }

    @Test
    @DisplayName("T30: script chỉ có CREATE INDEX thuần, KHÔNG dùng IF NOT EXISTS (MySQL 8 không có) và không dùng cú pháp riêng một bên")
    void script_has_no_if_not_exists() throws Exception {
        String text;
        try (InputStream in = SchemaLoader.class.getResourceAsStream("/db/12_chi_muc.sql")) {
            text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        String code = String.join("\n", text.lines().filter(l -> !l.isBlank() && !l.trim().startsWith("--")).toList()).toUpperCase(Locale.ROOT);
        assertFalse(code.contains("IF NOT EXISTS"), "MySQL 8 không có CREATE INDEX IF NOT EXISTS");
        assertFalse(code.contains("DROP INDEX"));
        assertFalse(code.contains("ALTER TABLE"));
        for (String sql : scriptStatements()) {
            assertTrue(STATEMENT.matcher(sql.trim()).matches(), sql);
        }
        assertTrue(SchemaLoader.INDEX_SCRIPTS_S3.contains("12_chi_muc.sql"));
    }
    // <<< [S3-T30] kết thúc
}
