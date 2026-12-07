package vn.bluemoon.service;

import java.io.BufferedWriter;
import java.io.Closeable;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.math.BigDecimal;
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
import java.util.HexFormat;
import java.util.List;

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

}
