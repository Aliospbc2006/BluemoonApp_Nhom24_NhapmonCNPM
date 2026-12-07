package vn.bluemoon.db;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * [S1-T03] Chạy các script SQL trong thư mục Database (được đóng gói vào /db của jar) theo thứ tự đặt tên.
 * Quy ước: tên file "NN_ten.sql"; mỗi câu lệnh kết thúc bằng dấu chấm phẩy ở cuối dòng; chỉ dùng chú thích cả dòng "-- ".
 * Không dùng dấu chấm phẩy bên trong chuỗi ký tự.
 */
public final class SchemaLoader {

    // >>> [S1-T03] bắt đầu: danh sách script tạo bảng theo thứ tự (mỗi script ghi task của bảng ở cuối dòng)
    /** Thứ tự tạo bảng. Mỗi script dùng CREATE TABLE IF NOT EXISTS nên chạy lại an toàn. */
    public static final List<String> SCHEMA_SCRIPTS = List.of(
            "01_tai_khoan.sql",          // [S1-T06]
            "02_ho_gia_dinh.sql",        // [S1-T18]
            "03_nhan_khau.sql",          // [S1-T22]
            "04_bien_dong.sql",          // [S1-T37]
            "05_tam_tru_tam_vang.sql");  // [S1-T41]
            // <<< [S1-T03] kết thúc

    // >>> [S2-T01][S2-T05] bắt đầu: danh sách script tạo bảng của Sprint 2 (chạy sau các script Sprint 1) và script dữ liệu giả Sprint 2
    /**
     * Script tạo bảng của khối A (06, 07), chạy sau {@link #SCHEMA_SCRIPTS}. [S2-T42] KHÔNG thêm script mới vào danh sách này: mỗi khối sau có danh
     * sách riêng chạy theo thứ tự phụ thuộc ({@link #SCHEMA_SCRIPTS_S2_B}, {@code _C}, {@code _D}, {@code _E}); script mới đặt số 12 trở đi vào một
     * danh sách mới ngay sau {@link #SCHEMA_SCRIPTS_S2_E}, kèm vòng lặp riêng trong {@link #createSchema}.
     */
    public static final List<String> SCHEMA_SCRIPTS_S2 = List.of(
            "06_khoan_thu.sql",              // [S2-T01]
            "07_phien_ban_don_gia.sql");     // [S2-T05]

    /** Dữ liệu giả của Sprint 2, nạp ngay sau {@link #DEMO_SCRIPT} trong {@link #loadDemoData}. */
    public static final String DEMO_SCRIPT_S2 = "91_du_lieu_gia_s2.sql";
    // <<< [S2-T01][S2-T05] kết thúc

    // >>> [S2-T10] bắt đầu: script tạo bảng của khối B (khoản phải thu), chạy ngay sau SCHEMA_SCRIPTS_S2 để không sửa vùng của khối A
    /** Script tạo bảng của khối B, phụ thuộc bảng khoản thu (06) và hộ gia đình (02). */
    public static final List<String> SCHEMA_SCRIPTS_S2_B = List.of(
            "08_khoan_phai_thu.sql");        // [S2-T10]
    // <<< [S2-T10] kết thúc

    // >>> [S2-T17] bắt đầu: script tạo bảng của khối C (thanh toán), chạy sau khối B vì có khóa ngoại tới receivables
    /**
     * Script tạo bảng của khối C, chạy SAU {@link #SCHEMA_SCRIPTS_S2_B} (khóa ngoại tới bảng khoản phải thu 08). KHÔNG thêm vào
     * {@link #SCHEMA_SCRIPTS_S2}: danh sách đó chạy trước khối B nên khóa ngoại sẽ lỗi. Mỗi khối sau có danh sách riêng
     * theo cùng cách; mọi script chạy lại mỗi lần khởi động nên chỉ dùng CREATE TABLE IF NOT EXISTS (không ALTER TABLE ADD COLUMN).
     */
    public static final List<String> SCHEMA_SCRIPTS_S2_C = List.of(
            "09_thanh_toan.sql");            // [S2-T17]
    // <<< [S2-T17] kết thúc

    // >>> [S2-T30] bắt đầu: script tạo bảng của khối D (lịch sử sửa / hủy thanh toán), chạy sau khối C vì có khóa ngoại tới payments
    /**
     * Script tạo bảng của khối D, chạy SAU {@link #SCHEMA_SCRIPTS_S2_C} (khóa ngoại tới bảng thanh toán 09). Script chạy lại mỗi lần khởi động
     * nên chỉ dùng CREATE TABLE IF NOT EXISTS. Số 11 đã dùng cho khối E.
     */
    public static final List<String> SCHEMA_SCRIPTS_S2_D = List.of(
            "10_lich_su_thanh_toan.sql");    // [S2-T30]
    // <<< [S2-T30] kết thúc

    // >>> [S2-T38] bắt đầu: script tạo bảng của khối E (trạng thái tài khoản), chạy sau khối D; khóa ngoại tới accounts (script 01)
    /**
     * Script tạo bảng của khối E, chạy SAU {@link #SCHEMA_SCRIPTS_S2_D}. Chỉ dùng CREATE TABLE IF NOT EXISTS (script chạy lại mỗi lần khởi động).
     * Số script tiếp theo còn trống: 12.
     */
    public static final List<String> SCHEMA_SCRIPTS_S2_E = List.of(
            "11_trang_thai_tai_khoan.sql");  // [S2-T38]
    // <<< [S2-T38] kết thúc

    // >>> [S3-T30] bắt đầu: danh sách script chỉ mục của Sprint 3, chạy sau mọi danh sách tạo bảng và KHÔNG qua run() (xem createIndexes)
    /**
     * Script chỉ mục, chạy SAU mọi danh sách tạo bảng ở trên. Khác các script bảng: MySQL 8 KHÔNG có {@code CREATE INDEX IF NOT EXISTS} (H2 thì có) nên
     * file chỉ chứa câu {@code CREATE INDEX} thuần và {@link #createIndexes} kiểm tra chỉ mục đã tồn tại qua {@link DatabaseMetaData} trước khi tạo.
     * Số script tiếp theo còn trống: 13.
     */
    public static final List<String> INDEX_SCRIPTS_S3 = List.of(
            "12_chi_muc.sql");               // [S3-T30]
    // <<< [S3-T30] kết thúc

    // >>> [S1-T26] bắt đầu: hằng số tên script dữ liệu giả
    /** [S1-T26] Script dữ liệu giả để trình diễn. */
    public static final String DEMO_SCRIPT = "90_du_lieu_gia.sql";
    // <<< [S1-T26] kết thúc

    // >>> [S1-T03] bắt đầu: createSchema: chạy lần lượt các script tạo bảng
    private SchemaLoader() {
    }

    public static void createSchema(Database db) {
        for (String script : SCHEMA_SCRIPTS) {
            run(db, script);
        }
        // <<< [S1-T03] kết thúc
        // >>> [S2-T01][S2-T05] bắt đầu: chạy tiếp các script tạo bảng của Sprint 2
        for (String script : SCHEMA_SCRIPTS_S2) {
            run(db, script);
        }
        // <<< [S2-T01][S2-T05] kết thúc
        // >>> [S2-T10] bắt đầu: chạy tiếp script tạo bảng khoản phải thu của khối B
        for (String script : SCHEMA_SCRIPTS_S2_B) {
            run(db, script);
        }
        // <<< [S2-T10] kết thúc
        // >>> [S2-T17] bắt đầu: chạy tiếp script tạo bảng thanh toán của khối C
        for (String script : SCHEMA_SCRIPTS_S2_C) {
            run(db, script);
        }
        // <<< [S2-T17] kết thúc
        // >>> [S2-T30] bắt đầu: chạy tiếp script tạo bảng lịch sử sửa / hủy thanh toán của khối D
        for (String script : SCHEMA_SCRIPTS_S2_D) {
            run(db, script);
        }
        // <<< [S2-T30] kết thúc
        // >>> [S2-T38] bắt đầu: chạy tiếp script tạo bảng trạng thái tài khoản của khối E
        for (String script : SCHEMA_SCRIPTS_S2_E) {
            run(db, script);
        }
        // <<< [S2-T38] kết thúc
        // >>> [S3-T30] bắt đầu: tạo chỉ mục cuối cùng (sau khi mọi bảng đã có), chạy lại không lỗi
        for (String script : INDEX_SCRIPTS_S3) {
            createIndexes(db, script);
        }
        // <<< [S3-T30] kết thúc
        // >>> [S1-T03] bắt đầu: đóng hàm createSchema
    }
    // <<< [S1-T03] kết thúc

    // >>> [S1-T26] bắt đầu: loadDemoData: nạp dữ liệu giả, từ chối nếu đã có hộ
    /** [S1-T26] Nạp dữ liệu giả; từ chối nếu đã có hộ gia đình để không nhân đôi dữ liệu. */
    public static void loadDemoData(Database db) {
        boolean hasHouseholds = db.read(connection -> {
            try (Statement st = connection.createStatement();
                 ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM households")) {
                rs.next();
                return rs.getLong(1) > 0;
            }
        });
        if (hasHouseholds) {
            throw new IllegalStateException("Đã có dữ liệu hộ gia đình, không nạp dữ liệu giả để tránh trùng lặp.");
        }
        run(db, DEMO_SCRIPT);
        // <<< [S1-T26] kết thúc
        // >>> [S2-T01][S2-T05] bắt đầu: nạp tiếp dữ liệu giả của Sprint 2 (khoản thu và phiên bản đơn giá)
        run(db, DEMO_SCRIPT_S2);
        // <<< [S2-T01][S2-T05] kết thúc
        // >>> [S1-T26] bắt đầu: đóng hàm loadDemoData
    }
    // <<< [S1-T26] kết thúc

    // >>> [S3-T29] bắt đầu: dữ liệu giả LỚN (500 hộ) nạp bằng hàm riêng, từ chối nạp trùng
    /** Script dữ liệu giả lớn (US-39), do {@code tools/gen_large_demo.js} sinh ra. Nạp bằng {@link #loadLargeDemoData}, KHÔNG nằm trong {@link #loadDemoData}. */
    public static final String LARGE_DEMO_SCRIPT = "92_du_lieu_lon.sql";

    /** Mẫu số căn hộ của bộ dữ liệu lớn (T1-0101 đến T5-2005; trong LIKE, dấu gạch dưới là một ký tự bất kỳ). Hộ giả nhỏ (A-101...) không khớp mẫu này. */
    public static final String LARGE_DEMO_APARTMENT_PATTERN = "T_-____";

    /**
     * Nạp bộ dữ liệu giả lớn (500 hộ, 2.000 nhân khẩu, 2.000 khoản phải thu, thanh toán) trong MỘT giao dịch: lỗi thì không đổi gì. Chạy được trên CSDL trống
     * lẫn sau {@link #loadDemoData} (hai bộ không trùng số căn hộ lẫn khoản thu). Từ chối ({@link IllegalStateException}) nếu bộ lớn đã được nạp (đã có hộ
     * khớp {@link #LARGE_DEMO_APARTMENT_PATTERN}) hoặc nếu đã có khoản thu trùng tên và kỳ với khoản thu của bộ này (Phí vệ sinh, Phí an ninh, Quỹ khuyến học).
     */
    public static void loadLargeDemoData(Database db) {
        boolean alreadyLoaded = db.read(connection -> {
            try (PreparedStatement ps = connection.prepareStatement("SELECT COUNT(*) FROM households WHERE apartment_number LIKE ?")) {
                ps.setString(1, LARGE_DEMO_APARTMENT_PATTERN);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    return rs.getLong(1) > 0;
                }
            }
        });
        if (alreadyLoaded) {
            throw new IllegalStateException("Đã có dữ liệu giả lớn (các hộ T1-0101 trở đi), không nạp lại để tránh trùng lặp.");
        }
        try {
            run(db, LARGE_DEMO_SCRIPT);
        } catch (DataAccessException e) {
            if (causedByDuplicateKey(e)) {
                throw new IllegalStateException("Không nạp được dữ liệu giả lớn vì đã có khoản thu hoặc hộ trùng tên / kỳ / số căn hộ với bộ này; "
                        + "chưa có gì được ghi.", e);
            }
            throw e;
        }
    }

    private static boolean causedByDuplicateKey(Throwable error) {
        for (Throwable t = error; t != null; t = t.getCause()) {
            if (t instanceof SQLException sql && SqlErrors.isDuplicateKey(sql)) {
                return true;
            }
        }
        return false;
    }
    // <<< [S3-T29] kết thúc

    // >>> [S3-T30] bắt đầu: tạo chỉ mục chạy lại an toàn trên cả MySQL 8 và H2 (kiểm tra tồn tại qua DatabaseMetaData rồi mới CREATE INDEX)
    private static final Pattern CREATE_INDEX = Pattern.compile("(?is)^\\s*CREATE\\s+INDEX\\s+(\\w+)\\s+ON\\s+(\\w+)\\s*\\(.*\\)\\s*$");

    /** Mã lỗi "tên chỉ mục đã tồn tại": MySQL ER_DUP_KEYNAME = 1061, H2 INDEX_ALREADY_EXISTS_1 = 42111. Lưới an toàn nếu kiểm tra siêu dữ liệu bỏ sót. */
    public static boolean isIndexAlreadyExists(SQLException e) {
        return e.getErrorCode() == 1061 || e.getErrorCode() == 42111;
    }

    /**
     * Chạy script chỉ mục: mỗi câu phải có dạng {@code CREATE INDEX tên ON bảng (cột, ...)}; chỉ tạo khi chỉ mục tên đó CHƯA có ở bảng ({@link #indexExists}), nên chạy lại
     * nhiều lần không lỗi. Chạy ngoài giao dịch vì DDL của MySQL tự commit. Câu không đúng dạng thì báo lỗi cấu hình (không chạy bừa).
     */
    static void createIndexes(Database db, String script) {
        List<String> statements = splitStatements(read(script));
        db.read(connection -> {
            for (String sql : statements) {
                Matcher m = CREATE_INDEX.matcher(sql);
                if (!m.matches()) {
                    throw new IllegalStateException("Script " + script + " chỉ được chứa câu CREATE INDEX tên ON bảng (cột...): " + sql);
                }
                if (indexExists(connection, m.group(2), m.group(1))) {
                    continue;
                }
                try (Statement st = connection.createStatement()) {
                    st.execute(sql);
                } catch (SQLException e) {
                    if (!isIndexAlreadyExists(e)) {
                        throw new SQLException("Lỗi khi chạy " + script + ": " + sql, e);
                    }
                }
            }
            return null;
        });
    }

    /**
     * Chỉ mục tên {@code indexName} đã có ở bảng {@code table} chưa (không phân biệt hoa thường, vì H2 lưu tên viết hoa còn MySQL giữ nguyên). Dùng
     * {@link DatabaseMetaData#getIndexInfo}, có ở cả hai hệ. Khóa chính, ràng buộc UNIQUE và khóa ngoại cũng là chỉ mục nên cũng được nhận ra theo tên.
     */
    public static boolean indexExists(Connection connection, String table, String indexName) throws SQLException {
        DatabaseMetaData meta = connection.getMetaData();
        for (String name : new String[] {table, table.toUpperCase(Locale.ROOT), table.toLowerCase(Locale.ROOT)}) {
            try (ResultSet rs = meta.getIndexInfo(connection.getCatalog(), null, name, false, false)) {
                while (rs.next()) {
                    String found = rs.getString("INDEX_NAME");
                    if (found != null && found.equalsIgnoreCase(indexName)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
    // <<< [S3-T30] kết thúc

    // >>> [S1-T03] bắt đầu: chạy script trong một giao dịch, tách câu lệnh, đọc script từ /db
    private static void run(Database db, String script) {
        List<String> statements = splitStatements(read(script));
        db.inTransaction((Connection connection) -> {
            for (String sql : statements) {
                try (Statement st = connection.createStatement()) {
                    st.execute(sql);
                } catch (SQLException e) {
                    throw new SQLException("Lỗi khi chạy " + script + ": " + sql, e);
                }
            }
            return null;
        });
    }

    /** Tách nội dung script thành từng câu lệnh (bỏ chú thích cả dòng). Public để kiểm thử. */
    public static List<String> splitStatements(String sql) {
        StringBuilder current = new StringBuilder();
        List<String> result = new ArrayList<>();
        for (String line : sql.split("\\R")) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("--")) {
                continue;
            }
            current.append(line).append('\n');
            if (trimmed.endsWith(";")) {
                String statement = current.toString().trim();
                result.add(statement.substring(0, statement.length() - 1));
                current.setLength(0);
            }
        }
        if (current.toString().trim().length() > 0) {
            result.add(current.toString().trim());
        }
        return result;
    }

    private static String read(String script) {
        try (InputStream in = SchemaLoader.class.getResourceAsStream("/db/" + script)) {
            if (in == null) {
                throw new IllegalStateException("Không tìm thấy script /db/" + script + " (kiểm tra thư mục Database)");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Không đọc được script " + script, e);
        }
    }
    // <<< [S1-T03] kết thúc
}
