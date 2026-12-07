package vn.bluemoon.service;

import java.util.List;

/**
 * Xem trước một tệp sao lưu trước khi khôi phục (US-38): tóm tắt nội dung ({@link BackupSummary}) cộng DANH SÁCH TÀI KHOẢN có trong tệp (tên đăng nhập, vai trò, đang hoạt động hay
 * đã vô hiệu hóa). Danh sách này là lớp bảo vệ thứ hai cho giới hạn của mã băm (không chống sửa có chủ đích): người khôi phục nhìn thấy ai sẽ đăng nhập được sau khi khôi phục.
 */
public record BackupPreview(BackupSummary summary, List<AccountLine> accounts) {

    // >>> [S3-T23] bắt đầu: xem trước kèm danh sách tài khoản trong tệp (Rà soát S3-T41, F-03); chỉ hiện tên đăng nhập, vai trò và trạng thái, không bao giờ hiện mã băm mật khẩu
    /** Số tài khoản liệt kê tối đa trong đoạn chữ; phần còn lại chỉ được đếm. */
    private static final int MAX_LISTED = 15;

    /** Một tài khoản trong tệp. {@code role} là chữ vai trò (tên tiếng Việt nếu nhận ra, nguyên văn nếu lạ). */
    public record AccountLine(String username, String role, boolean admin, boolean active) {
    }

    /** Số tài khoản trong tệp. */
    public int accountCount() {
        return accounts.size();
    }

    /** Số tài khoản đang hoạt động trong tệp. */
    public long activeCount() {
        return accounts.stream().filter(AccountLine::active).count();
    }

    /** Đoạn chữ liệt kê tài khoản: tổng số, số đang hoạt động, rồi từng tài khoản "tên đăng nhập - vai trò - trạng thái" (tối đa 15 dòng đầu). */
    public String describeAccounts() {
        StringBuilder text = new StringBuilder("Tài khoản trong tệp: ").append(accountCount()).append(" (đang hoạt động: ").append(activeCount()).append(")\n");
        int shown = 0;
        for (AccountLine account : accounts) {
            if (shown == MAX_LISTED) {
                text.append("  ... và ").append(accountCount() - MAX_LISTED).append(" tài khoản khác\n");
                break;
            }
            text.append("  ").append(account.username()).append(" - ").append(account.role()).append(" - ")
                    .append(account.active() ? "đang hoạt động" : "đã vô hiệu hóa").append('\n');
            shown++;
        }
        return text.toString();
    }

    /** Toàn bộ chữ xem trước: tóm tắt nội dung rồi danh sách tài khoản. */
    public String describe() {
        return summary.describe() + "\n\n" + describeAccounts().stripTrailing();
    }
    // <<< [S3-T23] kết thúc
}
