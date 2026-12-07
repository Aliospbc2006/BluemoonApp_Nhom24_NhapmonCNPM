package vn.bluemoon.service;

import java.io.BufferedWriter;
import java.io.Closeable;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Định dạng tệp sao lưu BlueMoon (US-38): văn bản UTF-8, mỗi dòng một bản ghi, các trường cách nhau bằng dấu tab. Không dùng thư viện ngoài.
 * <pre>
 * BLUEMOON-BACKUP TAB 1                    (dấu hiệu nhận dạng + phiên bản định dạng)
 * created TAB 2026-11-03T10:00:00          (thời điểm sao lưu theo đồng hồ hệ thống)
 * table TAB households                     (lặp lại cho từng bảng theo thứ tự khóa ngoại)
 * columns TAB id:INT TAB area_m2:DEC ...   (tên cột kèm kiểu: INT, DEC, STR, DATE, TS)
 * row TAB 1 TAB 75.50 ...                  (một dòng một bản ghi, NULL viết là \N)
 * endtable TAB households TAB 5            (số bản ghi của bảng, để phát hiện tệp thiếu dòng)
 * end TAB sha256=...                       (mã băm SHA-256 của MỌI byte đứng trước dòng này: phát hiện tệp bị cắt cụt, ghi dở hoặc hỏng do vô ý)
 * </pre>
 * Giá trị chuỗi thoát: {@code \\} cho dấu gạch chéo ngược, {@code \t}, {@code \n}, {@code \r}; do đó xuống dòng, tab, dấu nháy, dấu chấm phẩy và Unicode
 * (kể cả emoji) đi qua nguyên vẹn, còn chuỗi chữ {@code \N} được ghi là {@code \\N} để không lẫn với NULL.
 * <p>Giới hạn trung thực (Rà soát S3-T41, F-03): mã băm KHÔNG có khóa bí mật nên chỉ phát hiện tệp hỏng hoặc bị cắt cụt do vô ý; nó KHÔNG chống sửa có chủ đích
 * (người sửa nội dung rồi tính lại SHA-256 và ghi lại dòng cuối thì tệp vẫn hợp lệ). Vì vậy màn xem trước khi khôi phục liệt kê cả tài khoản có trong tệp; việc chống
 * giả mạo thật sự cần mã xác thực HMAC với khóa bí mật (đổi định dạng, chờ PO: xem docs/Luu_Y_Cho_PO_S3.md).
 */
final class BackupFormat {

    // >>> [S3-T22] bắt đầu: kiểu giá trị theo mã java.sql.Types, thoát chuỗi, mã hóa giá trị, đọc giá trị từ ResultSet, bộ ghi tệp có mã băm
    private BackupFormat() {
    }

    static final String MAGIC = "BLUEMOON-BACKUP";
    static final int VERSION = 1;
    static final String NULL_TOKEN = "\\N";
    static final String END_PREFIX = "end\tsha256=";

    /** Kiểu giá trị ghi trong tệp. Quy từ mã {@link Types} (không dùng tên kiểu vì H2 và MySQL đặt tên khác nhau). */
    enum Type {
        INT(Types.BIGINT), DEC(Types.DECIMAL), STR(Types.VARCHAR), DATE(Types.DATE), TS(Types.TIMESTAMP);

        final int sqlType;

        Type(int sqlType) {
            this.sqlType = sqlType;
        }
    }

    record Column(String name, Type type) {
    }

    /** Quy mã {@link Types} về kiểu trong tệp; kiểu chưa hỗ trợ thì dừng ngay lúc sao lưu (không bỏ qua cột lặng lẽ). */
    static Type typeOf(int sqlType, String columnName) {
        return switch (sqlType) {
            case Types.BIGINT, Types.INTEGER, Types.SMALLINT, Types.TINYINT -> Type.INT;
            case Types.DECIMAL, Types.NUMERIC -> Type.DEC;
            case Types.VARCHAR, Types.CHAR, Types.LONGVARCHAR, Types.NVARCHAR, Types.NCHAR -> Type.STR;
            case Types.DATE -> Type.DATE;
            case Types.TIMESTAMP -> Type.TS;
            default -> throw new IllegalStateException("Cột " + columnName + " có kiểu dữ liệu (mã " + sqlType + ") mà tệp sao lưu chưa hỗ trợ.");
        };
    }

    static int indexOf(List<Column> columns, String name) {
        for (int i = 0; i < columns.size(); i++) {
            if (columns.get(i).name().equals(name)) {
                return i;
            }
        }
        return -1;
    }

    /** Thoát một chuỗi: gạch chéo ngược, tab, xuống dòng. Các ký tự khác (Unicode, dấu nháy, chấm phẩy) giữ nguyên. */
    static String escape(String text) {
        StringBuilder out = new StringBuilder(text.length() + 8);
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            switch (ch) {
                case '\\' -> out.append("\\\\");
                case '\t' -> out.append("\\t");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                default -> out.append(ch);
            }
        }
        return out.toString();
    }

    /** Giá trị -> chữ trong tệp. Số thập phân giữ nguyên số chữ số lẻ (toPlainString); ngày giờ theo ISO-8601. */
    static String encode(Type type, Object value) {
        if (value == null) {
            return NULL_TOKEN;
        }
        return switch (type) {
            case INT, DATE, TS -> value.toString();
            case DEC -> ((BigDecimal) value).toPlainString();
            case STR -> escape((String) value);
        };
    }

    /** Đọc cột thứ {@code index} của dòng hiện tại thành giá trị Java đúng kiểu (null nếu NULL). */
    static Object read(ResultSet rs, int index, Type type) throws SQLException {
        switch (type) {
            case INT -> {
                long value = rs.getLong(index);
                return rs.wasNull() ? null : value;
            }
            case DEC -> {
                return rs.getBigDecimal(index);
            }
            case STR -> {
                return rs.getString(index);
            }
            case DATE -> {
                return rs.getObject(index, LocalDate.class);
            }
            default -> {
                return rs.getObject(index, LocalDateTime.class);
            }
        }
    }

    /** Tổng số tiền của một dòng thanh toán còn hiệu lực (cột amount khi payment_status = ACTIVE), ngược lại 0. */
    static BigDecimal activeAmount(Object[] row, int amountIndex, int statusIndex) {
        if (amountIndex < 0 || statusIndex < 0 || !"ACTIVE".equals(row[statusIndex]) || row[amountIndex] == null) {
            return BigDecimal.ZERO;
        }
        return (BigDecimal) row[amountIndex];
    }

    /** Bộ ghi tệp sao lưu: ghi từng bảng, từng dòng rồi dòng mã băm cuối cùng. Ký tự không mã hóa được UTF-8 bị từ chối chứ không bị thay bằng dấu hỏi. */
    static final class FileWriter implements Closeable {
        private final OutputStream raw;
        private final MessageDigest digest;
        private final Writer text;
        private List<Column> columns;
        private String table;
        private long rows;

        FileWriter(OutputStream raw, LocalDateTime createdAt) throws IOException {
            this.raw = raw;
            try {
                this.digest = MessageDigest.getInstance("SHA-256");
            } catch (NoSuchAlgorithmException e) {
                throw new IllegalStateException("Máy không có thuật toán SHA-256", e);
            }
            DigestOutputStream hashed = new DigestOutputStream(raw, digest);
            this.text = new BufferedWriter(new OutputStreamWriter(hashed, StandardCharsets.UTF_8.newEncoder()
                    .onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)));
            line(MAGIC + "\t" + VERSION);
            line("created\t" + createdAt);
        }

        private void line(String content) throws IOException {
            text.write(content);
            text.write('\n');
        }

        void beginTable(String name, List<Column> tableColumns) throws IOException {
            this.table = name;
            this.columns = tableColumns;
            this.rows = 0;
            line("table\t" + name);
            StringBuilder header = new StringBuilder("columns");
            for (Column column : tableColumns) {
                header.append('\t').append(column.name()).append(':').append(column.type());
            }
            line(header.toString());
        }

        void row(Object[] values) throws IOException {
            StringBuilder row = new StringBuilder("row");
            for (int i = 0; i < values.length; i++) {
                row.append('\t').append(encode(columns.get(i).type(), values[i]));
            }
            line(row.toString());
            rows++;
        }

        void endTable() throws IOException {
            line("endtable\t" + table + "\t" + rows);
        }

        /** Ghi dòng mã băm (mã băm chỉ tính các byte đứng TRƯỚC dòng này). */
        void finish() throws IOException {
            text.flush();
            String hash = HexFormat.of().formatHex(digest.digest());
            raw.write((END_PREFIX + hash + "\n").getBytes(StandardCharsets.US_ASCII));
            raw.flush();
        }

        @Override
        public void close() throws IOException {
            raw.close();
        }
    }
    // <<< [S3-T22] kết thúc

    // >>> [S3-T23] bắt đầu: bộ đọc và kiểm tra tệp sao lưu: dấu hiệu nhận dạng, mã băm, thứ tự bảng, số cột, số bản ghi, kiểu từng giá trị
    private static final Pattern IDENTIFIER = Pattern.compile("[a-z][a-z0-9_]{0,63}");
    private static final Pattern HASH = Pattern.compile("[0-9a-f]{64}");

    /** Một bảng đã đọc và đã kiểm tra kiểu từng giá trị. */
    record TableData(String name, List<Column> columns, List<Object[]> rows) {
    }

    /** Toàn bộ tệp đã đọc xong (chưa chạm cơ sở dữ liệu). */
    record Parsed(LocalDateTime createdAt, List<TableData> tables, String hash) {  // Rà soát S3-T41 (O-3): hash = SHA-256 đã kiểm của nội dung tệp, để so giữa lúc xem trước và lúc khôi phục
        TableData table(String name) {
            return tables.stream().filter(t -> t.name().equals(name)).findFirst().orElseThrow();
        }
    }

    private static ValidationException invalid(String message) {
        return new ValidationException(Map.of("file", "Tệp sao lưu không hợp lệ: " + message));
    }

    /**
     * Đọc và kiểm tra toàn bộ tệp trong bộ nhớ: dấu hiệu nhận dạng và phiên bản, mã băm SHA-256, mã hóa UTF-8, các bảng đúng và đủ theo thứ tự
     * {@code expectedTables}, số cột, số bản ghi của từng bảng và từng giá trị đúng kiểu. Lỗi: {@link ValidationException} (khóa "file").
     */
    static Parsed parse(byte[] bytes, List<String> expectedTables) {
        byte[] magic = (MAGIC + "\t").getBytes(StandardCharsets.US_ASCII);
        if (bytes.length < magic.length || !Arrays.equals(Arrays.copyOf(bytes, magic.length), magic)) {
            throw invalid("đây không phải tệp sao lưu của BlueMoon.");
        }
        // Dòng cuối: "end<TAB>sha256=<64 ký tự hex>\n"
        if (bytes[bytes.length - 1] != '\n') {
            throw invalid("thiếu dòng kết thúc (tệp có thể bị cắt cụt).");
        }
        int lastLineStart = bytes.length - 1;
        while (lastLineStart > 0 && bytes[lastLineStart - 1] != '\n') {
            lastLineStart--;
        }
        String footer = new String(bytes, lastLineStart, bytes.length - 1 - lastLineStart, StandardCharsets.ISO_8859_1);
        if (!footer.startsWith(END_PREFIX) || !HASH.matcher(footer.substring(END_PREFIX.length())).matches()) {
            throw invalid("thiếu dòng mã băm cuối tệp (tệp có thể bị cắt cụt hoặc hỏng).");
        }
        String expectedHash = footer.substring(END_PREFIX.length());
        MessageDigest sha;
        try {
            sha = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Máy không có thuật toán SHA-256", e);
        }
        sha.update(bytes, 0, lastLineStart);
        if (!HexFormat.of().formatHex(sha.digest()).equals(expectedHash)) {
            throw invalid("mã băm không khớp (tệp bị hỏng hoặc đã bị thay đổi sau khi sao lưu).");  // Rà soát S3-T41 (F-03): không hứa phát hiện mọi sửa đổi
        }
        String body;
        try {
            body = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes, 0, lastLineStart)).toString();
        } catch (CharacterCodingException e) {
            throw invalid("nội dung không phải chữ UTF-8 hợp lệ.");
        }
        return parseBody(body.split("\n", -1), expectedTables, expectedHash);
    }

    private static Parsed parseBody(String[] lines, List<String> expectedTables, String hash) {
        int count = lines.length - 1;  // phần tử cuối rỗng do dòng cuối của thân kết thúc bằng xuống dòng
        int[] pos = {0};
        String[] header = fields(lines, count, pos, MAGIC);
        if (!MAGIC.equals(header[0]) || header.length != 2 || !String.valueOf(VERSION).equals(header[1])) {
            throw invalid("phiên bản định dạng không được hỗ trợ (cần phiên bản " + VERSION + ").");
        }
        String[] created = fields(lines, count, pos, "created");
        LocalDateTime createdAt;
        try {
            createdAt = LocalDateTime.parse(created[1]);
        } catch (DateTimeParseException | ArrayIndexOutOfBoundsException e) {
            throw invalid("dòng " + pos[0] + ": thời điểm sao lưu sai định dạng.");
        }
        List<TableData> tables = new ArrayList<>();
        for (String expected : expectedTables) {
            String[] tableLine = fields(lines, count, pos, "table");
            if (tableLine.length != 2 || !tableLine[1].equals(expected)) {
                throw invalid("dòng " + pos[0] + ": mong đợi bảng \"" + expected + "\" nhưng gặp \"" + (tableLine.length > 1 ? tableLine[1] : "") + "\" (thiếu bảng hoặc sai thứ tự).");
            }
            String[] columnLine = fields(lines, count, pos, "columns");
            List<Column> columns = parseColumns(columnLine, expected, pos[0]);
            List<Object[]> rows = new ArrayList<>();
            while (pos[0] < count && lines[pos[0]].startsWith("row\t")) {
                rows.add(parseRow(lines[pos[0]].split("\t", -1), columns, expected, pos[0] + 1));
                pos[0]++;
            }
            String[] endLine = fields(lines, count, pos, "endtable");
            if (endLine.length != 3 || !endLine[1].equals(expected) || !endLine[2].equals(String.valueOf(rows.size()))) {
                throw invalid("dòng " + pos[0] + ": bảng \"" + expected + "\" khai báo số bản ghi khác với số dòng thực có (" + rows.size() + ").");
            }
            tables.add(new TableData(expected, columns, rows));
        }
        if (pos[0] != count) {
            throw invalid("dòng " + (pos[0] + 1) + ": còn dữ liệu thừa sau bảng cuối cùng.");
        }
        return new Parsed(createdAt, tables, hash);
    }

    /** Đọc dòng tiếp theo, bắt buộc có từ khóa đầu dòng đúng như mong đợi; trả về các trường cách nhau bằng tab. */
    private static String[] fields(String[] lines, int count, int[] pos, String keyword) {
        if (pos[0] >= count) {
            throw invalid("tệp kết thúc sớm, thiếu dòng \"" + keyword + "\".");
        }
        String[] parts = lines[pos[0]].split("\t", -1);
        if (!parts[0].equals(keyword)) {
            throw invalid("dòng " + (pos[0] + 1) + ": mong đợi \"" + keyword + "\" nhưng gặp \"" + parts[0] + "\".");
        }
        pos[0]++;
        return parts;
    }

    private static List<Column> parseColumns(String[] line, String table, int lineNumber) {
        if (line.length < 2) {
            throw invalid("dòng " + lineNumber + ": bảng \"" + table + "\" không có cột nào.");
        }
        List<Column> columns = new ArrayList<>();
        Map<String, Boolean> seen = new LinkedHashMap<>();
        for (int i = 1; i < line.length; i++) {
            int colon = line[i].indexOf(':');
            if (colon <= 0) {
                throw invalid("dòng " + lineNumber + ": cột \"" + line[i] + "\" thiếu kiểu.");
            }
            String name = line[i].substring(0, colon);
            if (!IDENTIFIER.matcher(name).matches() || seen.put(name, true) != null) {
                throw invalid("dòng " + lineNumber + ": tên cột \"" + name + "\" không hợp lệ hoặc bị lặp.");
            }
            try {
                columns.add(new Column(name, Type.valueOf(line[i].substring(colon + 1))));
            } catch (IllegalArgumentException e) {
                throw invalid("dòng " + lineNumber + ": kiểu cột \"" + line[i].substring(colon + 1) + "\" không được hỗ trợ.");
            }
        }
        return columns;
    }

    private static Object[] parseRow(String[] parts, List<Column> columns, String table, int lineNumber) {
        if (parts.length != columns.size() + 1) {
            throw invalid("dòng " + lineNumber + ": bảng \"" + table + "\" cần " + columns.size() + " giá trị nhưng có " + (parts.length - 1) + ".");
        }
        Object[] values = new Object[columns.size()];
        for (int i = 0; i < values.length; i++) {
            Column column = columns.get(i);
            try {
                values[i] = decode(column.type(), parts[i + 1]);
            } catch (RuntimeException e) {
                throw invalid("dòng " + lineNumber + ": giá trị của cột " + table + "." + column.name() + " không đúng kiểu " + column.type() + ".");
            }
        }
        return values;
    }

    /** Chữ trong tệp -> giá trị Java đúng kiểu; ném RuntimeException nếu sai kiểu. */
    static Object decode(Type type, String text) {
        if (text.equals(NULL_TOKEN)) {
            return null;
        }
        return switch (type) {
            case INT -> Long.parseLong(text);
            case DEC -> new BigDecimal(text);
            case DATE -> LocalDate.parse(text);
            case TS -> LocalDateTime.parse(text);
            case STR -> unescape(text);
        };
    }

    static String unescape(String text) {
        if (text.indexOf('\\') < 0) {
            return text;
        }
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch != '\\') {
                out.append(ch);
                continue;
            }
            if (++i >= text.length()) {
                throw new IllegalArgumentException("Dấu gạch chéo ngược ở cuối chuỗi");
            }
            switch (text.charAt(i)) {
                case '\\' -> out.append('\\');
                case 't' -> out.append('\t');
                case 'n' -> out.append('\n');
                case 'r' -> out.append('\r');
                default -> throw new IllegalArgumentException("Chuỗi thoát không hợp lệ: \\" + text.charAt(i));
            }
        }
        return out.toString();
    }
    // <<< [S3-T23] kết thúc
}
