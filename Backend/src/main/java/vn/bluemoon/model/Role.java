package vn.bluemoon.model;

/** [S1-T45][S1-T46] Vai trò người dùng (AC-US05). Lưu trong DB bằng name(). */
public enum Role {
    // >>> [S1-T45] bắt đầu: hai vai trò của ma trận vai trò - chức năng
    ADMIN("Quản trị hệ thống"),
    TREASURER("Thủ quỹ");
    // <<< [S1-T45] kết thúc

    // >>> [S1-T46] bắt đầu: nhãn tiếng Việt hiển thị khi tạo tài khoản và gán vai trò
    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
    // <<< [S1-T46] kết thúc
}
