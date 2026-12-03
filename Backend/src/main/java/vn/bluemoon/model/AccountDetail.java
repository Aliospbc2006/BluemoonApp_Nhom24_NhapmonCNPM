package vn.bluemoon.model;

// >>> [S2-T37] bắt đầu: dòng danh sách tài khoản có thêm trạng thái (AccountSummary của Sprint 1 giữ nguyên)
/** [S2-T37] Thông tin tài khoản để hiển thị cho quản trị viên, có thêm trạng thái. Không chứa muối / băm mật khẩu. */
public record AccountDetail(long id, String username, String fullName, Role role, AccountStatus status) {

    public boolean isDisabled() {
        return status == AccountStatus.DISABLED;
    }
}
// <<< [S2-T37] kết thúc
