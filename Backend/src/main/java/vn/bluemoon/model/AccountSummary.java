package vn.bluemoon.model;

/** [S1-T46] Thông tin tài khoản để hiển thị cho quản trị viên (không chứa muối/băm). */
public record AccountSummary(long id, String username, String fullName, Role role) {
}
