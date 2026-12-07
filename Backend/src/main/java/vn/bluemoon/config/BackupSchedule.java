package vn.bluemoon.config;

import java.util.Locale;

/** Lịch sao lưu tự động (cấu hình {@code backup.schedule}). */
public enum BackupSchedule {

    // >>> [S3-T24] bắt đầu: hai giá trị lịch sao lưu và hàm đọc từ chữ cấu hình
    /** Không sao lưu tự động (chỉ sao lưu bằng tay từ menu Hệ thống). */
    OFF,
    /** Mỗi ngày (theo lịch của múi giờ ứng dụng) có tối đa MỘT bản sao lưu tự động: bản đầu tiên khi ứng dụng đang chạy trong ngày đó. */
    DAILY;

    /** "off" hoặc "daily" (không phân biệt hoa thường, bỏ khoảng trắng); giá trị khác thì ném IllegalArgumentException với thông báo tiếng Việt. */
    public static BackupSchedule parse(String text) {
        String value = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        return switch (value) {
            case "off" -> OFF;
            case "daily" -> DAILY;
            default -> throw new IllegalArgumentException("Giá trị cấu hình backup.schedule phải là off hoặc daily, hiện là: " + text);
        };
    }
    // <<< [S3-T24] kết thúc
}
