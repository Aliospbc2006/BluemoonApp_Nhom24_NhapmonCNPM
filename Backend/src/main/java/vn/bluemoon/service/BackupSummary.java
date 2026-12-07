package vn.bluemoon.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * Tóm tắt nội dung một tệp sao lưu (US-38): thời điểm sao lưu, số bản ghi từng bảng và tổng số tiền đã thu.
 * Tổng số tiền đã thu = tổng cột {@code amount} của các thanh toán còn hiệu lực ({@code payment_status = 'ACTIVE'}), cùng quy tắc với thống kê thu phí (US-32).
 */
public record BackupSummary(LocalDateTime createdAt, Map<String, Long> rowCounts, BigDecimal totalCollected) {

    // >>> [S3-T22] bắt đầu: tóm tắt tệp sao lưu: tổng số bản ghi, nhãn tiếng Việt của bảng, đoạn chữ hiển thị cho người dùng
    private static final DateTimeFormatter DISPLAY_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    /** Số bản ghi của một bảng; 0 nếu bảng không có trong tóm tắt. */
    public long rowCount(String table) {
        return rowCounts.getOrDefault(table, 0L);
    }

    /** Tổng số bản ghi của mọi bảng. */
    public long totalRows() {
        return rowCounts.values().stream().mapToLong(Long::longValue).sum();
    }

    /** Tên tiếng Việt của bảng để hiển thị. */
    public static String label(String table) {
        return switch (table) {
            case "accounts" -> "Tài khoản";
            case "account_status" -> "Trạng thái tài khoản";
            case "households" -> "Hộ gia đình";
            case "residents" -> "Nhân khẩu";
            case "movements" -> "Biến động nhân khẩu";
            case "temporary_periods" -> "Tạm trú / tạm vắng";
            case "fees" -> "Khoản thu";
            case "fee_price_versions" -> "Phiên bản đơn giá";
            case "receivables" -> "Khoản phải thu";
            case "payments" -> "Thanh toán";
            case "payment_revisions" -> "Lịch sử sửa / hủy thanh toán";
            default -> table;
        };
    }

    /** Thời điểm sao lưu dạng dd/MM/yyyy HH:mm:ss. */
    public String createdAtText() {
        return createdAt.format(DISPLAY_TIME);
    }

    /** Nhiều dòng chữ: thời điểm, số bản ghi từng bảng, tổng số tiền đã thu (tiền theo {@link Money#format}). */
    public String describe() {
        StringBuilder text = new StringBuilder("Sao lưu lúc: ").append(createdAtText()).append('\n');
        for (Map.Entry<String, Long> entry : rowCounts.entrySet()) {
            text.append("  ").append(label(entry.getKey())).append(": ").append(entry.getValue()).append('\n');
        }
        text.append("Tổng số bản ghi: ").append(totalRows()).append('\n');
        text.append("Tổng số tiền đã thu: ").append(Money.format(totalCollected));
        return text.toString();
    }
    // <<< [S3-T22] kết thúc
}
